// Java 21 | Minecraft 1.21.11 Fabric client | Schizo
package dev.schizo.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class VertexGeometryCircleTest {
   private static final float RADIUS = 2.5F;
   private static final int SEGMENTS = 32;

   @Test
   void segmentsFormAClosedRingAtTheRequestedRadius() {
      List<Segment> segments = new ArrayList<>();
      VertexGeometry.forEachCircleSegment(RADIUS, SEGMENTS, (start, end) ->
         segments.add(new Segment(new Point(start.x(), start.z()), new Point(end.x(), end.z())))
      );

      assertEquals(SEGMENTS, segments.size());
      Point first = segments.getFirst().start();
      Point last = segments.getLast().end();
      assertEquals(RADIUS, first.x(), 1.0E-6F);
      assertEquals(0.0F, first.z(), 1.0E-6F);
      assertEquals(first.x(), last.x(), 1.0E-5F);
      assertEquals(first.z(), last.z(), 1.0E-5F);

      for (Segment segment : segments) {
         assertRadius(segment.start());
         assertRadius(segment.end());
      }
   }

   @Test
   void rejectsFewerThanTwoSegments() {
      assertThrows(IllegalArgumentException.class,
         () -> VertexGeometry.forEachCircleSegment(RADIUS, 1, (start, end) -> { }));
   }

   private static void assertRadius(Point point) {
      assertEquals(RADIUS, Math.hypot(point.x(), point.z()), 1.0E-5F);
   }

   private record Point(float x, float z) { }
   private record Segment(Point start, Point end) { }
}
