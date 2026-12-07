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

final class ResourceTrackerMath {
   private ResourceTrackerMath() {
   }

   static int addCount(int current, int contribution) {
      int safeCurrent = Math.max(0, current);
      int safeContribution = Math.max(0, contribution);
      if (safeCurrent > Integer.MAX_VALUE - safeContribution) {
         return Integer.MAX_VALUE;
      }
      return safeCurrent + safeContribution;
   }

   static boolean shouldDisplay(int count, boolean enabled, boolean hideEmpty, boolean editorPreview) {
      return enabled && (editorPreview || !hideEmpty || count > 0);
   }

   static boolean isLowStock(int count, int threshold) {
      return count >= 0 && threshold >= 0 && count <= threshold;
   }
}
