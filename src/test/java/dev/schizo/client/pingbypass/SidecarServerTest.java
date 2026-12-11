/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.pingbypass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.schizo.client.pingbypass.SidecarProtocol.Auth;
import dev.schizo.client.pingbypass.SidecarProtocol.Detach;
import dev.schizo.client.pingbypass.SidecarProtocol.Evicted;
import dev.schizo.client.pingbypass.SidecarProtocol.Failed;
import dev.schizo.client.pingbypass.SidecarProtocol.Message;
import dev.schizo.client.pingbypass.SidecarProtocol.Ping;
import dev.schizo.client.pingbypass.SidecarProtocol.Pong;
import dev.schizo.client.pingbypass.SidecarProtocol.ProtocolException;
import dev.schizo.client.pingbypass.SidecarProtocol.Ready;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SidecarServerTest {
   @TempDir
   Path directory;

   private SidecarServer server;

   @AfterEach
   void stop() {
      if (this.server != null) {
         this.server.close();
      }
   }

   private Client connect() throws IOException {
      Socket socket = new Socket(InetAddress.getLoopbackAddress(), this.server.port());
      socket.setSoTimeout(3_000);
      return new Client(socket);
   }

   private void start() throws IOException {
      this.server = new SidecarServer(new SidecarToken(this.directory), "2b2t", 2_000, 0);
   }

   @Test
   void authenticatesAndSendsReady() throws Exception {
      this.start();
      try (Client client = this.connect()) {
         client.send(new Auth(this.server.token(), SidecarProtocol.VERSION));
         assertEquals(new Ready("2b2t", "KEEPALIVE"), client.receive());
      }
   }

   @Test
   void rejectsBadTokenWithAuthFailure() throws Exception {
      this.start();
      try (Client client = this.connect()) {
         client.send(new Auth("00".repeat(32), SidecarProtocol.VERSION));
         Message failure = client.receive();
         assertEquals("failed", failure.type());
         assertEquals("auth", ((Failed)failure).code());
      }
   }

   @Test
   void rejectsProtocolMismatchWithVersionFailure() throws Exception {
      this.start();
      try (Client client = this.connect()) {
         client.send(new Auth(this.server.token(), SidecarProtocol.VERSION + 1));
         Message failure = client.receive();
         assertEquals("version", ((Failed)failure).code());
      }
   }

   @Test
   void rejectsNonAuthFirstFrameWithModeFailure() throws Exception {
      this.start();
      try (Client client = this.connect()) {
         client.send(new Ping());
         assertEquals("mode", ((Failed)client.receive()).code());
      }
   }

   @Test
   void answersPingWithPong() throws Exception {
      this.start();
      try (Client client = this.connect()) {
         client.send(new Auth(this.server.token(), SidecarProtocol.VERSION));
         assertEquals("ready", client.receive().type());
         client.send(new Ping());
         assertEquals(new Pong(), client.receive());
      }
   }

   @Test
   void secondClientEvictsFirst() throws Exception {
      this.start();
      try (Client first = this.connect(); Client second = this.connect()) {
         first.send(new Auth(this.server.token(), SidecarProtocol.VERSION));
         assertEquals("ready", first.receive().type());

         second.send(new Auth(this.server.token(), SidecarProtocol.VERSION));
         assertEquals("ready", second.receive().type());
         assertEquals(new Evicted("second client"), first.receive());
      }
   }

   @Test
   void engineConsumesNonPingFrames() throws Exception {
      this.start();
      LinkedBlockingQueue<Message> received = new LinkedBlockingQueue<>();
      this.server.onMessage(received::add);
      try (Client client = this.connect()) {
         client.send(new Auth(this.server.token(), SidecarProtocol.VERSION));
         assertEquals("ready", client.receive().type());
         client.send(new Detach(10_800_000L, "AFK-safe"));
         Message message = received.poll(3, TimeUnit.SECONDS);
         assertEquals(new Detach(10_800_000L, "AFK-safe"), message);
      }
   }

   @Test
   void serverSendReachesAuthenticatedClient() throws Exception {
      this.start();
      try (Client client = this.connect()) {
         client.send(new Auth(this.server.token(), SidecarProtocol.VERSION));
         assertEquals("ready", client.receive().type());
         this.server.send(new SidecarProtocol.Alert("evicted", "notice"));
         assertTrue(this.server.hasClient());
         assertEquals("alert", client.receive().type());
      }
   }

   private static final class Client implements AutoCloseable {
      private final Socket socket;
      private BufferedReader reader;
      private BufferedWriter writer;

      private Client(Socket socket) {
         this.socket = socket;
      }

      private BufferedReader reader() throws IOException {
         this.ensureReader();
         return this.reader;
      }

      private void ensureReader() throws IOException {
         if (this.reader == null) {
            this.reader = new BufferedReader(
               new InputStreamReader(this.socket.getInputStream(), StandardCharsets.UTF_8)
            );
            this.writer = new BufferedWriter(
               new OutputStreamWriter(this.socket.getOutputStream(), StandardCharsets.UTF_8)
            );
         }
      }

      private void send(Message message) throws IOException {
         this.ensureReader();
         this.writer.write(SidecarProtocol.encode(message));
         this.writer.newLine();
         this.writer.flush();
      }

      private Message receive() throws IOException, ProtocolException {
         String line = this.reader().readLine();
         if (line == null) {
            throw new IOException("sidecar closed");
         }
         return SidecarProtocol.decode(line);
      }

      @Override
      public void close() throws IOException {
         this.socket.close();
      }
   }
}
