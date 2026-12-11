/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.pingbypass;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Client half of the sidecar IPC; pure Java so it is testable without Minecraft. */
public final class SidecarClient implements AutoCloseable {
   public static final String PORT_FILE = "pingbypass.port";
   private static final int CONNECT_TIMEOUT_MS = 2000;
   private static final int READ_TIMEOUT_MS = 500;

   private final Socket socket;
   private final BufferedReader reader;
   private final Writer writer;
   private final AtomicBoolean running = new AtomicBoolean(true);
   private final Thread readerThread;
   private volatile Consumer<SidecarProtocol.Message> messageConsumer = message -> {
   };

   private SidecarClient(Socket socket) throws IOException {
      this.socket = socket;
      this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
      this.writer = new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8);
      this.readerThread = new Thread(this::readLoop, "schizo-pingbypass-ipc");
      this.readerThread.setDaemon(true);
      this.readerThread.start();
   }

   public static SidecarClient connect(Path directory) throws IOException, SidecarProtocol.ProtocolException {
      int port = Files.readAllLines(directory.resolve(PORT_FILE)).stream()
         .map(String::trim).filter(line -> !line.isEmpty()).map(Integer::parseInt).findFirst()
         .orElseThrow(() -> new IOException("no port in " + PORT_FILE));
      String token = new SidecarToken(directory).read()
         .orElseThrow(() -> new IOException("no sidecar token"));
      Socket raw = new Socket(InetAddress.getLoopbackAddress(), port);
      raw.setSoTimeout(CONNECT_TIMEOUT_MS);
      Writer authWriter = new OutputStreamWriter(raw.getOutputStream(), StandardCharsets.UTF_8);
      authWriter.write(SidecarProtocol.encode(new SidecarProtocol.Auth(token, SidecarProtocol.VERSION)));
      authWriter.write('\n');
      authWriter.flush();
      BufferedReader authReader = new BufferedReader(new InputStreamReader(raw.getInputStream(), StandardCharsets.UTF_8));
      String line = authReader.readLine();
      if (line == null) {
         raw.close();
         throw new IOException("sidecar closed during auth");
      }
      SidecarProtocol.Message reply = SidecarProtocol.decode(line);
      if (reply instanceof SidecarProtocol.Failed failed) {
         raw.close();
         throw new IOException("sidecar refused: " + failed.code() + " " + failed.detail());
      }
      if (!(reply instanceof SidecarProtocol.Ready)) {
         raw.close();
         throw new SidecarProtocol.ProtocolException("auth", "expected ready, got " + reply.type());
      }
      raw.setSoTimeout(READ_TIMEOUT_MS);
      return new SidecarClient(raw);
   }

   public void onMessage(Consumer<SidecarProtocol.Message> consumer) {
      this.messageConsumer = consumer == null ? message -> {
      } : consumer;
   }

   public synchronized void send(SidecarProtocol.Message message) throws IOException {
      this.writer.write(SidecarProtocol.encode(message));
      this.writer.write('\n');
      this.writer.flush();
   }

   public void detach(long ceilingMs, String afkProof) throws IOException {
      this.send(new SidecarProtocol.Detach(ceilingMs, afkProof));
   }

   public void reattach() throws IOException {
      this.send(new SidecarProtocol.Reattach());
   }

   public void panic() throws IOException {
      this.send(new SidecarProtocol.Panic());
   }

   public void ping() throws IOException {
      this.send(new SidecarProtocol.Ping());
   }

   public void position(double x, double y, double z, float yaw, float pitch) throws IOException {
      this.send(new SidecarProtocol.Position(x, y, z, yaw, pitch));
   }

   private void readLoop() {
      while (this.running.get()) {
         try {
            String line = this.reader.readLine();
            if (line == null) {
               break;
            }
            this.messageConsumer.accept(SidecarProtocol.decode(line));
         } catch (java.net.SocketTimeoutException ignored) {
            // Thin polling window so close() is observed promptly.
         } catch (IOException | SidecarProtocol.ProtocolException failure) {
            break;
         }
      }
   }

   @Override
   public void close() {
      this.running.set(false);
      try {
         this.socket.close();
      } catch (IOException ignored) {
      }
   }
}
