/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.pingbypass;

/**
 * OMEGA PING BYPASS §4: the detach cell must be provably AFK-safe. This class is
 * pure Java so the six fixture cells can be tested without a world. The caller
 * supplies the world facts; this class only applies the clauses in order.
 */
public final class AfkSafePredicate {
   public static final double INFLATION = 0.3;
   public static final double HOSTILE_RADIUS = 24.0;
   public static final double FALL_LIMIT = 4.0;

   private AfkSafePredicate() {
   }

   public enum Reason {
      SAFE("afk-safe"),
      DAMAGING_FLUID("damaging fluid at feet or head"),
      NO_AIR_ABOVE_WATER("water at feet without air above the head"),
      FALL_RISK("fall of 4 or more blocks below the feet"),
      HOSTILE_NEARBY("hostile within 24 blocks"),
      PROJECTILE_PATH("cell is on a projectile path");

      private final String text;

      Reason(String text) {
         this.text = text;
      }

      public String text() {
         return this.text;
      }
   }

   public record Verdict(Reason reason) {
      public boolean safe() {
         return this.reason == Reason.SAFE;
      }

      /** Refusal text for G3: "not AFK-safe" plus the named clause. */
      public String refusal() {
         return this.safe() ? "AFK-safe" : "not AFK-safe: " + this.reason.text();
      }
   }

   /** World facts for the inflated player box. */
   public interface Cell {
      boolean damagingFluidAtFeetOrHead();

      boolean waterSourceWithAirAboveHead();

      double fallDistanceBelowFeet();

      int hostilesWithin(double radius);

      boolean onProjectilePath();
   }

   public static Verdict evaluate(Cell cell) {
      if (cell == null) {
         return new Verdict(Reason.DAMAGING_FLUID);
      }
      if (cell.damagingFluidAtFeetOrHead() && !cell.waterSourceWithAirAboveHead()) {
         return new Verdict(Reason.DAMAGING_FLUID);
      }
      if (cell.fallDistanceBelowFeet() >= FALL_LIMIT) {
         return new Verdict(Reason.FALL_RISK);
      }
      if (cell.hostilesWithin(HOSTILE_RADIUS) > 0) {
         return new Verdict(Reason.HOSTILE_NEARBY);
      }
      if (cell.onProjectilePath()) {
         return new Verdict(Reason.PROJECTILE_PATH);
      }
      return new Verdict(Reason.SAFE);
   }
}
