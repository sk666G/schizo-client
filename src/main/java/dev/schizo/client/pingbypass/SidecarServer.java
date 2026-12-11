/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.pingbypass;

import dev.schizo.client.pingbypass.SidecarProtocol.Auth;
import dev.schizo.client.pingbypass.SidecarProtocol.Evicted;
import dev.schizo.client.pingbypass.SidecarProtocol.Failed;
import dev.schizo.client.pingbypass.SidecarProtocol.Message;
import dev.schizo.client.pingbypass.SidecarProtocol.Ping;
import dev.schizo.client.pingbypass.SidecarProtocol.Pong;
import dev.schizo.client.pingbypass.SidecarProtocol.ProtocolException;
import dev.schizo.client.pingbypass.SidecarProtocol.Ready;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Sidecar IPC endpoint: loopback TCP, one authenticated client, pinned protocol.
 * A second authenticated client evicts the first with `evicted`; a bad token or
 * version gets one `failed` frame and the socket closes.
 *
 * <p>This class owns no Minecraft state. The engine consumes every non-auth,
 * non-ping frame through the message consumer.
 */
public final class SidecarServer implements Closeable {
   public static final int DEFAULT_AUTH_TIMEOUT_MS = 2_000;

   private final SidecarToken token;
   private final String expectedToken;
   private final String profile;
   private final int authTimeoutMs;
   private final AtomicBoolean closed = new AtomicBoolean();
   private final ServerSocket serverSocket;
   private volatile Consumer<Message> messageConsumer = message -> {
   };
   private volatile BufferedWriter activeWriter;
   private volatile Socket activeSocket;

   public SidecarServer(SidecarToken token, String profile) throws IOException {
      this(token, profile, DEFAULT_AUTH_TIMEOUT_MS, 0);
   }

   public SidecarServer(SidecarToken token, String profile, int authTimeoutMs, int port) throws IOException {
      this.token = token;
      this.expectedToken = token.rotate();
      this.profile = profile;
      this.authTimeoutMs = authTimeoutMs;
      this.serverSocket = new ServerSocket();
      this.serverSocket.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), port));
      Thread acceptThread = new Thread(this::acceptLoop, "pingbypass-accept");
      acceptThread.setDaemon(true);
      acceptThread.start();
   }

   public int port() {
      return this.serverSocket.getLocalPort();
   }

   /** The rotated token a client must present. Re-read from disk; never cached across starts. */
   public String token() {
      return this.expectedToken;
   }

   public void onMessage(Consumer<Message> consumer) {
      this.messageConsumer = consumer == null ? message -> {
      } : consumer;
   }

   public boolean hasClient() {
      return this.activeWriter != null;
   }

   public synchronized void send(Message message) throws IOException {
      BufferedWriter writer = this.activeWriter;
      if (writer == null) {
         throw new IOException("no authenticated sidecar client");
      }
      writer.write(SidecarProtocol.encode(message));
      writer.newLine();
      writer.flush();
   }

   @Override
   public void close() {
      if (!this.closed.compareAndSet(false, true)) {
         return;
      }
      closeQuietly(this.activeSocket);
      try {
         this.serverSocket.close();
      } catch (IOException ignored) {
         // closing is best-effort by contract
      }
   }

   private void acceptLoop() {
      while (!this.closed.get()) {
         try {
            Socket client = this.serverSocket.accept();
            Thread clientThread = new Thread(() -> this.handleClient(client), "pingbypass-client");
            clientThread.setDaemon(true);
            clientThread.start();
         } catch (IOException acceptFailure) {
            return;
         }
      }
   }

   private void handleClient(Socket client) {
      try (client) {
         client.setSoTimeout(this.authTimeoutMs);
         BufferedReader reader = new BufferedReader(
            new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8)
         );
         BufferedWriter writer = new BufferedWriter(
            new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8)
         );
         if (!this.authenticate(reader, writer)) {
            return;
         }
         client.setSoTimeout(0);
         this.evictPrevious(writer, client);
         this.readFrames(reader, writer);
      } catch (SocketTimeoutException timeout) {
         // auth timeout is a refusal, already handled where possible
      } catch (IOException clientFailure) {
         // a dead client socket is normal; the engine notices via hasClient()
      } finally {
         synchronized (this) {
            if (this.activeSocket == client) {
               this.activeWriter = null;
               this.activeSocket = null;
            }
         }
      }
   }

   private boolean authenticate(BufferedReader reader, BufferedWriter writer) throws IOException {
      String line;
      try {
         line = reader.readLine();
      } catch (SocketTimeoutException timeout) {
         writer.write(SidecarProtocol.encode(new Failed("timeout", "auth frame missing")));
         writer.newLine();
         writer.flush();
         return false;
      }
      if (line == null) {
         return false;
      }
      Message message;
      try {
         message = SidecarProtocol.decode(line);
      } catch (ProtocolException malformed) {
         this.fail(writer, malformed.code(), malformed.getMessage());
         return false;
      }
      if (!(message instanceof Auth auth)) {
         this.fail(writer, "mode", "first frame must be auth");
         return false;
      }
      if (!SidecarToken.matches(this.expectedToken, auth.token())) {
         this.fail(writer, "auth", "bad token");
         return false;
      }
      try {
         SidecarProtocol.checkAuth(auth, SidecarProtocol.VERSION);
      } catch (ProtocolException version) {
         this.fail(writer, version.code(), version.getMessage());
         return false;
      }
      writer.write(SidecarProtocol.encode(new Ready(this.profile, "KEEPALIVE")));
      writer.newLine();
      writer.flush();
      return true;
   }

   private synchronized void evictPrevious(BufferedWriter writer, Socket client) throws IOException {
      BufferedWriter previousWriter = this.activeWriter;
      Socket previousSocket = this.activeSocket;
      if (previousWriter != null && previousSocket != client) {
         try {
            previousWriter.write(SidecarProtocol.encode(new Evicted("second client")));
            previousWriter.newLine();
            previousWriter.flush();
         } catch (IOException ignored) {
            // the old client may already be gone
         }
         closeQuietly(previousSocket);
      }
      this.activeWriter = writer;
      this.activeSocket = client;
   }

   private void readFrames(BufferedReader reader, BufferedWriter writer) throws IOException {
      String line;
      while ((line = reader.readLine()) != null) {
         Message message;
         try {
            message = SidecarProtocol.decode(line);
         } catch (ProtocolException malformed) {
            this.fail(writer, malformed.code(), malformed.getMessage());
            return;
         }
         if (message instanceof Ping) {
            writer.write(SidecarProtocol.encode(new Pong()));
            writer.newLine();
            writer.flush();
         } else if (!(message instanceof Auth)) {
            this.messageConsumer.accept(message);
         }
      }
   }

   private void fail(BufferedWriter writer, String code, String detail) throws IOException {
      writer.write(SidecarProtocol.encode(new Failed(code, detail)));
      writer.newLine();
      writer.flush();
   }

   private static void closeQuietly(Socket socket) {
      if (socket != null) {
         try {
            socket.close();
         } catch (IOException ignored) {
            // best-effort close
         }
      }
   }
}
