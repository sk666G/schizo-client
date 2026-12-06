package dev.schizo.client.modules.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OffhandPacketSessionPolicyTest {
   @Test
   void acceptsOnlyCurrentConnectionCallbacksFromTheSameModuleActivation() {
      Object current = new Object();
      Object stale = new Object();

      assertTrue(OffhandPacketSessionPolicy.isCurrentSession(true, 4L, 4L, current, current));
      assertFalse(OffhandPacketSessionPolicy.isCurrentSession(false, 4L, 4L, current, current));
      assertFalse(OffhandPacketSessionPolicy.isCurrentSession(true, 5L, 4L, current, current));
      assertFalse(OffhandPacketSessionPolicy.isCurrentSession(true, 4L, 4L, stale, current));
      assertFalse(OffhandPacketSessionPolicy.isCurrentSession(true, 4L, 4L, null, current));
      assertFalse(OffhandPacketSessionPolicy.isCurrentSession(true, 4L, 4L, current, null));
   }
}
