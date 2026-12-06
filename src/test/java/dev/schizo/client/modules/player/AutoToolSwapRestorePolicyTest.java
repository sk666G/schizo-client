package dev.schizo.client.modules.player;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AutoToolSwapRestorePolicyTest {
   @Test
   void restoresOnlyWhenPlayerMenuConnectionAndBothSwappedStacksAreStillOwned() {
      Object player = new Object();
      Object menu = new Object();
      Object connection = new Object();
      Object tool = new Object();
      Object replaced = new Object();

      assertTrue(AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         true, player, player, menu, menu, connection, connection,
         tool, tool, replaced, replaced, 12, 4
      ));
      assertFalse(AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         false, player, player, menu, menu, connection, connection,
         tool, tool, replaced, replaced, 12, 4
      ));
      assertFalse(AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         true, player, new Object(), menu, menu, connection, connection,
         tool, tool, replaced, replaced, 12, 4
      ));
      assertFalse(AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         true, player, player, menu, new Object(), connection, connection,
         tool, tool, replaced, replaced, 12, 4
      ));
      assertFalse(AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         true, player, player, menu, menu, new Object(), connection,
         tool, tool, replaced, replaced, 12, 4
      ));
      assertFalse(AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         true, player, player, menu, menu, connection, connection,
         new Object(), tool, replaced, replaced, 12, 4
      ));
      assertFalse(AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         true, player, player, menu, menu, connection, connection,
         tool, tool, replaced, new Object(), 12, 4
      ));
      assertFalse(AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         true, player, player, menu, menu, connection, connection,
         tool, tool, replaced, replaced, 36, 4
      ));
      assertFalse(AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         true, player, player, menu, menu, connection, connection,
         tool, tool, replaced, replaced, 12, 9
      ));
   }

   @Test
   void allowsRestorationToOriginalHotbarSlotAfterTheUserChangesSelection() {
      Object player = new Object();
      Object menu = new Object();
      Object connection = new Object();
      Object tool = new Object();
      Object replaced = new Object();

      assertTrue(AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         true, player, player, menu, menu, connection, connection,
         tool, tool, replaced, replaced, 12, 2
      ));
   }
}
