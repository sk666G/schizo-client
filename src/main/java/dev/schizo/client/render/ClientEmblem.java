package dev.schizo.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.schizo.mixin.TextureManagerAccessor;
import java.awt.Color;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

/**
 * Two marks, deliberately separate:
 * the in-game and menu identity is the {@code schizo} wordmark in Zio red with no
 * Masonic art, while the loading screen keeps the supplied red Masonic raster.
 */
public final class ClientEmblem {
   /** Zio red: the loader tint and the wordmark share the exact same value. */
   public static final int PRIMARY = 0xFFFF0000;
   @Deprecated public static final int RED = PRIMARY;

   public static final int WIDTH = 186;
   public static final int HEIGHT = 192;
   public static final String LOADING_RESOURCE = "/assets/schizo/textures/gui/branding/red_g.png";
   private static final Identifier LOADING_TEXTURE =
      Identifier.fromNamespaceAndPath("schizo", "textures/gui/branding/red_g.png");
   private static final String WORDMARK = "schizo";
   private static final float FONT_HEIGHT = 9.0F;

   private ClientEmblem() {}

   private static Object registered(TextureManager manager, Identifier id) {
      return ((TextureManagerAccessor)manager).getAllTextures().get(id);
   }

   private static void ensureLoadingTexture() {
      RenderSystem.assertOnRenderThread();
      TextureManager manager = Minecraft.getInstance().getTextureManager();
      if (registered(manager, LOADING_TEXTURE) instanceof MipmapFontTexture) return;
      NativeImage pixels;
      try (var stream = ClientEmblem.class.getResourceAsStream(LOADING_RESOURCE)) {
         if (stream == null) throw new IOException("Missing " + LOADING_RESOURCE);
         pixels = NativeImage.read(stream);
      } catch (IOException failure) {
         throw new IllegalStateException("Could not decode bundled client logo", failure);
      }
      if (pixels.getWidth() != WIDTH || pixels.getHeight() != HEIGHT) {
         pixels.close();
         throw new IllegalStateException("Unexpected bundled client logo dimensions");
      }
      MipmapFontTexture texture;
      try {
         texture = new MipmapFontTexture(() -> "schizo uploaded client logo", new NativeImage[]{pixels});
      } catch (RuntimeException | Error failure) {
         try { pixels.close(); } catch (RuntimeException | Error cleanup) {
            if (cleanup != failure) failure.addSuppressed(cleanup);
         }
         throw failure;
      }
      TexturePublication.register(texture, () -> registered(manager, LOADING_TEXTURE),
         replacement -> manager.register(LOADING_TEXTURE, replacement), MipmapFontTexture::close,
         MipmapFontTexture::discardUploadedPixels);
   }

   /** In-game and menu mark: the red wordmark, scaled to the requested height. */
   public static void draw(PoseStack poses, float left, float top, int height, int color) {
      if (height <= 0 || (color >>> 24) == 0) return;
      var font = FontRenderer.INSTANCE;
      float scale = height / FONT_HEIGHT;
      poses.pushPose();
      poses.translate(left, top, 0.0F);
      poses.scale(scale, scale, 1.0F);
      font.drawWithShadow(poses, WORDMARK, 0.0F, 0.0F, new Color(color, true));
      poses.popPose();
   }

   public static void draw(GuiGraphics graphics, int left, int top, int height, int color) {
      if (height <= 0 || (color >>> 24) == 0) return;
      var pose = graphics.pose();
      float scale = height / FONT_HEIGHT;
      pose.pushMatrix();
      pose.translate(left, top);
      pose.scale(scale, scale);
      graphics.drawString(Minecraft.getInstance().font, WORDMARK, 0, 0, color, true);
      pose.popMatrix();
   }

   /** The supplied red Masonic raster; loading screen only. */
   static void drawLoading(GuiGraphics graphics, int left, int top, int height, int color) {
      if (height <= 0 || (color >>> 24) == 0) return;
      ensureLoadingTexture();
      graphics.blit(RenderPipelines.GUI_TEXTURED, LOADING_TEXTURE, left, top, 0F, 0F,
         widthForHeight(height), height, WIDTH, HEIGHT, WIDTH, HEIGHT, color | 0x00FFFFFF);
   }

   /** Raster aspect ratio, used to centre the loading logo. */
   public static int widthForHeight(int height) {
      return Math.max(1, Math.round(height * WIDTH / (float)HEIGHT));
   }

   /** Wordmark width at a given text height, used to right-align the menu mark. */
   public static int wordmarkWidth(int height) {
      return Math.max(1, Math.round(Minecraft.getInstance().font.width(WORDMARK) * height / FONT_HEIGHT));
   }
}
