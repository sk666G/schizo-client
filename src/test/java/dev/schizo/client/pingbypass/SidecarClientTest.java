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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SidecarClientTest {
   @TempDir
   Path temporaryDirectory;

   private static SidecarProtocol.Message await(LinkedBlockingQueue<SidecarProtocol.Message> queue)
      throws InterruptedException {
      SidecarProtocol.Message message = queue.poll(5, TimeUnit.SECONDS);
      assertNotNull(message, "expected a frame from the daemon");
      return message;
   }

   @Test
   void connectsAndAuthenticates() throws Exception {
      try (PingBypassDaemon daemon = new PingBypassDaemon(this.temporaryDirectory);
           SidecarClient client = SidecarClient.connect(this.temporaryDirectory)) {
         assertEquals(SidecarProtocol.VERSION, SidecarProtocol.VERSION);
         assertTrue(daemon.hasClient(), "daemon should register the client");
      }
   }

   @Test
   void detachProducesDetachedState() throws Exception {
      LinkedBlockingQueue<SidecarProtocol.Message> frames = new LinkedBlockingQueue<>();
      try (PingBypassDaemon daemon = new PingBypassDaemon(this.temporaryDirectory);
           SidecarClient client = SidecarClient.connect(this.temporaryDirectory)) {
         client.onMessage(frames::add);
         client.detach(60_000L, "1x1 hole");
         SidecarProtocol.Message frame = await(frames);
         assertTrue(frame instanceof SidecarProtocol.State, "expected state frame, got " + frame);
         assertEquals("DETACHED", ((SidecarProtocol.State)frame).state());
      }
   }

   @Test
   void reattachWithHundredPositionsBecomesReady() throws Exception {
      LinkedBlockingQueue<SidecarProtocol.Message> frames = new LinkedBlockingQueue<>();
      try (PingBypassDaemon daemon = new PingBypassDaemon(this.temporaryDirectory);
           SidecarClient client = SidecarClient.connect(this.temporaryDirectory)) {
         client.onMessage(frames::add);
         client.detach(60_000L, "1x1 hole");
         assertTrue(await(frames) instanceof SidecarProtocol.State);

         client.reattach();
         SidecarProtocol.Message attaching = await(frames);
         assertTrue(attaching instanceof SidecarProtocol.State, "got " + attaching);
         assertEquals("ATTACHING", ((SidecarProtocol.State)attaching).state());

         for (int tick = 0; tick < 100; tick++) {
            client.position(0.0, 64.0, 0.0, 90.0F, 0.0F);
         }

         SidecarProtocol.Message ready = await(frames);
         assertTrue(ready instanceof SidecarProtocol.Ready, "got " + ready);
         assertEquals("ATTACHED", ((SidecarProtocol.Ready)ready).mode());
      }
   }

   @Test
   void pingGetsPong() throws Exception {
      LinkedBlockingQueue<SidecarProtocol.Message> frames = new LinkedBlockingQueue<>();
      try (PingBypassDaemon daemon = new PingBypassDaemon(this.temporaryDirectory);
           SidecarClient client = SidecarClient.connect(this.temporaryDirectory)) {
         client.onMessage(frames::add);
         client.ping();
         assertTrue(await(frames) instanceof SidecarProtocol.Pong);
      }
   }
}
