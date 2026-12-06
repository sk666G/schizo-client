package dev.schizo.client.modules.player;

final class AutoToolSwapRestorePolicy {
   private AutoToolSwapRestorePolicy() {
   }

   static boolean canRestoreInventorySwap(
      boolean worldAvailable,
      Object expectedPlayer,
      Object activePlayer,
      Object expectedMenu,
      Object activeMenu,
      Object expectedConnection,
      Object activeConnection,
      Object expectedToolStack,
      Object activeToolStack,
      Object expectedReplacedStack,
      Object activeReplacedStack,
      int inventorySlot,
      int hotbarSlot
   ) {
      return worldAvailable
         && expectedPlayer != null
         && expectedPlayer == activePlayer
         && expectedMenu != null
         && expectedMenu == activeMenu
         && expectedConnection != null
         && expectedConnection == activeConnection
         && expectedToolStack != null
         && expectedToolStack == activeToolStack
         && expectedReplacedStack != null
         && expectedReplacedStack == activeReplacedStack
         && inventorySlot >= 0
         && inventorySlot < 36
         && hotbarSlot >= 0
         && hotbarSlot < 9;
   }
}
