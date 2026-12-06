package dev.schizo.client.modules.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class SearchRenderRangePolicyTest {
   @Test
   void includesPositionsExactlyOnRangeBoundary() {
      assertTrue(SearchRenderRangePolicy.isWithinSquaredRange(
         Vec3.ZERO, new BlockPos(3, 4, 0), 25.0F
      ));
   }

   @Test
   void excludesPositionsOutsideRange() {
      assertFalse(SearchRenderRangePolicy.isWithinSquaredRange(
         Vec3.ZERO, new BlockPos(3, 4, 1), 25.0F
      ));
   }

   @Test
   void includesPositionAtZeroRangeWhenAtEyeCoordinates() {
      assertTrue(SearchRenderRangePolicy.isWithinSquaredRange(
         new Vec3(1.0, 2.0, 3.0), new BlockPos(1, 2, 3), 0.0F
      ));
   }

   @Test
   void excludesNonMatchingPositionAtZeroRange() {
      assertFalse(SearchRenderRangePolicy.isWithinSquaredRange(
         Vec3.ZERO, BlockPos.ZERO.offset(0, 0, 1), 0.0F
      ));
   }
}
