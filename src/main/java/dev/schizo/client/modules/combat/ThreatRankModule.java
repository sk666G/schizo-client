/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.modules.combat;

import dev.schizo.client.ClientAccess;
import dev.schizo.client.events.EventHandler;
import dev.schizo.client.events.LocalPlayerTickEvent;
import dev.schizo.client.modules.Module;
import dev.schizo.client.modules.ModuleCategory;
import dev.schizo.client.settings.NumberSetting;
import dev.schizo.client.settings.Setting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Ranks the closest threats so the aura can be pointed at the player who can
 * actually kill you: distance first, then health, then armour. Nothing is sent —
 * this only publishes a score for the HUD and for targeting helpers.
 */
public class ThreatRankModule extends Module {
   private final Setting<Double> rangeSetting;
   private Player currentThreat;
   private double currentScore;

   public ThreatRankModule() {
      super("ThreatRank", "Scores nearby players by how dangerous they are.", ModuleCategory.COMBAT);
      this.rangeSetting = this.add(new NumberSetting<>("Range", 12.0, 3.0, 32.0).withUnit("m"));
   }

   @EventHandler
   private void onLocalPlayerTick(LocalPlayerTickEvent event) {
      if (this.isWorldUnavailable()) {
         this.currentThreat = null;
         this.currentScore = 0.0;
         return;
      }
      LocalPlayer self = ClientAccess.schizoMinecraft.player;
      double range = this.rangeSetting.getValue();
      Player best = null;
      double bestScore = Double.MAX_VALUE;
      for (Player candidate : ClientAccess.schizoMinecraft.level.players()) {
         if (candidate == self || !candidate.isAlive() || candidate.isSpectator()) {
            continue;
         }
         double distance = self.distanceToSqr(candidate);
         if (distance > range * range) {
            continue;
         }
         double score = Math.sqrt(distance)
            + candidate.getHealth() * 0.25
            + candidate.getArmorValue() * 0.35;
         if (score < bestScore) {
            bestScore = score;
            best = candidate;
         }
      }
      this.currentThreat = best;
      this.currentScore = best == null ? 0.0 : bestScore;
   }

   public Player getCurrentThreat() {
      return this.currentThreat;
   }

   public double getCurrentScore() {
      return this.currentScore;
   }

   @Override
   public String getInfo() {
      return this.currentThreat == null ? "-" : this.currentThreat.getName().getString();
   }
}
