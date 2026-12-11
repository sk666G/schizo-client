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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * §4 fixtures: bubble column, pool, safe 1x1 hole, exposed cliff lip, lava edge,
 * mob-adjacent. G3 cannot pass until all six are green.
 */
class AfkSafePredicateTest {
   private record Fixture(
      boolean damagingFluid,
      boolean waterWithAir,
      double fall,
      int hostiles,
      boolean projectile
   ) implements AfkSafePredicate.Cell {
      @Override
      public boolean damagingFluidAtFeetOrHead() {
         return this.damagingFluid;
      }

      @Override
      public boolean waterSourceWithAirAboveHead() {
         return this.waterWithAir;
      }

      @Override
      public double fallDistanceBelowFeet() {
         return this.fall;
      }

      @Override
      public int hostilesWithin(double radius) {
         return this.hostiles;
      }

      @Override
      public boolean onProjectilePath() {
         return this.projectile;
      }
   }

   private static Fixture safeCell() {
      return new Fixture(false, false, 0.0, 0, false);
   }

   @Test
   void fixtureBubbleColumnIsUnsafe() {
      AfkSafePredicate.Verdict verdict = AfkSafePredicate.evaluate(new Fixture(true, false, 0.0, 0, false));

      assertFalse(verdict.safe());
      assertEquals(AfkSafePredicate.Reason.DAMAGING_FLUID, verdict.reason());
      assertTrue(verdict.refusal().startsWith("not AFK-safe"));
   }

   @Test
   void fixturePoolWithAirAboveIsSafe() {
      AfkSafePredicate.Verdict verdict = AfkSafePredicate.evaluate(new Fixture(true, true, 0.0, 0, false));

      assertTrue(verdict.safe());
      assertEquals("AFK-safe", verdict.refusal());
   }

   @Test
   void fixtureSafeOneByOneHoleIsSafe() {
      assertTrue(AfkSafePredicate.evaluate(safeCell()).safe());
   }

   @Test
   void fixtureExposedCliffLipIsUnsafe() {
      AfkSafePredicate.Verdict verdict = AfkSafePredicate.evaluate(new Fixture(false, false, 4.0, 0, false));

      assertFalse(verdict.safe());
      assertEquals(AfkSafePredicate.Reason.FALL_RISK, verdict.reason());
   }

   @Test
   void fixtureLavaEdgeIsUnsafe() {
      AfkSafePredicate.Verdict verdict = AfkSafePredicate.evaluate(new Fixture(true, false, 1.0, 0, false));

      assertFalse(verdict.safe());
      assertEquals(AfkSafePredicate.Reason.DAMAGING_FLUID, verdict.reason());
   }

   @Test
   void fixtureMobAdjacentIsUnsafe() {
      AfkSafePredicate.Verdict verdict = AfkSafePredicate.evaluate(new Fixture(false, false, 0.0, 1, false));

      assertFalse(verdict.safe());
      assertEquals(AfkSafePredicate.Reason.HOSTILE_NEARBY, verdict.reason());
   }

   @Test
   void projectilePathIsUnsafeEvenWhenOtherwiseClean() {
      AfkSafePredicate.Verdict verdict = AfkSafePredicate.evaluate(new Fixture(false, false, 0.0, 0, true));

      assertFalse(verdict.safe());
      assertEquals(AfkSafePredicate.Reason.PROJECTILE_PATH, verdict.reason());
   }

   @Test
   void nullCellFailsClosed() {
      assertFalse(AfkSafePredicate.evaluate(null).safe());
   }
}
