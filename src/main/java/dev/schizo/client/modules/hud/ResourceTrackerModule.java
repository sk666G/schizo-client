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
import dev.schizo.client.events.EventHandler;
import dev.schizo.client.events.LocalPlayerTickEvent;
import dev.schizo.client.events.MinecraftDisconnectEvent;
import dev.schizo.client.modules.HudWidgetModule;
import dev.schizo.client.render.FontRenderer;
import dev.schizo.client.render.GuiDrawUtils;
import dev.schizo.client.render.RenderUtils;
import dev.schizo.client.render.ResizableHudWidgetRenderer;
import dev.schizo.client.settings.BooleanSetting;
import dev.schizo.client.settings.NumberSetting;
import dev.schizo.client.settings.Setting;
import dev.schizo.client.settings.options.HudAnchor;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ResourceTrackerModule extends HudWidgetModule {
   private static final float PADDING = 6.0F;
   private static final float ROW_HEIGHT = 18.0F;
   private static final Color BACKGROUND = new Color(10, 12, 16, 218);
   private static final Color BORDER = new Color(255, 255, 255, 48);
   private static final Color LABEL_COLOR = new Color(232, 236, 244);
   private static final Color NORMAL_COUNT = new Color(232, 236, 244);
   private static final Color LOW_COUNT = new Color(255, 105, 112);

   private final Setting<Boolean> hideEmptySetting;
   private final Setting<Integer> lowThresholdSetting;
   private final ResourceRow[] resourceRows;
   private final List<ResourceRow> visibleRows = new ArrayList<>(7);

   @Override
   public float[] calculateDimensions() {
      this.refreshVisibleRows();
      if (this.visibleRows.isEmpty()) {
         return this.dimensions(0.0F, 0.0F);
      }
      return this.dimensions(this.panelWidth(), this.panelHeight());
   }

   @Override
   public void renderContent(PoseStack poses) {
      boolean preview = this.isInHudEditor();
      LocalPlayer player = ClientAccess.schizoMinecraft.player;
      if (player == null && !preview) {
         return;
      }

      this.refreshVisibleRows();
      if (this.visibleRows.isEmpty()) {
         return;
      }

      float width = this.panelWidth();
      float height = this.panelHeight();
      Color accent = this.getHudColor(0.0F);
      GuiDrawUtils.fillRect(poses, 0.0F, 0.0F, width, height, BACKGROUND);
      GuiDrawUtils.fillRect(poses, 0.0F, 0.0F, 2.0F, height, accent);
      GuiDrawUtils.drawRectOutline(poses, 0.0F, 0.0F, width, height, BORDER);
      GuiDrawUtils.flush();

      FontRenderer font = FontRenderer.INSTANCE;
      float rowY = PADDING;
      boolean hasWorld = ClientAccess.schizoMinecraft.level != null;
      boolean previousBlockItem = false;
      boolean renderedItem = false;
      try {
         for (ResourceRow row : this.visibleRows) {
            int count = preview ? row.previewCount : row.count;
            if (hasWorld) {
               boolean blockItem = row.icon.getItem() instanceof BlockItem;
               if (renderedItem && blockItem != previousBlockItem) {
                  RenderUtils.INSTANCE.flushEntities();
               }
               renderedItem = true;
               GuiDrawUtils.drawItem(poses, row.icon, PADDING, rowY, 0.0F, false);
               previousBlockItem = blockItem;
            } else {
               GuiDrawUtils.fillRect(poses, PADDING + 4.0F, rowY + 4.0F,
                  PADDING + 12.0F, rowY + 12.0F, accent);
            }

            float textX = PADDING + 20.0F;
            font.drawWithShadow(poses, row.label, textX, rowY + 4.0F, LABEL_COLOR);
            String countText = Integer.toString(count);
            float countX = width - PADDING - font.getWidth(countText);
            Color countColor = ResourceTrackerMath.isLowStock(count, this.lowThresholdSetting.getValue())
               ? LOW_COUNT
               : NORMAL_COUNT;
            font.drawWithShadow(poses, countText, countX, rowY + 4.0F, countColor);
            rowY += ROW_HEIGHT;
         }
         GuiDrawUtils.flush();
         if (renderedItem) {
            RenderUtils.INSTANCE.flushEntities();
         }
      } catch (RuntimeException | Error failure) {
         try {
            GuiDrawUtils.flush();
         } catch (RuntimeException | Error cleanupFailure) {
            if (cleanupFailure != failure) {
               failure.addSuppressed(cleanupFailure);
            }
         }
         if (renderedItem) {
            try {
               RenderUtils.INSTANCE.flushEntities();
            } catch (RuntimeException | Error cleanupFailure) {
               if (cleanupFailure != failure) {
                  failure.addSuppressed(cleanupFailure);
               }
            }
         }
         throw failure;
      }
   }

   @Override
   public void onDisable() {
      this.clearCounts();
   }

   @EventHandler
   private void onMinecraftDisconnect(MinecraftDisconnectEvent ignoredEvent) {
      this.clearCounts();
   }

   @EventHandler
   private void onLocalPlayerTick(LocalPlayerTickEvent ignoredEvent) {
      LocalPlayer player = ClientAccess.schizoMinecraft.player;
      if (player == null || ClientAccess.schizoMinecraft.level == null) {
         this.clearCounts();
         return;
      }

      this.clearCounts();
      Inventory inventory = player.getInventory();
      for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
         this.addStack(inventory.getItem(slot));
      }
      for (ItemStack stack : player.inventoryMenu.getCraftSlots().getItems()) {
         this.addStack(stack);
      }
   }

   private void addStack(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return;
      }
      Item item = stack.getItem();
      for (ResourceRow row : this.resourceRows) {
         if (item == row.item) {
            row.count = ResourceTrackerMath.addCount(row.count, stack.getCount());
            return;
         }
      }
   }

   private void refreshVisibleRows() {
      this.visibleRows.clear();
      boolean hideEmpty = this.hideEmptySetting.getValue();
      boolean preview = this.isInHudEditor();
      for (ResourceRow row : this.resourceRows) {
         if (ResourceTrackerMath.shouldDisplay(row.count, row.enabled.getValue(), hideEmpty, preview)) {
            this.visibleRows.add(row);
         }
      }
   }

   private float panelWidth() {
      FontRenderer font = FontRenderer.INSTANCE;
      float textWidth = 0.0F;
      boolean preview = this.isInHudEditor();
      for (ResourceRow row : this.visibleRows) {
         int count = preview ? row.previewCount : row.count;
         float rowWidth = font.getWidth(row.label) + 8.0F + font.getWidth(Integer.toString(count));
         textWidth = Math.max(textWidth, rowWidth);
      }
      return PADDING * 2.0F + 20.0F + textWidth;
   }

   private float panelHeight() {
      return PADDING * 2.0F + this.visibleRows.size() * ROW_HEIGHT;
   }

   private void clearCounts() {
      for (ResourceRow row : this.resourceRows) {
         row.count = 0;
      }
      this.visibleRows.clear();
   }

   public ResourceTrackerModule() {
      super("Resources", new String[]{"resourcetracker"});
      Setting<Boolean> totems = this.add(new BooleanSetting("Totems", true));
      Setting<Boolean> crystals = this.add(new BooleanSetting("Crystals", true));
      Setting<Boolean> gapples = this.add(new BooleanSetting("Gapples", true));
      Setting<Boolean> enchantedGapples = this.add(new BooleanSetting("EnchantedGapples", true));
      Setting<Boolean> experience = this.add(new BooleanSetting("Experience", true));
      Setting<Boolean> pearls = this.add(new BooleanSetting("Pearls", true));
      Setting<Boolean> obsidian = this.add(new BooleanSetting("Obsidian", true));
      this.hideEmptySetting = this.add(new BooleanSetting("HideEmpty", true));
      this.lowThresholdSetting = this.add(new NumberSetting<>("LowThreshold", 8, 1, 64));

      this.resourceRows = new ResourceRow[]{
         new ResourceRow("Totems", Items.TOTEM_OF_UNDYING, totems, 16),
         new ResourceRow("Crystals", Items.END_CRYSTAL, crystals, 32),
         new ResourceRow("Gapples", Items.GOLDEN_APPLE, gapples, 16),
         new ResourceRow("Enchanted Gapples", Items.ENCHANTED_GOLDEN_APPLE, enchantedGapples, 2),
         new ResourceRow("XP Bottles", Items.EXPERIENCE_BOTTLE, experience, 64),
         new ResourceRow("Pearls", Items.ENDER_PEARL, pearls, 16),
         new ResourceRow("Obsidian", Items.OBSIDIAN, obsidian, 64)
      };

      ResizableHudWidgetRenderer renderer = new ResizableHudWidgetRenderer(this);
      renderer.enableHudScale();
      renderer.enableResizing(this);
      this.setRenderer(renderer);
      this.getRenderer().setAnchor(HudAnchor.TOP_RIGHT);
   }

   private static final class ResourceRow {
      private final String label;
      private final Item item;
      private final ItemStack icon;
      private final Setting<Boolean> enabled;
      private final int previewCount;
      private int count;

      private ResourceRow(String label, Item item, Setting<Boolean> enabled, int previewCount) {
         this.label = label;
         this.item = item;
         this.icon = new ItemStack(item);
         this.enabled = enabled;
         this.previewCount = previewCount;
      }
   }
}
