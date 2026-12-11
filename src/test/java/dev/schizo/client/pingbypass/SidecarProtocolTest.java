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

import dev.schizo.client.pingbypass.SidecarProtocol.Alert;
import dev.schizo.client.pingbypass.SidecarProtocol.Auth;
import dev.schizo.client.pingbypass.SidecarProtocol.Detach;
import dev.schizo.client.pingbypass.SidecarProtocol.Evicted;
import dev.schizo.client.pingbypass.SidecarProtocol.Failed;
import dev.schizo.client.pingbypass.SidecarProtocol.Message;
import dev.schizo.client.pingbypass.SidecarProtocol.Panic;
import dev.schizo.client.pingbypass.SidecarProtocol.Ping;
import dev.schizo.client.pingbypass.SidecarProtocol.Pong;
import dev.schizo.client.pingbypass.SidecarProtocol.Position;
import dev.schizo.client.pingbypass.SidecarProtocol.ProtocolException;
import dev.schizo.client.pingbypass.SidecarProtocol.Ready;
import dev.schizo.client.pingbypass.SidecarProtocol.Reattach;
import dev.schizo.client.pingbypass.SidecarProtocol.State;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * §5 contract: line-delimited JSON, pinned protocol, unknown types fail as
 * `mode`, malformed frames fail as `malformed`. The server relays those codes
 * verbatim, so the codec owns them.
 */
class SidecarProtocolTest {
   private static Message roundTrip(Message message) throws ProtocolException {
      return SidecarProtocol.decode(SidecarProtocol.encode(message));
   }

   @Test
   void roundTripsEveryMessageType() throws ProtocolException {
      List<Message> messages = List.of(
         new Auth("deadbeef", SidecarProtocol.VERSION),
         new Detach(10_800_000L, "AFK-safe"),
         new Reattach(),
         new Panic(),
         new Ping(),
         new Ready("2b2t", "KEEPALIVE"),
         new State("DETACHED", "queue unbounded"),
         new Position(12.5, 64.0, -3.25, 91.0F, -12.5F),
         new Alert("evicted", "second client"),
         new Failed("mode", "unknown"),
         new Pong(),
         new Evicted("panic")
      );

      for (Message message : messages) {
         assertEquals(message, roundTrip(message), "round trip failed for " + message.type());
      }
   }

   @Test
   void unknownTypeFailsAsMode() {
      ProtocolException failure = assertThrows(
         ProtocolException.class, () -> SidecarProtocol.decode("{\"type\":\"hack\"}")
      );
      assertEquals("mode", failure.code());
   }

   @Test
   void nonObjectAndMissingTypeFailAsMalformed() {
      assertEquals("malformed", assertThrows(ProtocolException.class, () -> SidecarProtocol.decode("nope")).code());
      assertEquals("malformed", assertThrows(ProtocolException.class, () -> SidecarProtocol.decode("[]")).code());
      assertEquals("malformed", assertThrows(ProtocolException.class, () -> SidecarProtocol.decode("{}")).code());
   }

   @Test
   void missingRequiredFieldFailsAsMalformed() {
      assertEquals(
         "malformed",
         assertThrows(ProtocolException.class, () -> SidecarProtocol.decode("{\"type\":\"state\",\"state\":\"x\"}")).code()
      );
      assertEquals(
         "malformed",
         assertThrows(ProtocolException.class, () -> SidecarProtocol.decode("{\"type\":\"position\",\"x\":1}")).code()
      );
   }

   @Test
   void protocolMismatchFailsAsVersion() {
      ProtocolException failure = assertThrows(
         ProtocolException.class,
         () -> SidecarProtocol.checkAuth(new Auth("token", SidecarProtocol.VERSION + 1), SidecarProtocol.VERSION)
      );
      assertEquals("version", failure.code());
      assertTrue(failure.getMessage().contains("!="));
   }

   @Test
   void protocolMatchPasses() throws ProtocolException {
      SidecarProtocol.checkAuth(new Auth("token", SidecarProtocol.VERSION), SidecarProtocol.VERSION);
   }
}
