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

/**
 * One-click server anti-cheat presets. Each profile writes the individual
 * AntiCheat settings; {@link #CUSTOM} leaves whatever the user configured alone.
 */
public enum AntiCheatProfileChoice implements NamedEntry {
   VANILLA("Vanilla"),
   NCP("NCP"),
   GRIM("Grim"),
   GRIM_STRICT("GrimStrict"),
   VULCAN("Vulcan"),
   CUSTOM("Custom");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   AntiCheatProfileChoice(String displayName) {
      this.displayName = displayName;
   }
}
