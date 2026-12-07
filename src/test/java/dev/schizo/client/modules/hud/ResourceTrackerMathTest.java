// Java 21 | Minecraft 1.21.11 Fabric client | Schizo
package dev.schizo.client.modules.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ResourceTrackerMathTest {
   @Test
   void countAggregationIgnoresNegativeContributionsAndSaturates() {
      assertEquals(12, ResourceTrackerMath.addCount(5, 7));
      assertEquals(5, ResourceTrackerMath.addCount(5, -2));
      assertEquals(0, ResourceTrackerMath.addCount(-4, -2));
      assertEquals(Integer.MAX_VALUE,
         ResourceTrackerMath.addCount(Integer.MAX_VALUE - 2, 8));
   }

   @Test
   void emptyRowsRespectHideEmptyAndEditorPreview() {
      assertTrue(ResourceTrackerMath.shouldDisplay(0, true, false, false));
      assertFalse(ResourceTrackerMath.shouldDisplay(0, true, true, false));
      assertTrue(ResourceTrackerMath.shouldDisplay(0, true, true, true));
      assertFalse(ResourceTrackerMath.shouldDisplay(32, false, false, true));
      assertTrue(ResourceTrackerMath.shouldDisplay(1, true, true, false));
   }

   @Test
   void lowStockThresholdIsInclusiveAndRejectsInvalidCounts() {
      assertTrue(ResourceTrackerMath.isLowStock(0, 8));
      assertTrue(ResourceTrackerMath.isLowStock(8, 8));
      assertFalse(ResourceTrackerMath.isLowStock(9, 8));
      assertFalse(ResourceTrackerMath.isLowStock(-1, 8));
      assertFalse(ResourceTrackerMath.isLowStock(1, -1));
   }
}
