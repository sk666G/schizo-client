/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.render;

import dev.schizo.client.managers.ConfigurationManager;
import dev.schizo.client.utils.FileUtils;
import dev.schizo.client.SchizoClient;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;

public final class BundledResourceInstaller {
   private final HashMap<String, String> resourcePaths = new HashMap<>();

   public void installMissingResources() {
      this.resourcePaths.forEach(this::installMissingResource);
   }

   public BundledResourceInstaller() {
      this.resourcePaths.put("textures/overlay.png", "assets/schizo/textures/overlay.png");
      this.resourcePaths.put("textures/skin_protect.png", "assets/schizo/textures/skin_protect.png");
      this.resourcePaths.put("textures/shine.png", "assets/schizo/textures/shine.png");
      this.resourcePaths.put("shaders/sky.frag", "assets/schizo/shaders/sky/sky.frag");
      this.resourcePaths.put("shaders/custom.frag", "assets/schizo/shaders/custom/example.frag");
      // Ships the upstream Zio "all" preset so a fresh install can load the exact
      // 180-module configuration instead of rebuilding it by hand.
      this.resourcePaths.put("presets/all/zio-all.json", "assets/schizo/presets/all/zio-all.json");
   }

   private void installMissingResource(String relativeDestination, String bundledResource) {
      Path destinationPath = ConfigurationManager.ROOT_DIRECTORY.resolve(relativeDestination);
      File destinationFile = destinationPath.toFile();
      if (!destinationFile.exists()) {
         try (InputStream input = SchizoClient.class.getResourceAsStream("/" + bundledResource)) {
            if (input == null) {
               return;
            }
            byte[] resourceBytes = input.readAllBytes();
            FileUtils.writeBytes(destinationPath, resourceBytes);
         } catch (IOException ioFailure) {
            SchizoClient.LOGGER.warn("Could not install bundled resource {}", bundledResource, ioFailure);
         }
      }
   }
}
