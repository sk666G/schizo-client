// Java 21 | Minecraft 1.21.11 Fabric client | Schizo
/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.modules.hud;

import dev.schizo.client.ClientAccess;
import dev.schizo.client.ClientContext;
import dev.schizo.client.events.EventHandler;
import dev.schizo.client.events.MinecraftDisconnectEvent;
import dev.schizo.client.modules.HudWidgetModule;
import dev.schizo.client.modules.combat.AuraModule;
import dev.schizo.client.managers.AliasRegistry;
import dev.schizo.client.render.ColorUtils;
import dev.schizo.client.render.FontRenderer;
import dev.schizo.client.render.GuiDrawUtils;
import dev.schizo.client.render.ResizableHudWidgetRenderer;
import dev.schizo.client.settings.BooleanSetting;
import dev.schizo.client.settings.Setting;
import dev.schizo.client.settings.options.HudAnchor;
import dev.schizo.client.utils.FloatAnimation;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class TargetHudModule extends HudWidgetModule {
   private static final float WIDTH = 140.0F;
   private static final float HEIGHT = 38.0F;
   private static final Color BACKGROUND = new Color(10, 12, 16, 218);
   private static final Color TRACK = new Color(255, 255, 255, 38);
   private static final Color BORDER = new Color(255, 255, 255, 52);
   private static final Color ABSORPTION = new Color(255, 190, 80, 235);

   private final Setting<Boolean> distanceSetting;
   private final Setting<Boolean> absorptionSetting;
   private final FloatAnimation visibilityAnimation = new FloatAnimation();
   private LivingEntity lastTarget;

   private LivingEntity getTarget() {
      LocalPlayer player = ClientAccess.schizoMinecraft.player;
      if (player == null || ClientAccess.schizoMinecraft.level == null) {
         return null;
      }

      AuraModule aura = ClientContext.getModule(AuraModule.class);
      if (aura != null && aura.isToggled()) {
         Entity auraTarget = aura.getTarget();
         if (auraTarget instanceof LivingEntity living && living != player && living.isAlive()) {
            return living;
         }
      }

      if (ClientAccess.schizoMinecraft.hitResult instanceof EntityHitResult hit) {
         Entity hitEntity = hit.getEntity();
         if (hitEntity instanceof LivingEntity living && living != player && living.isAlive()) {
            return living;
         }
      }
      return null;
   }

   private String getTargetName(LivingEntity target) {
      if (target instanceof Player player) {
         AliasRegistry aliases = ClientContext.aliasRegistry;
         if (aliases != null) {
            return aliases.getPlayerAlias(player);
         }
      }
      return target.getDisplayName().getString();
   }

   @Override
   public float[] calculateDimensions() {
      LivingEntity target = this.getTarget();
      if (target != null) {
         this.lastTarget = target;
         this.visibilityAnimation.setTarget(1.0F, 140L);
      } else if (this.isInHudEditor()) {
         this.visibilityAnimation.setValue(1.0F);
      } else {
         this.visibilityAnimation.setTarget(0.0F, 140L);
      }

      float opacity = this.visibilityAnimation.getValue();
      if (this.isInHudEditor() || opacity > 0.01F) {
         return this.dimensions(WIDTH, HEIGHT);
      }
      this.lastTarget = null;
      return this.dimensions(0.0F, 0.0F);
   }

   @Override
   public void renderContent(PoseStack poses) {
      LivingEntity currentTarget = this.getTarget();
      boolean preview = currentTarget == null && this.isInHudEditor();
      if (currentTarget != null) {
         this.lastTarget = currentTarget;
      }

      LivingEntity target = currentTarget != null ? currentTarget : this.lastTarget;
      if (target == null && !preview) {
         return;
      }

      LocalPlayer player = ClientAccess.schizoMinecraft.player;
      float health = preview ? 18.0F : target.getHealth();
      float maxHealth = preview ? 20.0F : target.getMaxHealth();
      float absorption = preview ? 0.0F : target.getAbsorptionAmount();
      float distance = preview ? 12.4F : player == null ? 0.0F : player.distanceTo(target);
      float opacity = preview ? 1.0F : this.visibilityAnimation.getValue();

      Color accent = ColorUtils.multiplyAlpha(this.getHudColor(this.getRenderer().getY()), opacity);
      GuiDrawUtils.fillRect(poses, 0.0F, 0.0F, WIDTH, HEIGHT, ColorUtils.multiplyAlpha(BACKGROUND, opacity));
      GuiDrawUtils.fillRect(poses, 0.0F, 0.0F, 2.0F, HEIGHT, accent);
      GuiDrawUtils.drawRectOutline(poses, 0.0F, 0.0F, WIDTH, HEIGHT, ColorUtils.multiplyAlpha(BORDER, opacity));

      FontRenderer font = FontRenderer.INSTANCE;
      String name = preview ? "Target Player" : this.getTargetName(target);
      String displayName = this.fitName(name, font, WIDTH - 14.0F);
      font.drawWithShadow(poses, displayName, 7.0F, 4.0F,
         ColorUtils.multiplyAlpha(Color.WHITE, opacity));

      String healthText = TargetHudMath.formatHealth(health) + " / " + TargetHudMath.formatHealth(maxHealth);
      font.drawWithShadow(poses, healthText, 7.0F, 16.0F,
         ColorUtils.multiplyAlpha(new Color(218, 222, 230), opacity));
      if (this.distanceSetting.getValue()) {
         String distanceText = TargetHudMath.formatDistance(distance) + "m";
         float distanceX = WIDTH - 7.0F - font.getWidth(distanceText);
         font.drawWithShadow(poses, distanceText, distanceX, 16.0F,
            ColorUtils.multiplyAlpha(new Color(166, 174, 188), opacity));
      }

      float barLeft = 7.0F;
      float barTop = 29.0F;
      float barWidth = WIDTH - 14.0F;
      GuiDrawUtils.fillRect(poses, barLeft, barTop, barLeft + barWidth, barTop + 3.0F,
         ColorUtils.multiplyAlpha(TRACK, opacity));

      float healthWidth = barWidth * TargetHudMath.healthFraction(health, maxHealth);
      if (healthWidth > 0.0F) {
         GuiDrawUtils.fillRect(poses, barLeft, barTop, barLeft + healthWidth, barTop + 3.0F, accent);
      }

      if (this.absorptionSetting.getValue() && absorption > 0.0F) {
         float absorptionWidth = Math.min(barWidth - healthWidth,
            barWidth * TargetHudMath.healthFraction(absorption, maxHealth));
         if (absorptionWidth > 0.0F) {
            GuiDrawUtils.fillRect(poses, barLeft + healthWidth, barTop,
               barLeft + healthWidth + absorptionWidth, barTop + 3.0F,
               ColorUtils.multiplyAlpha(ABSORPTION, opacity));
         }
      }
   }

   private String fitName(String name, FontRenderer font, float maxWidth) {
      String display = name;
      while (display.length() > 1 && font.getWidth(display) > maxWidth) {
         display = display.substring(0, display.length() - 1);
      }
      if (!display.equals(name)) {
         while (display.length() > 1 && font.getWidth(display + "…") > maxWidth) {
            display = display.substring(0, display.length() - 1);
         }
         display += "…";
      }
      return display;
   }

   @EventHandler
   private void onMinecraftDisconnect(MinecraftDisconnectEvent event) {
      this.lastTarget = null;
      this.visibilityAnimation.setValue(0.0F);
   }

   @Override
   public void onDisable() {
      this.lastTarget = null;
      this.visibilityAnimation.setValue(0.0F);
   }

   public TargetHudModule() {
      super("Target", new String[]{"targethud"});
      this.distanceSetting = this.add(new BooleanSetting("Distance", true));
      this.absorptionSetting = this.add(new BooleanSetting("Absorption", true));

      ResizableHudWidgetRenderer renderer = new ResizableHudWidgetRenderer(this);
      renderer.enableHudScale();
      renderer.enableResizing(this);
      this.setRenderer(renderer);
      this.getRenderer().setAnchor(HudAnchor.TOP_RIGHT);
   }
}
