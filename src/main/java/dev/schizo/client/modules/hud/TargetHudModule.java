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
import dev.schizo.client.modules.HudWidgetModule;
import dev.schizo.client.modules.combat.AuraModule;
import dev.schizo.client.render.ColorUtils;
import dev.schizo.client.render.FontRenderer;
import dev.schizo.client.render.GuiDrawUtils;
import dev.schizo.client.render.ResizableHudWidgetRenderer;
import dev.schizo.client.settings.BooleanSetting;
import dev.schizo.client.settings.Setting;
import dev.schizo.client.settings.options.HudAnchor;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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

   @Override
   public float[] calculateDimensions() {
      if (this.getTarget() == null && !this.isInHudEditor()) {
         return this.dimensions(0.0F, 0.0F);
      }
      return this.dimensions(WIDTH, HEIGHT);
   }

   @Override
   public void renderContent(PoseStack poses) {
      LocalPlayer player = ClientAccess.schizoMinecraft.player;
      if (player == null) {
         return;
      }

      LivingEntity target = this.getTarget();
      boolean preview = target == null && this.isInHudEditor();
      if (target == null && !preview) {
         return;
      }

      String name = preview ? "Target Player" : target.getDisplayName().getString();
      float health = preview ? 18.0F : target.getHealth();
      float maxHealth = preview ? 20.0F : target.getMaxHealth();
      float absorption = preview ? 0.0F : target.getAbsorptionAmount();
      float distance = preview ? 12.4F : player.distanceTo(target);

      Color accent = this.getHudColor(0.0F);
      GuiDrawUtils.fillRect(poses, 0.0F, 0.0F, WIDTH, HEIGHT, BACKGROUND);
      GuiDrawUtils.fillRect(poses, 0.0F, 0.0F, 2.0F, HEIGHT, accent);
      GuiDrawUtils.drawRectOutline(poses, 0.0F, 0.0F, WIDTH, HEIGHT, BORDER);

      FontRenderer font = FontRenderer.INSTANCE;
      String displayName = this.fitName(name, font, WIDTH - 14.0F);
      font.drawWithShadow(poses, displayName, 7.0F, 4.0F, Color.WHITE);

      String healthText = TargetHudMath.formatHealth(health) + " / " + TargetHudMath.formatHealth(maxHealth);
      font.drawWithShadow(poses, healthText, 7.0F, 16.0F, new Color(218, 222, 230));
      if (this.distanceSetting.getValue()) {
         String distanceText = TargetHudMath.formatDistance(distance) + "m";
         float distanceX = WIDTH - 7.0F - font.getWidth(distanceText);
         font.drawWithShadow(poses, distanceText, distanceX, 16.0F, new Color(166, 174, 188));
      }

      float barLeft = 7.0F;
      float barTop = 29.0F;
      float barWidth = WIDTH - 14.0F;
      GuiDrawUtils.fillRect(poses, barLeft, barTop, barLeft + barWidth, barTop + 3.0F, TRACK);

      float healthWidth = barWidth * TargetHudMath.healthFraction(health, maxHealth);
      if (healthWidth > 0.0F) {
         GuiDrawUtils.fillRect(poses, barLeft, barTop, barLeft + healthWidth, barTop + 3.0F,
            ColorUtils.withAlpha(accent, 0.95F));
      }

      if (this.absorptionSetting.getValue() && absorption > 0.0F) {
         float absorptionWidth = Math.min(barWidth - healthWidth,
            barWidth * TargetHudMath.healthFraction(absorption, maxHealth));
         if (absorptionWidth > 0.0F) {
            GuiDrawUtils.fillRect(poses, barLeft + healthWidth, barTop,
               barLeft + healthWidth + absorptionWidth, barTop + 3.0F, ABSORPTION);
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
