// Java 21 | Minecraft 1.21.11 Fabric client | Schizo
/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.modules.hud;

import java.util.Locale;

final class TargetHudMath {
   private TargetHudMath() {
   }

   static float healthFraction(float health, float maximumHealth) {
      if (!Float.isFinite(health) || !Float.isFinite(maximumHealth) || maximumHealth <= 0.0F) {
         return 0.0F;
      }
      return Math.max(0.0F, Math.min(1.0F, health / maximumHealth));
   }

   static String formatHealth(float health) {
      if (!Float.isFinite(health)) {
         return "0.0";
      }
      return String.format(Locale.ROOT, "%.1f", Math.max(0.0F, health));
   }

   static String formatDistance(float distance) {
      if (!Float.isFinite(distance) || distance < 0.0F) {
         return "—";
      }
      return String.format(Locale.ROOT, "%.1f", distance);
   }
}
