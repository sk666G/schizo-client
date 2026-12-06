package dev.schizo.client.utils.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TotemPopSessionPolicyTest {
   @Test
   void deferredTotemPopRequiresTheSameConnectionAndSessionGeneration() {
      Object current = new Object();
      Object stale = new Object();

      assertTrue(TotemPopSessionPolicy.isCurrentSession(7L, 7L, current, current));
      assertFalse(TotemPopSessionPolicy.isCurrentSession(8L, 7L, current, current));
      assertFalse(TotemPopSessionPolicy.isCurrentSession(7L, 7L, stale, current));
      assertFalse(TotemPopSessionPolicy.isCurrentSession(7L, 7L, null, current));
      assertFalse(TotemPopSessionPolicy.isCurrentSession(7L, 7L, current, null));
   }
}
