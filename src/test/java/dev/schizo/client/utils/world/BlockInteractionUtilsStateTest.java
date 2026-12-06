package dev.schizo.client.utils.world;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BlockInteractionUtilsStateTest {
   @Test
   void clearsPlacementFlagAfterSuccessfulAction() {
      BlockInteractionUtils.isPlacingBlock = false;

      BlockInteractionUtils.runWithPlacementFlag(() -> assertTrue(BlockInteractionUtils.isPlacingBlock));

      assertFalse(BlockInteractionUtils.isPlacingBlock);
   }

   @Test
   void restoresPlacementFlagAfterActionFailure() {
      BlockInteractionUtils.isPlacingBlock = false;
      IllegalStateException expected = new IllegalStateException("placement failed");

      IllegalStateException actual = assertThrows(
         IllegalStateException.class,
         () -> BlockInteractionUtils.runWithPlacementFlag(() -> {
            assertTrue(BlockInteractionUtils.isPlacingBlock);
            throw expected;
         })
      );

      assertSame(expected, actual);
      assertFalse(BlockInteractionUtils.isPlacingBlock);
   }

   @Test
   void preservesAnExistingPlacementScope() {
      BlockInteractionUtils.isPlacingBlock = true;
      try {
         BlockInteractionUtils.runWithPlacementFlag(() -> assertTrue(BlockInteractionUtils.isPlacingBlock));
         assertTrue(BlockInteractionUtils.isPlacingBlock);
      } finally {
         BlockInteractionUtils.isPlacingBlock = false;
      }
   }
}
