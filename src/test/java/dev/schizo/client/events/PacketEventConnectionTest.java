package dev.schizo.client.events;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PacketEventConnectionTest {
   @Test
   void acceptsOnlyTheSameNonNullConnectionInstance() {
      Object activeConnection = new Object();

      assertTrue(PacketEvent.matchesConnection(activeConnection, activeConnection));
      assertFalse(PacketEvent.matchesConnection(new Object(), activeConnection));
      assertFalse(PacketEvent.matchesConnection(activeConnection, null));
      assertFalse(PacketEvent.matchesConnection(null, activeConnection));
      assertFalse(PacketEvent.matchesConnection(null, null));
   }
}
