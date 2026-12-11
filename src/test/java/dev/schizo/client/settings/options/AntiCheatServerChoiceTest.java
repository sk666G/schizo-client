/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.settings.options;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Server detection decides which anti-cheat profile is armed on join, so a
 * missed hostname silently weakens every movement packet. Keep it exact.
 */
class AntiCheatServerChoiceTest {
   @Test
   void detectsTwoB2t() {
      assertEquals(AntiCheatServerChoice.TWO_B2T, AntiCheatServerChoice.detect("2b2t.org"));
      assertEquals(AntiCheatServerChoice.TWO_B2T, AntiCheatServerChoice.detect("connect.2b2t.org"));
      assertEquals(AntiCheatServerChoice.TWO_B2T, AntiCheatServerChoice.detect("2B2T.ORG"));
   }

   @Test
   void detectsSixB6t() {
      assertEquals(AntiCheatServerChoice.SIX_B6T, AntiCheatServerChoice.detect("6b6t.org"));
      assertEquals(AntiCheatServerChoice.SIX_B6T, AntiCheatServerChoice.detect("play.6b6t.org"));
   }

   @Test
   void detectsNamedAntiCheats() {
      assertEquals(AntiCheatServerChoice.GRIM, AntiCheatServerChoice.detect("grim.example.net"));
      assertEquals(AntiCheatServerChoice.VULCAN, AntiCheatServerChoice.detect("vulcan.example.net"));
   }

   @Test
   void fallsBackToManual() {
      assertEquals(AntiCheatServerChoice.MANUAL, AntiCheatServerChoice.detect("localhost:25565"));
      assertEquals(AntiCheatServerChoice.MANUAL, AntiCheatServerChoice.detect(null));
   }

   @Test
   void displayNamesAreUserFacing() {
      assertEquals("2b2t", AntiCheatServerChoice.TWO_B2T.getName());
      assertEquals("6b6t", AntiCheatServerChoice.SIX_B6T.getName());
   }
}
