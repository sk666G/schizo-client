package dev.schizo.client.modules.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AutoArmorPerformancePolicyTest {
   @Test
   void scansForPiglinsOnlyWhenGoldenEquipmentNeedsARangeCheck() {
      assertTrue(AutoArmorModule.shouldTrackAdultPiglinDistance(true, false, false));
      assertTrue(AutoArmorModule.shouldTrackAdultPiglinDistance(false, true, false));
      assertTrue(AutoArmorModule.shouldTrackAdultPiglinDistance(true, true, false));
      assertFalse(AutoArmorModule.shouldTrackAdultPiglinDistance(false, false, false));
      assertFalse(AutoArmorModule.shouldTrackAdultPiglinDistance(true, false, true));
      assertFalse(AutoArmorModule.shouldTrackAdultPiglinDistance(false, true, true));
   }
}
