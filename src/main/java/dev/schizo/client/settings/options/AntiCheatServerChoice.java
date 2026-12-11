/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.settings.options;

import dev.schizo.client.settings.NamedEntry;
import java.util.Locale;

/** Server presets for the anti-cheat panel. AUTO matches the address on connect. */
public enum AntiCheatServerChoice implements NamedEntry {
   AUTO("Auto"),
   MANUAL("Manual"),
   TWO_B2T("2b2t"),
   SIX_B6T("6b6t"),
   GRIM("Grim"),
   NCP("NCP"),
   VULCAN("Vulcan");

   private final String displayName;

   AntiCheatServerChoice(String displayName) {
      this.displayName = displayName;
   }

   @Override
   public String getName() {
      return this.displayName;
   }

   /**
    * Maps a connect address to a concrete profile. AUTO stays AUTO only on hosts
    * the client does not recognize, so manual settings survive unknown servers.
    */
   public static AntiCheatServerChoice detect(String serverAddress) {
      if (serverAddress == null) {
         return MANUAL;
      }
      String normalized = serverAddress.toLowerCase(Locale.ROOT);
      if (normalized.contains("2b2t")) {
         return TWO_B2T;
      }
      if (normalized.contains("6b6t")) {
         return SIX_B6T;
      }
      if (normalized.contains("vulcan")) {
         return VULCAN;
      }
      if (normalized.contains("grim")) {
         return GRIM;
      }
      return MANUAL;
   }
}
