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
import dev.schizo.client.ClientContext;
import dev.schizo.client.events.EventHandler;
import dev.schizo.client.events.LocalPlayerTickEvent;
import dev.schizo.client.managers.RotationManager;
import dev.schizo.client.modules.Module;
import dev.schizo.client.modules.ModuleCategory;
import dev.schizo.client.settings.NumberSetting;
import dev.schizo.client.settings.Setting;
import dev.schizo.client.utils.math.Vec3Utils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Walks an expanding square spiral away from the spot where it was enabled.
 * Generates the path once at enable time and reuses it; no per-tick allocation.
 */
public class SpiralModule extends Module {
   /** Ring count times legs per ring times a small safety factor. */
   private static final int MAX_WAYPOINTS = 2048;
   private static final float LEG_START = 3.0F;
   private static final float LEG_GROWTH = 3.0F;
   private static final float REACHED_DISTANCE = 2.5F;
   private static final int ROTATION_PRIORITY = 2;

   private final Setting<Integer> sizeSetting;
   private final List<Vec3> waypoints;
   private int waypointIndex;

   public SpiralModule() {
      super("Spiral", "Walks an expanding square spiral.", ModuleCategory.MOVEMENT);
      this.sizeSetting = this.add(new NumberSetting<>("Size", 5, 1, 20));
      this.waypoints = new ArrayList<>(MAX_WAYPOINTS);
   }

   @Override
   public void onEnable() {
      this.waypointIndex = 0;
      this.waypoints.clear();

      LocalPlayer player = ClientAccess.schizoMinecraft.player;
      if (player == null) {
         return;
      }

      this.generateWaypoints(player.position(), this.sizeSetting.getValue());
   }

   @Override
   public void onDisable() {
      this.waypoints.clear();
      this.waypointIndex = 0;
   }

   /**
    * Square spiral: two legs per length, length growing by {@link #LEG_GROWTH} each pair.
    * The previous generator advanced in 90 degree jumps of a constantly growing radius,
    * which produced points hundreds of blocks away on the first leg.
    */
   private void generateWaypoints(Vec3 origin, int ringCount) {
      double x = origin.x;
      double y = origin.y;
      double z = origin.z;
      this.waypoints.add(new Vec3(x, y, z));

      double[][] directions = {{1.0D, 0.0D}, {0.0D, 1.0D}, {-1.0D, 0.0D}, {0.0D, -1.0D}};
      int legsPerRing = 4;
      for (int leg = 0; leg < ringCount * legsPerRing && this.waypoints.size() < MAX_WAYPOINTS; leg++) {
         double[] direction = directions[leg % directions.length];
         float legLength = LEG_START + (float)(leg / 2) * LEG_GROWTH;

         x += direction[0] * legLength;
         z += direction[1] * legLength;

         // Skip the duplicate leg end when two legs meet in the same corner.
         Vec3 next = new Vec3(x, y, z);
         if (!next.equals(this.waypoints.get(this.waypoints.size() - 1))) {
            this.waypoints.add(next);
         }
      }
   }

   @EventHandler
   private void onLocalPlayerTickEvent(LocalPlayerTickEvent event) {
      LocalPlayer player = ClientAccess.schizoMinecraft.player;
      if (player == null || ClientContext.rotationManager == null || this.waypoints.isEmpty()) {
         return;
      }

      if (this.waypointIndex >= this.waypoints.size()) {
         this.waypointIndex = 0;
      }

      Vec3 waypoint = this.waypoints.get(this.waypointIndex);
      float[] rotations = RotationManager.getRotationsToPosition(waypoint);
      if (rotations != null && rotations.length >= 1) {
         ClientContext.rotationManager.requestRotation(rotations, ROTATION_PRIORITY);
      }

      if (Vec3Utils.horizontalDistance(waypoint, player.position()) < REACHED_DISTANCE) {
         this.waypointIndex++;
      }
   }

   @Override
   public String getInfo() {
      return this.waypointIndex + "/" + this.waypoints.size();
   }
}
