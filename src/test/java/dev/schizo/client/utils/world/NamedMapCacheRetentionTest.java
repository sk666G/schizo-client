package dev.schizo.client.utils.world;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NamedMapCacheRetentionTest {
   @Test
   void missingWorldDataRetainsLastKnownNamedMap() {
      Map<String, String> cache = new HashMap<>();
      cache.put("map", "persisted");
      MapDataCache.NamedMapUpdates.remember(cache, "map", () -> null);
      assertEquals("persisted", cache.get("map"));
      assertEquals(1, cache.size());
   }

   @Test
   void validWorldDataReplacesCachedDataAndMissingNewMapsAreNotInserted() {
      Map<String, String> cache = new HashMap<>();
      MapDataCache.NamedMapUpdates.remember(cache, "map", () -> "old");
      MapDataCache.NamedMapUpdates.remember(cache, "map", () -> "new");
      MapDataCache.NamedMapUpdates.remember(cache, "missing", () -> null);
      assertEquals(Map.of("map", "new"), cache);
   }

   @Test
   void fullCacheStillRefreshesExistingNamesButDoesNotResolveNewNames() {
      Map<String, String> cache = new HashMap<>();
      for (int i = 0; i < MapCacheReader.MAX_MAPS; i++) {
         cache.put("map-" + i, "old");
      }
      MapDataCache.NamedMapUpdates.remember(cache, "overflow", () -> fail("Unexpected lookup"));
      MapDataCache.NamedMapUpdates.remember(cache, "map-0", () -> null);
      assertEquals("old", cache.get("map-0"));
      MapDataCache.NamedMapUpdates.remember(cache, "map-0", () -> "updated");
      assertEquals("updated", cache.get("map-0"));
      assertFalse(cache.containsKey("overflow"));
      assertEquals(MapCacheReader.MAX_MAPS, cache.size());
   }
}
