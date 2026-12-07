// Java 21 | Minecraft 1.21.11 Fabric client | Schizo
package dev.schizo.client.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OffscreenArrowLayoutTest {
   @Test
   void placesCardinalDirectionsOnTheExpectedScreenEdges() {
      OffscreenArrowLayout.Position north = OffscreenArrowLayout.atScreenEdge(320, 180, 0, 0, 12, 5);
      OffscreenArrowLayout.Position east = OffscreenArrowLayout.atScreenEdge(320, 180, 90, 0, 12, 5);
      OffscreenArrowLayout.Position south = OffscreenArrowLayout.atScreenEdge(320, 180, 180, 0, 12, 5);
      OffscreenArrowLayout.Position west = OffscreenArrowLayout.atScreenEdge(320, 180, -90, 0, 12, 5);

      assertEquals(160.0F, north.x(), 0.001F);
      assertEquals(17.0F, north.y(), 0.001F);
      assertEquals(-90.0F, north.rotationDegrees(), 0.001F);

      assertEquals(303.0F, east.x(), 0.001F);
      assertEquals(90.0F, east.y(), 0.001F);
      assertEquals(0.0F, east.rotationDegrees(), 0.001F);

      assertEquals(160.0F, south.x(), 0.001F);
      assertEquals(163.0F, south.y(), 0.001F);
      assertEquals(90.0F, south.rotationDegrees(), 0.001F);

      assertEquals(17.0F, west.x(), 0.001F);
      assertEquals(90.0F, west.y(), 0.001F);
      assertEquals(-180.0F, west.rotationDegrees(), 0.001F);
   }

   @Test
   void keepsEveryAngleInsideTheViewportWithArrowClearance() {
      float width = 427.0F;
      float height = 239.0F;
      float inset = 19.0F;
      for (int yaw = -180; yaw <= 180; yaw += 5) {
         for (int pitch = -90; pitch <= 90; pitch += 15) {
            OffscreenArrowLayout.Position position =
               OffscreenArrowLayout.atScreenEdge(width, height, yaw, pitch, 14.0F, 5.0F);

            assertTrue(Float.isFinite(position.x()));
            assertTrue(Float.isFinite(position.y()));
            assertTrue(Float.isFinite(position.rotationDegrees()));
            assertTrue(position.x() >= inset - 0.001F);
            assertTrue(position.x() <= width - inset + 0.001F);
            assertTrue(position.y() >= inset - 0.001F);
            assertTrue(position.y() <= height - inset + 0.001F);
         }
      }
   }

   @Test
   void usesTheRemainingAxisWhenOnlyOneViewportDimensionCanFitTheMargin() {
      OffscreenArrowLayout.Position shortViewport =
         OffscreenArrowLayout.atScreenEdge(320.0F, 20.0F, 45.0F, 0.0F, 14.0F, 5.0F);
      OffscreenArrowLayout.Position narrowViewport =
         OffscreenArrowLayout.atScreenEdge(8.0F, 180.0F, 45.0F, 0.0F, 14.0F, 5.0F);

      assertEquals(310.0F, shortViewport.x(), 0.001F);
      assertEquals(10.0F, shortViewport.y(), 0.001F);
      assertEquals(4.0F, narrowViewport.x(), 0.001F);
      assertEquals(4.0F, narrowViewport.y(), 0.001F);
   }

   @Test
   void handlesSmallViewportsAndNonFinitePitchWithoutNanCoordinates() {
      OffscreenArrowLayout.Position small =
         OffscreenArrowLayout.atScreenEdge(8.0F, 6.0F, 45.0F, Float.NaN, 48.0F, 5.0F);
      OffscreenArrowLayout.Position invalid =
         OffscreenArrowLayout.atScreenEdge(Float.NaN, 180.0F, 0.0F, 0.0F, 12.0F, 5.0F);

      assertEquals(5.0F, small.x(), 0.001F);
      assertEquals(3.0F, small.y(), 0.001F);
      assertTrue(Float.isFinite(small.rotationDegrees()));
      assertEquals(0.0F, invalid.x(), 0.001F);
      assertEquals(0.0F, invalid.y(), 0.001F);
      assertEquals(0.0F, invalid.rotationDegrees(), 0.001F);
   }
}
