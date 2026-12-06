/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.modules.player;

import dev.schizo.client.ClientAccess;
import dev.schizo.client.ClientContext;
import dev.schizo.client.events.EventHandler;
import dev.schizo.client.events.LocalPlayerPreTickEvent;
import dev.schizo.client.events.MinecraftDisconnectEvent;
import dev.schizo.client.events.MultiPlayerGameModeStartDestroyBlockEvent;
import dev.schizo.client.utils.world.BlockBreakingState;
import dev.schizo.client.utils.network.PacketSender;
import dev.schizo.client.settings.SettingLabelCondition;
import dev.schizo.client.utils.inventory.InventoryUtils;
import dev.schizo.client.utils.world.WorldUtils;
import dev.schizo.client.managers.ModuleRegistry;
import dev.schizo.client.modules.Module;
import dev.schizo.client.modules.ModuleCategory;
import dev.schizo.client.modules.client.AntiCheatModule;
import dev.schizo.client.settings.BooleanSetting;
import dev.schizo.client.settings.NumberSetting;
import dev.schizo.client.settings.Setting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class AutoToolModule extends Module {
   private static AntiCheatModule antiCheatModule;
   private static NukerModule nukerModule;
   public final Setting<Float> blockDamageSetting;
   private final Setting<Boolean> inventorySetting;
   private final Setting<Boolean> swapBackSetting;
   public final Setting<Boolean> noBreakDelaySetting;
   private int swapBackSlot = -1;
   private boolean swapBackPending;
   private boolean inventorySwapActive;
   private int inventorySwapHotbarSlot = -1;
   private LocalPlayer inventorySwapPlayer;
   private AbstractContainerMenu inventorySwapMenu;
   private Connection inventorySwapConnection;
   private ItemStack inventorySwapToolStack;
   private ItemStack inventorySwapReplacedStack;

   public boolean isBlockDamageOverrideActive() {
      if (!this.isToggled()) {
         return false;
      }

      Setting<Float> blockDamage = this.blockDamageSetting;
      return !blockDamage.isAtMaximum();
   }
   @EventHandler
   private void onMinecraftDisconnect(MinecraftDisconnectEvent event) {
      this.clearSwapState();
   }

   @Override
   public void onDisable() {
      try {
         if (!this.isWorldUnavailable() && this.swapBackPending && this.swapBackSetting.getValue()) {
            if (this.inventorySwapActive) {
               this.restoreInventorySwap();
            } else {
               InventoryUtils.selectHotbarSlot(this.swapBackSlot);
            }
         }
      } catch (RuntimeException restoreFailure) {
         ClientAccess.logger.warn("Could not restore AutoTool inventory state while disabling", restoreFailure);
      } finally {
         this.clearSwapState();
      }
   }

   private void clearSwapState() {
      this.swapBackSlot = -1;
      this.swapBackPending = false;
      this.inventorySwapActive = false;
      this.clearInventorySwapOwnership();
   }

   private void clearInventorySwapOwnership() {
      this.inventorySwapHotbarSlot = -1;
      this.inventorySwapPlayer = null;
      this.inventorySwapMenu = null;
      this.inventorySwapConnection = null;
      this.inventorySwapToolStack = null;
      this.inventorySwapReplacedStack = null;
   }

   private boolean restoreInventorySwap() {
      Minecraft minecraft = ClientAccess.schizoMinecraft;
      LocalPlayer player = minecraft == null ? null : minecraft.player;
      ItemStack activeToolStack = player != null && this.inventorySwapHotbarSlot >= 0
         && this.inventorySwapHotbarSlot < 9
         ? player.getInventory().getItem(this.inventorySwapHotbarSlot)
         : null;
      ItemStack activeReplacedStack = player != null && this.swapBackSlot >= 0
         && this.swapBackSlot < 36
         ? player.getInventory().getItem(this.swapBackSlot)
         : null;
      Connection activeConnection = minecraft == null ? null : ClientAccess.currentPlayConnection();
      boolean worldAvailable = minecraft != null && !this.isWorldUnavailable();

      if (!AutoToolSwapRestorePolicy.canRestoreInventorySwap(
         worldAvailable,
         this.inventorySwapPlayer,
         player,
         this.inventorySwapMenu,
         player == null ? null : player.containerMenu,
         this.inventorySwapConnection,
         activeConnection,
         this.inventorySwapToolStack,
         activeToolStack,
         this.inventorySwapReplacedStack,
         activeReplacedStack,
         this.swapBackSlot,
         this.inventorySwapHotbarSlot
      )) {
         return false;
      }

      InventoryUtils.swapWithHotbarSlot(
         InventoryUtils.toMenuSlot(this.swapBackSlot),
         this.inventorySwapHotbarSlot
      );
      return true;
   }

   @EventHandler
   private void onMultiPlayerGameModeStartDestroyBlockEvent(
      MultiPlayerGameModeStartDestroyBlockEvent event
   ) {
      if (nukerModule.isToggled()) {
         NukerModule activeNuker = nukerModule;
         BlockPos nukerPos = event.getPos();
         if (activeNuker.canMineBlock(nukerPos)) {
            return;
         }
      }

      if (!this.isBlockDamageOverrideActive()) {
         return;
      }

      this.onLocalPlayerPreTickEvent(null);
      BlockPos blockPos = event.getPos();
      Direction direction = event.getDirection();
      ClientLevel level = ClientAccess.schizoMinecraft.level;
      BlockState blockState = level.getBlockState(blockPos);
      ItemStack heldItem = ClientAccess.schizoMinecraft.player.getMainHandItem();
      boolean onGround = ClientAccess.schizoMinecraft.player.onGround();
      double blockDamage = WorldUtils.getBreakProgress(heldItem, blockState, onGround);
      Setting<Float> blockDamageSetting = this.blockDamageSetting;
      Float threshold = blockDamageSetting.getValue();
      if (blockDamage < threshold.floatValue()) {
         return;
      }
      if (event.isCancelled()) {
         return;
      }

      if (!WorldUtils.canMineBlock(blockPos)) {
         return;
      }

      Action startAction = Action.START_DESTROY_BLOCK;
      PacketSender.sendPlayerAction(startAction, blockPos, direction);
      Action stopAction = Action.STOP_DESTROY_BLOCK;
      PacketSender.sendPlayerAction(stopAction, blockPos, direction);
      if (antiCheatModule.is2b2tEnabled()) {
         Action abortAction = Action.ABORT_DESTROY_BLOCK;
         PacketSender.sendPlayerAction(abortAction, blockPos, direction);
      }

      ClientContext.worldStateManager.destroyBlockPredicted(blockPos);
      event.cancel();
   }

   @EventHandler
   private void onLocalPlayerPreTickEvent(LocalPlayerPreTickEvent tickEvent) {
      BlockPos breakingPos = ((BlockBreakingState)ClientAccess.schizoMinecraft.gameMode).getCurrentBreakingBlock();
      if (tickEvent == null) {
         HitResult hitResult = ClientAccess.schizoMinecraft.hitResult;
         if (hitResult instanceof BlockHitResult blockHit) {
            breakingPos = blockHit.getBlockPos();
         }
      }

      if (breakingPos != null && ClientAccess.schizoMinecraft.options.keyAttack.isDown()) {
         if (!this.swapBackPending && !this.inventorySwapActive) {
            this.swapBackSlot = InventoryUtils.getSelectedSlot();
         }
         this.swapBackPending = true;
         Boolean inventorySearch = this.inventorySetting.getValue();
         boolean hotbarOnly = !inventorySearch;
         int bestToolSlot = InventoryUtils.findBestToolSlot(breakingPos, hotbarOnly);
         if (this.inventorySetting.getValue()) {
            if (bestToolSlot > (9) && !this.inventorySwapActive) {
               LocalPlayer player = ClientAccess.schizoMinecraft.player;
               int selectedHotbarSlot = InventoryUtils.getSelectedSlot();
               this.swapBackSlot = bestToolSlot;
               InventoryUtils.swapIntoSelectedSlot(bestToolSlot);
               this.inventorySwapHotbarSlot = selectedHotbarSlot;
               this.inventorySwapPlayer = player;
               this.inventorySwapMenu = player.containerMenu;
               this.inventorySwapConnection = ClientAccess.currentPlayConnection();
               this.inventorySwapToolStack = player.getInventory().getItem(selectedHotbarSlot);
               this.inventorySwapReplacedStack = player.getInventory().getItem(bestToolSlot);
               this.inventorySwapActive = true;
               return;
            }
         }

         if (!this.inventorySwapActive) {
            InventoryUtils.selectHotbarSlotForPlacement(bestToolSlot);
         }
         return;
      }

      Setting<Boolean> swapBackSetting = this.swapBackSetting;
      Boolean swapBack = swapBackSetting.getValue();
      if (!swapBack) {
         this.swapBackPending = false;
         this.inventorySwapActive = false;
         this.clearInventorySwapOwnership();
         this.swapBackSlot = InventoryUtils.getSelectedSlot();
         return;
      }
      if (this.swapBackPending) {
         this.swapBackPending = false;
         if (this.inventorySwapActive) {
            this.restoreInventorySwap();
            this.inventorySwapActive = false;
            this.clearInventorySwapOwnership();
            return;
         }

         int restoreSlot = this.swapBackSlot;
         InventoryUtils.selectHotbarSlot(restoreSlot);
      } else if (!this.inventorySwapActive) {
         this.swapBackSlot = InventoryUtils.getSelectedSlot();
      }
   }

   public static void bindModules(ModuleRegistry moduleRegistry) {
      antiCheatModule = (AntiCheatModule)moduleRegistry.getModule(
         AntiCheatModule.class
      );
      nukerModule = (NukerModule)moduleRegistry.getModule(
         NukerModule.class
      );
   }

   public AutoToolModule() {
      super("AutoTool", "Equips the best tool to use on a block for you.", ModuleCategory.PLAYER, new String[0]);
      this.blockDamageSetting = this.add(new NumberSetting<>("BlockDamage", 1.0F, 0.7F, 1.0F));
      this.inventorySetting = this.add(new BooleanSetting("Inventory", false));
      this.swapBackSetting = this.add(new BooleanSetting("SwapBack", false));
      this.noBreakDelaySetting = this.add(new BooleanSetting("NoBreakDelay", false));
      Setting<Float> vanillaBlockDamageSetting = this.blockDamageSetting;

      SettingLabelCondition maximumValueMarker = SettingLabelCondition.MAX;

      vanillaBlockDamageSetting.setBoundaryLabel("Vanilla", maximumValueMarker);
   }

}
