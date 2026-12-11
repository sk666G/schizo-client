/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.modules.movement;

import dev.schizo.client.ClientAccess;
import dev.schizo.client.events.EventHandler;
import dev.schizo.client.events.LocalPlayerTickEvent;
import dev.schizo.client.modules.Module;
import dev.schizo.client.modules.ModuleCategory;
import dev.schizo.client.settings.BooleanSetting;
import dev.schizo.client.settings.Setting;
import net.minecraft.client.player.LocalPlayer;

/**
 * Keeps a long walk moving: sprint is held, and a blocked path is hopped instead
 * of stalling. It only drives local input state, so the server still sees normal
 * movement packets at the vanilla rate.
 */
public class FarHaulModule extends Module {
   private final Setting<Boolean> sprintSetting;
   private final Setting<Boolean> hopSetting;

   public FarHaulModule() {
      super("FarHaul", "Sustained sprint and hop assist for long-distance travel.", ModuleCategory.MOVEMENT);
      this.sprintSetting = this.add(new BooleanSetting("Sprint", true));
      this.hopSetting = this.add(new BooleanSetting("Hop", true));
   }

   @EventHandler
   private void onLocalPlayerTick(LocalPlayerTickEvent event) {
      if (this.isWorldUnavailable()) {
         return;
      }
      LocalPlayer player = ClientAccess.schizoMinecraft.player;
      if (player == null || ClientAccess.schizoMinecraft.screen != null) {
         return;
      }
      if (this.sprintSetting.getValue() && !player.isShiftKeyDown() && !player.isUsingItem()) {
         player.setSprinting(true);
      }
      if (this.hopSetting.getValue()
         && player.onGround()
         && player.horizontalCollision
         && player.input.keyPresses.forward()) {
         player.jumpFromGround();
      }
   }

   @Override
   public String getInfo() {
      return this.hopSetting.getValue() ? "hop" : "sprint";
   }
}
