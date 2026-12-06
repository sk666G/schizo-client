/*
 * Licensed under the MIT License.
 * Java 21 / Minecraft 1.21.11 / Fabric client.
 */
package dev.schizo.client.modules.render;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

final class SearchRenderRangePolicy {
   private SearchRenderRangePolicy() {
   }

   static boolean isWithinSquaredRange(Vec3 eyePosition, BlockPos position, float squaredRange) {
      return eyePosition.distanceToSqr(position.getX(), position.getY(), position.getZ()) <= squaredRange;
   }
}
