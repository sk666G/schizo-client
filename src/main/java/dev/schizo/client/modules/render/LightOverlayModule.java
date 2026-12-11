/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.modules.render;

import dev.schizo.client.ClientAccess;
import dev.schizo.client.events.EventHandler;
import dev.schizo.client.events.LocalPlayerTickEvent;
import dev.schizo.client.events.WorldRenderEvent;
import dev.schizo.client.modules.Module;
import dev.schizo.client.modules.ModuleCategory;
import dev.schizo.client.render.WorldBoxRenderer;
import dev.schizo.client.settings.NumberSetting;
import dev.schizo.client.settings.Setting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Marks blocks where hostile mobs can spawn. Positions are recomputed on a
 * bounded tick cadence, never per frame, and the list is capped so a torch-free
 * plains does not grow it without limit.
 */
public class LightOverlayModule extends Module {
   private static final int MAX_MARKERS = 512;
   private static final int SCAN_INTERVAL_TICKS = 10;

   private final Setting<Integer> radiusSetting;
   private final Setting<Integer> maxLightSetting;
   private final List<BlockPos> spawnable = new ArrayList<>();
   private int scanTicks;

   public LightOverlayModule() {
      super("LightOverlay", "Shows blocks where mobs can spawn.", ModuleCategory.RENDER);
      this.radiusSetting = this.add(new NumberSetting<>("Radius", 16, 4, 48).withUnit("m"));
      this.maxLightSetting = this.add(new NumberSetting<>("MaxLight", 0, 0, 15));
   }

   @Override
   public void onDisable() {
      this.spawnable.clear();
      this.scanTicks = 0;
   }

   @EventHandler
   private void onLocalPlayerTick(LocalPlayerTickEvent event) {
      if (this.isWorldUnavailable()) {
         return;
      }
      if (++this.scanTicks < SCAN_INTERVAL_TICKS) {
         return;
      }
      this.scanTicks = 0;
      ClientLevel level = ClientAccess.schizoMinecraft.level;
      Vec3 eye = ClientAccess.schizoMinecraft.player.position();
      int radius = this.radiusSetting.getValue();
      int maxLight = this.maxLightSetting.getValue();
      this.spawnable.clear();
      BlockPos origin = BlockPos.containing(eye);
      for (int dx = -radius; dx <= radius && this.spawnable.size() < MAX_MARKERS; dx++) {
         for (int dz = -radius; dz <= radius && this.spawnable.size() < MAX_MARKERS; dz++) {
            for (int dy = -4; dy <= 2 && this.spawnable.size() < MAX_MARKERS; dy++) {
               BlockPos floor = origin.offset(dx, dy, dz);
               BlockPos feet = floor.above();
               BlockState floorState = level.getBlockState(floor);
               if (!floorState.isFaceSturdy(level, floor, net.minecraft.core.Direction.UP)) {
                  continue;
               }
               if (!level.getBlockState(feet).isAir()) {
                  continue;
               }
               if (level.getBrightness(LightLayer.BLOCK, feet) > maxLight) {
                  continue;
               }
               this.spawnable.add(feet);
            }
         }
      }
   }

   @EventHandler
   private void onWorldRender(WorldRenderEvent.Main event) {
      if (!this.isWorldUnavailable() || this.spawnable.isEmpty()) {
         return;
      }
      Color fill = new Color(255, 0, 0, 50);
      Color outline = new Color(255, 0, 0, 160);
      Iterator<BlockPos> positions = this.spawnable.iterator();
      while (positions.hasNext()) {
         AABB box = new AABB(positions.next());
         WorldBoxRenderer.fillBox(event.getPoseStack(), box, fill);
         WorldBoxRenderer.outlineBox(event.getPoseStack(), box, outline, 1.0F);
      }
   }

   @Override
   public String getInfo() {
      return String.valueOf(this.spawnable.size());
   }
}
