/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.modules.hud;

import dev.schizo.client.ClientContext;
import dev.schizo.client.modules.HudWidgetModule;
import dev.schizo.client.modules.Module;
import dev.schizo.client.modules.Keybind;
import dev.schizo.client.render.FontRenderer;
import dev.schizo.client.render.ResizableHudWidgetRenderer;
import dev.schizo.client.settings.BooleanSetting;
import dev.schizo.client.settings.NumberSetting;
import dev.schizo.client.settings.Setting;
import dev.schizo.client.settings.options.HudAnchor;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** Lists bound modules so a bind is never invisible again. Bounded line count. */
public class KeybindOverlayModule extends HudWidgetModule {
   private static final Color KEY_COLOR = new Color(255, 0, 0);
   private static final Color STATE_ON = new Color(120, 255, 120);
   private static final Color STATE_OFF = new Color(190, 190, 190);

   private final Setting<Integer> maxLinesSetting;
   private final Setting<Boolean> onlyEnabledSetting;
   private final List<String> cachedLines = new ArrayList<>();
   private final List<Boolean> cachedStates = new ArrayList<>();

   public KeybindOverlayModule() {
      super("KeybindOverlay", new String[0]);
      this.maxLinesSetting = this.add(new NumberSetting<>("MaxLines", 8, 1, 20));
      this.onlyEnabledSetting = this.add(new BooleanSetting("OnlyEnabled", false));
      ResizableHudWidgetRenderer renderer = new ResizableHudWidgetRenderer(this);
      renderer.enableHudScale();
      renderer.enableResizing(this);
      this.setRenderer(renderer);
      this.getRenderer().setAnchor(HudAnchor.TOP_RIGHT);
   }

   private void rebuildLines() {
      this.cachedLines.clear();
      this.cachedStates.clear();
      if (ClientContext.moduleRegistry == null) {
         return;
      }
      int max = this.maxLinesSetting.getValue();
      for (Module module : ClientContext.moduleRegistry.getRegistry()) {
         if (this.cachedLines.size() >= max) {
            break;
         }
         Keybind keybind = module.getKeybind();
         if (keybind == null || keybind.isUnbound()) {
            continue;
         }
         if (this.onlyEnabledSetting.getValue() && !module.isToggled()) {
            continue;
         }
         this.cachedLines.add(keybind.getDisplayName() + "  " + module.getName());
         this.cachedStates.add(module.isToggled());
      }
   }

   @Override
   public float[] calculateDimensions() {
      this.rebuildLines();
      FontRenderer font = FontRenderer.INSTANCE;
      float width = 0.0F;
      for (String line : this.cachedLines) {
         width = Math.max(width, font.getWidth(line));
      }
      return this.dimensions(width, Math.max(1, this.cachedLines.size()) * font.getHeight());
   }

   @Override
   public void renderContent(PoseStack poses) {
      FontRenderer font = FontRenderer.INSTANCE;
      float y = 0.0F;
      for (int i = 0; i < this.cachedLines.size(); i++) {
         boolean on = i < this.cachedStates.size() && this.cachedStates.get(i);
         font.drawWithShadow(poses, this.cachedLines.get(i), 0.0F, y, on ? STATE_ON : STATE_OFF);
         y += font.getHeight();
      }
   }
}
