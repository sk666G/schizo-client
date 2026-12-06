package dev.schizo.client.events;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PacketEventConnectionTest {
   @Test
   void acceptsOnlyTheExactNonNullConnectionIdentity() {
      Object activeConnection = new Object();
      Object staleConnection = new Object();

      assertTrue(PacketEvent.matchesConnection(activeConnection, activeConnection));
      assertFalse(PacketEvent.matchesConnection(staleConnection, activeConnection));
      assertFalse(PacketEvent.matchesConnection(null, activeConnection));
      assertFalse(PacketEvent.matchesConnection(activeConnection, null));
   }
}
