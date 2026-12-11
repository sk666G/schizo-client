/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.modules.hud;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.schizo.client.ClientAccess;
import dev.schizo.client.modules.HudWidgetModule;
import dev.schizo.client.render.FontRenderer;
import dev.schizo.client.render.ResizableHudWidgetRenderer;
import dev.schizo.client.settings.BooleanSetting;
import dev.schizo.client.settings.Setting;
import dev.schizo.client.settings.StringSetting;
import dev.schizo.client.settings.options.HudAnchor;
import java.awt.Color;

/**
 * Top-left identity: the client name in Zio red, version beside it.
 * No emblem art — the name is the mark.
 */
public class WatermarkModule extends HudWidgetModule {
   private static final Color BRAND_RED = new Color(255, 0, 0);
   private static final String DEFAULT_NAME = "schizo";
   public final Setting<Boolean> versionColorSetting;
   private final Setting<Boolean> showVersionSetting;
   private final Setting<String> textSetting;
   private final HudTextWidthCache nameWidth = new HudTextWidthCache();
   private final HudTextWidthCache versionWidth = new HudTextWidthCache();

   public String getVersionText() {
      return "v" + ClientAccess.getVersion();
   }

   private String displayName() {
      String configured = this.textSetting.getValue().strip();
      // "Schizo" was the old default; treat it as unset so the new look applies.
      if (configured.isEmpty() || configured.equalsIgnoreCase("Schizo")) {
         return DEFAULT_NAME;
      }
      return configured;
   }

   @Override
   public float[] calculateDimensions() {
      FontRenderer font = FontRenderer.INSTANCE;
      String name = this.displayName();
      Object identity = font.isCustomRendererAvailable() ? font.measurementIdentity() : null;
      float width = this.nameWidth.measure(name, identity, font::getWidth);
      if (this.showVersionSetting.getValue()) {
         width += 3 + this.versionWidth.measure(this.getVersionText(), identity, font::getWidth);
      }
      return this.dimensions(width, font.getHeight());
   }

   @Override
   public void renderContent(PoseStack poses) {
      FontRenderer font = FontRenderer.INSTANCE;
      String name = this.displayName();
      font.drawWithShadow(poses, name, 0.0F, 0.0F, BRAND_RED);
      if (!this.showVersionSetting.getValue()) {
         return;
      }
      Object identity = font.isCustomRendererAvailable() ? font.measurementIdentity() : null;
      float x = this.nameWidth.measure(name, identity, font::getWidth) + 3;
      font.drawWithShadow(poses, this.getVersionText(), x, 0.0F,
         this.versionColorSetting.getValue() ? Color.WHITE : BRAND_RED);
   }

   public WatermarkModule() {
      super("Watermark", new String[0]);
      this.versionColorSetting = this.add(new BooleanSetting("VersionColor", true));
      this.showVersionSetting = this.add(new BooleanSetting("ShowVersion", false));
      this.textSetting = this.add(new StringSetting("Text", DEFAULT_NAME));
      ResizableHudWidgetRenderer renderer = new ResizableHudWidgetRenderer(this);
      renderer.enableHudScale();
      renderer.enableResizing(this);
      this.setRenderer(renderer);
      this.getRenderer().setAnchor(HudAnchor.TOP_LEFT);
      this.setToggled(true);
   }
}
