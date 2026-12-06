// Java 21 | Minecraft 1.21.11 Fabric client | Schizo
package dev.schizo.client.modules.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TargetHudMathTest {
   @Test
   void healthFractionClampsToTheVisibleBarRange() {
      assertEquals(0.0F, TargetHudMath.healthFraction(-1.0F, 20.0F), 1.0E-6F);
      assertEquals(0.5F, TargetHudMath.healthFraction(10.0F, 20.0F), 1.0E-6F);
      assertEquals(1.0F, TargetHudMath.healthFraction(30.0F, 20.0F), 1.0E-6F);
   }

   @Test
   void healthFractionRejectsInvalidInputs() {
      assertEquals(0.0F, TargetHudMath.healthFraction(10.0F, 0.0F), 1.0E-6F);
      assertEquals(0.0F, TargetHudMath.healthFraction(10.0F, Float.NaN), 1.0E-6F);
      assertEquals(0.0F, TargetHudMath.healthFraction(Float.POSITIVE_INFINITY, 20.0F), 1.0E-6F);
   }

   @Test
   void healthFormattingIsStableAndNeverShowsNegativeValues() {
      assertEquals("18.5", TargetHudMath.formatHealth(18.46F));
      assertEquals("0.0", TargetHudMath.formatHealth(-2.0F));
      assertEquals("0.0", TargetHudMath.formatHealth(Float.NaN));
   }

   @Test
   void distanceFormattingHandlesInvalidValues() {
      assertEquals("12.4", TargetHudMath.formatDistance(12.36F));
      assertEquals("—", TargetHudMath.formatDistance(-1.0F));
      assertEquals("—", TargetHudMath.formatDistance(Float.NaN));
   }
}
