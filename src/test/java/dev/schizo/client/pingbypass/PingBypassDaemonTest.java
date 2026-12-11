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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PingBypassDaemonTest {
   @TempDir
   Path directory;

   @Test
   void detachReattachAndConfirmAfterHundredFrames() throws Exception {
      try (PingBypassDaemon daemon = new PingBypassDaemon(this.directory); Client client = new Client(daemon)) {
         assertTrue(client.message() instanceof SidecarProtocol.Ready);
         client.send(new SidecarProtocol.Detach(600_000L, "AFK-safe: fixture"));
         assertTrue(client.message() instanceof SidecarProtocol.State state && state.state().equals("DETACHED"));

         client.send(new SidecarProtocol.Reattach());
         assertTrue(client.message() instanceof SidecarProtocol.State state && state.state().equals("ATTACHING"));

         for (int frame = 0; frame < 100; frame++) {
            client.send(new SidecarProtocol.Position(0.0, 64.0, 0.0, 90.0F, 0.0F));
         }
         assertTrue(client.message() instanceof SidecarProtocol.Ready ready && ready.mode().equals("ATTACHED"));
         assertEquals(PingBypassEngine.State.READY, daemon.engine().state());
      }
   }

   @Test
   void secondDaemonOnSameDirectoryIsRefused() throws Exception {
      try (PingBypassDaemon daemon = new PingBypassDaemon(this.directory)) {
         assertThrows(SidecarLockfile.AlreadyRunningException.class,
            () -> new PingBypassDaemon(this.directory));
      }
   }

   @Test
   void panicFrameReachesPanicState() throws Exception {
      try (PingBypassDaemon daemon = new PingBypassDaemon(this.directory); Client client = new Client(daemon)) {
         assertTrue(client.message() instanceof SidecarProtocol.Ready);
         client.send(new SidecarProtocol.Panic());
         assertTrue(client.message() instanceof SidecarProtocol.State state && state.state().equals("PANIC"));
         assertEquals(PingBypassEngine.State.PANIC, daemon.engine().state());
      }
   }

   @Test
   void closeReleasesLockAndPort() throws Exception {
      PingBypassDaemon daemon = new PingBypassDaemon(this.directory);
      int port = daemon.port();
      daemon.close();
      try (PingBypassDaemon second = new PingBypassDaemon(this.directory)) {
         assertTrue(second.port() != port);
      }
   }

   private static final class Client implements AutoCloseable {
      private final Socket socket;
      private final BufferedWriter writer;
      private final BufferedReader reader;

      Client(PingBypassDaemon daemon) throws Exception {
         this.socket = new Socket("127.0.0.1", daemon.port());
         this.socket.setSoTimeout(5_000);
         this.writer = new BufferedWriter(new OutputStreamWriter(this.socket.getOutputStream(), StandardCharsets.UTF_8));
         this.reader = new BufferedReader(new InputStreamReader(this.socket.getInputStream(), StandardCharsets.UTF_8));
         this.send(new SidecarProtocol.Auth(daemon.token(), SidecarProtocol.VERSION));
      }

      void send(SidecarProtocol.Message message) throws Exception {
         this.writer.write(SidecarProtocol.encode(message));
         this.writer.newLine();
         this.writer.flush();
      }

      SidecarProtocol.Message message() throws Exception {
         return SidecarProtocol.decode(this.reader.readLine());
      }

      @Override
      public void close() throws Exception {
         this.socket.close();
      }
   }
}
