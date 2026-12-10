/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/**
 * Zio presets are the delivery format for the supplied 180-module configuration,
 * so legacy key fallbacks are load-bearing, not cosmetic.
 */
class LegacyBrandingTest {
   private static JsonObject parse(String json) {
      return JsonParser.parseString(json).getAsJsonObject();
   }

   @Test
   void findsModuleUnderCanonicalName() {
      JsonObject config = parse("{\"Aura\":{\"enabled\":true}}");

      JsonElement found = LegacyBranding.findModuleConfig(config, "Aura");

      assertTrue(found.isJsonObject());
      assertTrue(found.getAsJsonObject().get("enabled").getAsBoolean());
   }

   @Test
   void fallsBackToLegacyKeyWhenCanonicalMissing() {
      JsonObject config = parse("{\"AntiVoid\":{\"enabled\":true}}");

      JsonElement found = LegacyBranding.findModuleConfig(config, "Avoid");

      assertTrue(found.isJsonObject());
   }

   @Test
   void returnsNullForUnknownModule() {
      JsonObject config = parse("{\"Aura\":{}}");

      assertNull(LegacyBranding.findModuleConfig(config, "NotAModule"));
   }

   @Test
   void renamesLegacyAutofarmFrequencySetting() {
      JsonObject module = parse("{\"settings\":{\"BPT\":5}}");

      JsonObject migrated = LegacyBranding.migrateModule("AutoFarm", module).getAsJsonObject();

      assertEquals(5, migrated.getAsJsonObject("settings").get("Frequency").getAsInt());
      assertFalse(migrated.getAsJsonObject("settings").has("BPT"));
   }

   @Test
   void migratesOnlyUntouchedWatermarkText() {
      JsonObject custom = parse("{\"settings\":{\"Text\":\"my custom mark\"}}");
      JsonObject untouched = parse("{\"settings\":{\"Text\":\"Mio\"}}");

      JsonObject keptCustom = LegacyBranding.migrateModule("Watermark", custom).getAsJsonObject();
      JsonObject replacedDefault = LegacyBranding.migrateModule("Watermark", untouched).getAsJsonObject();

      assertEquals("my custom mark", keptCustom.getAsJsonObject("settings").get("Text").getAsString());
      assertEquals("Schizo", replacedDefault.getAsJsonObject("settings").get("Text").getAsString());
   }

   @Test
   void leavesUnrelatedModuleBytesUntouched() {
      JsonObject module = parse("{\"settings\":{\"Range\":4.5}}");

      assertSame(module, LegacyBranding.migrateModule("KillAura", module));
   }
}
