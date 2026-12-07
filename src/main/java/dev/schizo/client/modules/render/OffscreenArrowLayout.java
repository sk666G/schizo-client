// Java 21 | Minecraft 1.21.11 Fabric client | Schizo
/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.modules.render;

/** Pure screen-space placement for directional player markers. */
final class OffscreenArrowLayout {
   private static final double AXIS_EPSILON = 1.0E-6D;

   private OffscreenArrowLayout() {
   }

   static Position atScreenEdge(
      float screenWidth,
      float screenHeight,
      float relativeYaw,
      float pitch,
      float edgeMargin,
      float arrowHalfExtent
   ) {
      if (!Float.isFinite(screenWidth) || !Float.isFinite(screenHeight)
         || screenWidth <= 0.0F || screenHeight <= 0.0F
         || !Float.isFinite(relativeYaw)) {
         return new Position(0.0F, 0.0F, 0.0F);
      }

      double centerX = screenWidth * 0.5D;
      double centerY = screenHeight * 0.5D;
      double margin = Float.isFinite(edgeMargin) ? Math.max(0.0D, edgeMargin) : 0.0D;
      double arrowExtent = Float.isFinite(arrowHalfExtent) ? Math.max(0.0D, arrowHalfExtent) : 0.0D;
      double inset = Math.min(Math.min(centerX, centerY), margin + arrowExtent);
      double halfWidth = Math.max(0.0D, centerX - inset);
      double halfHeight = Math.max(0.0D, centerY - inset);

      double wrappedYaw = Math.IEEEremainder(relativeYaw, 360.0D);
      double angle = Math.toRadians(wrappedYaw);
      double horizontal = Math.sin(angle);
      double clampedPitch = Float.isFinite(pitch) ? Math.max(-90.0D, Math.min(90.0D, pitch)) : 0.0D;
      double pitchFraction = Math.max(Math.abs(clampedPitch) / 90.0D, 0.4D);
      double vertical = -Math.cos(angle) * pitchFraction;

      double horizontalDistance = halfWidth > AXIS_EPSILON && Math.abs(horizontal) > AXIS_EPSILON
         ? halfWidth / Math.abs(horizontal)
         : Double.POSITIVE_INFINITY;
      double verticalDistance = halfHeight > AXIS_EPSILON && Math.abs(vertical) > AXIS_EPSILON
         ? halfHeight / Math.abs(vertical)
         : Double.POSITIVE_INFINITY;
      double distance = Math.min(horizontalDistance, verticalDistance);
      if (!Double.isFinite(distance) || distance < 0.0D) {
         distance = 0.0D;
      }

      double minX = Math.min(inset, centerX);
      double maxX = Math.max(minX, screenWidth - inset);
      double minY = Math.min(inset, centerY);
      double maxY = Math.max(minY, screenHeight - inset);
      float x = (float)Math.max(minX, Math.min(maxX, centerX + horizontal * distance));
      float y = (float)Math.max(minY, Math.min(maxY, centerY + vertical * distance));
      return new Position(x, y, (float)(wrappedYaw - 90.0D));
   }

   record Position(float x, float y, float rotationDegrees) {
   }
}
