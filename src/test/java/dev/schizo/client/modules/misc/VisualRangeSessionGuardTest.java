package dev.schizo.client.modules.misc;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class VisualRangeSessionGuardTest {
   @Test
   void deferredNotificationRequiresSameEnabledLifecycleAndSession() {
      Object level = new Object();
      Object player = new Object();

      assertTrue(VisualRangeModule.ownsNotificationContext(
         true, 2L, 2L, level, level, player, player
      ));
      assertFalse(VisualRangeModule.ownsNotificationContext(
         false, 2L, 2L, level, level, player, player
      ));
      assertFalse(VisualRangeModule.ownsNotificationContext(
         true, 2L, 3L, level, level, player, player
      ));
      assertFalse(VisualRangeModule.ownsNotificationContext(
         true, 2L, 2L, level, new Object(), player, player
      ));
      assertFalse(VisualRangeModule.ownsNotificationContext(
         true, 2L, 2L, level, level, player, new Object()
      ));
   }

   @Test
   void packetNotificationRequiresTheCurrentConnectionAndEnabledLifecycle() {
      Object current = new Object();
      Object stale = new Object();

      assertTrue(VisualRangeModule.ownsPacketNotificationContext(true, 5L, 5L, current, current));
      assertFalse(VisualRangeModule.ownsPacketNotificationContext(false, 5L, 5L, current, current));
      assertFalse(VisualRangeModule.ownsPacketNotificationContext(true, 6L, 5L, current, current));
      assertFalse(VisualRangeModule.ownsPacketNotificationContext(true, 5L, 5L, stale, current));
      assertFalse(VisualRangeModule.ownsPacketNotificationContext(true, 5L, 5L, current, null));
   }
}
