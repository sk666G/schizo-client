package dev.schizo.client.modules.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SearchPacketSessionPolicyTest {
   @Test
   void onlyCurrentEnabledSearchActivationMayProcessRespawnCallbacks() {
      Object current = new Object();
      Object stale = new Object();

      assertTrue(SearchPacketSessionPolicy.shouldResetForRespawn(true, 4L, 4L, current, current));
      assertFalse(SearchPacketSessionPolicy.shouldResetForRespawn(false, 4L, 4L, current, current));
      assertFalse(SearchPacketSessionPolicy.shouldResetForRespawn(true, 5L, 4L, current, current));
      assertFalse(SearchPacketSessionPolicy.shouldResetForRespawn(true, 4L, 4L, stale, current));
      assertFalse(SearchPacketSessionPolicy.shouldResetForRespawn(true, 4L, 4L, null, current));
      assertFalse(SearchPacketSessionPolicy.shouldResetForRespawn(true, 4L, 4L, current, null));
   }
}
