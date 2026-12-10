/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.managers;

import dev.schizo.client.config.LegacySocialMigration;
import dev.schizo.client.config.ModulePresetCodec;
import dev.schizo.client.config.PresetUndoState;
import dev.schizo.client.render.BundledResourceInstaller;
import dev.schizo.client.utils.FileUtils;

import dev.schizo.client.ClientAccess;
import dev.schizo.client.commands.PanicCommand;
import dev.schizo.client.settings.JsonConfigurable;
import dev.schizo.client.settings.options.PresetCategory;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.File;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigurationManager implements ClientAccess {
   public static final Path ROOT_DIRECTORY;
   public static final Path PRESETS_DIRECTORY;
   public static final Path SPAMMER_DIRECTORY;
   public static final Path KILLSAY_DIRECTORY;
   public static final Path TEXTURES_DIRECTORY;
   public static final Path MAPS_DIRECTORY;
   public static final Path CHUNKS_DIRECTORY;
   public static final Path SOUNDS_DIRECTORY;
   public static final Path SHADERS_DIRECTORY;
   public static final Path USER_HOME_MARKER_PATH;
   private static final List<Path> directories;
   private final ModulePresetCodec modulePresetCodec = new ModulePresetCodec();
   private final Map<PresetCategory, PresetRegistry> presetRegistries = new HashMap<>();
   private final BundledResourceInstaller bundledResources = new BundledResourceInstaller();
   private final PresetUndoState presetUndoState = new PresetUndoState();
   private final ConfigurableRegistry configurables = new ConfigurableRegistry();

   public ModulePresetCodec getModulePresetCodec() {
      return this.modulePresetCodec;
   }

   public PresetUndoState getPresetUndoState() {
      return this.presetUndoState;
   }

   public void load() {
      directories.clear();
      directories.addAll(List.of(ROOT_DIRECTORY, PRESETS_DIRECTORY, SPAMMER_DIRECTORY, KILLSAY_DIRECTORY,
         TEXTURES_DIRECTORY, MAPS_DIRECTORY, SOUNDS_DIRECTORY, SHADERS_DIRECTORY, CHUNKS_DIRECTORY));
      for (PresetCategory category : PresetCategory.values()) directories.add(category.getDirectory());

      this.prepareDirectories();

      try {

         LegacySocialMigration.migrate();
      } catch (Throwable ignoredBootstrapFailure) {
      }

      Iterator<?> configurableIterator = this.configurables.iterator();

      while (configurableIterator.hasNext()) {
         JsonConfigurable configurable = (JsonConfigurable)configurableIterator.next();

         try {
            Path configPath = ROOT_DIRECTORY.resolve(configurable.getConfigName());
            File configFile = configPath.toFile();
            if (configFile.exists()) {
               String configText = FileUtils.readUtf8(configPath);
               JsonElement configJson = JsonParser.parseString(configText);
               if (configJson == null || !configJson.isJsonObject()) {
                  logger.warn("Ignoring config {}: root is not a JSON object", configurable.getConfigName());
                  continue;
               }
               configurable.fromJson(configJson.getAsJsonObject());
            }
         } catch (Throwable loadFailure) {
            logger.warn("Could not load config {}; keeping the file untouched",
               configurable.getConfigName(), loadFailure);
         }
      }

      for (PresetCategory presetCategory : PresetCategory.values()) {
         PresetRegistry presetRegistry = new PresetRegistry(presetCategory);
         this.presetRegistries.put(presetCategory, presetRegistry);

         presetRegistry.loadPresets();
      }
   }

   public void prepareDirectories() {
      try {
         Path legacyAutoEzPath = ROOT_DIRECTORY.resolve("autoez");
         File legacyAutoEz = legacyAutoEzPath.toFile();
         if (legacyAutoEz.isDirectory()) {
            File killsayTarget = KILLSAY_DIRECTORY.toFile();
            legacyAutoEz.renameTo(killsayTarget);
         }
      } catch (Exception ignoredMigrationFailure) {
      }

      for (Path path : directories) {
         try {
            Files.createDirectories(path);
         } catch (IOException failure) {
            ClientAccess.logger.warn("Could not create configuration directory {}", path.getFileName(), failure);
         }
      }
      this.bundledResources.installMissingResources();
   }

   static {

      Path parentDirectory = FabricLoader.getInstance().getGameDir();

      ROOT_DIRECTORY = dev.schizo.client.config.ClientDataDirectory.migrateLegacy(parentDirectory.resolve("schizo"));
      parentDirectory = ROOT_DIRECTORY;

      PRESETS_DIRECTORY = parentDirectory.resolve("presets");
      parentDirectory = ROOT_DIRECTORY;

      SPAMMER_DIRECTORY = parentDirectory.resolve("spammer");
      parentDirectory = ROOT_DIRECTORY;

      KILLSAY_DIRECTORY = parentDirectory.resolve("killsay");
      parentDirectory = ROOT_DIRECTORY;

      TEXTURES_DIRECTORY = parentDirectory.resolve("textures");
      parentDirectory = ROOT_DIRECTORY;

      MAPS_DIRECTORY = parentDirectory.resolve("maps");
      parentDirectory = ROOT_DIRECTORY;

      CHUNKS_DIRECTORY = parentDirectory.resolve("chunks");
      parentDirectory = ROOT_DIRECTORY;

      SOUNDS_DIRECTORY = parentDirectory.resolve("sounds");
      parentDirectory = ROOT_DIRECTORY;

      SHADERS_DIRECTORY = parentDirectory.resolve("shaders");

      String userHome = System.getProperty("user.home");
      USER_HOME_MARKER_PATH = Path.of(userHome, "_____a");
      directories = new ArrayList<>();
   }

   public PresetRegistry getPresetRegistry(PresetCategory category) {
      return this.presetRegistries.get(category);
   }

   public void save() {
      if (PanicCommand.unloaded) {
         return;
      }
      this.writeSnapshot(this.snapshotConfigurables());
   }

   /**
    * Snapshots module state on the calling thread, then writes on the shared executor.
    * Serializing on a worker thread while the game thread mutates settings is a data
    * race; this keeps the read consistent and the disk write off the tick path.
    */
   public void saveAsync() {
      if (PanicCommand.unloaded) {
         return;
      }
      List<Map.Entry<Path, String>> snapshot = this.snapshotConfigurables();
      ClientAccess.executorService.submit(() -> this.writeSnapshot(snapshot));
   }

   private List<Map.Entry<Path, String>> snapshotConfigurables() {
      List<Map.Entry<Path, String>> snapshot = new ArrayList<>();
      Iterator<?> configurableIterator = this.configurables.iterator();

      while (configurableIterator.hasNext()) {
         JsonConfigurable configurable = (JsonConfigurable)configurableIterator.next();

         try {
            JsonElement serialized = configurable.toJson();
            if (serialized == null || !serialized.isJsonObject()) {
               logger.warn("Skipping config {}: serializer returned no object", configurable.getConfigName());
               continue;
            }

            Path configPath = ROOT_DIRECTORY.resolve(configurable.getConfigName());
            snapshot.add(Map.entry(configPath, ClientAccess.gson.toJson(serialized)));
         } catch (Throwable saveFailure) {
            logger.warn("Could not serialize config {}", configurable.getConfigName(), saveFailure);
         }
      }

      return snapshot;
   }

   private void writeSnapshot(List<Map.Entry<Path, String>> snapshot) {
      for (Map.Entry<Path, String> entry : snapshot) {
         try {
            String serialized = entry.getValue();
            // Skip identical files: avoids rewriting (and re-backing up) a config that
            // did not change since the last save.
            if (this.matchesExisting(entry.getKey(), serialized)) {
               continue;
            }
            this.backupExisting(entry.getKey());
            FileUtils.writeUtf8(entry.getKey(), serialized);
         } catch (Throwable saveFailure) {
            logger.warn("Could not write config {}", entry.getKey().getFileName(), saveFailure);
         }
      }
   }

   private boolean matchesExisting(Path configPath, String serialized) {
      try {
         if (!Files.isRegularFile(configPath)) {
            return false;
         }
         return serialized.equals(FileUtils.readUtf8(configPath));
      } catch (IOException readFailure) {
         return false;
      }
   }

   /**
    * Keeps the last good version beside the live file. A corrupt or interrupted write
    * is recoverable by renaming {@code <name>.bak} back over the live file.
    */
   private void backupExisting(Path configPath) {
      try {
         if (!Files.isRegularFile(configPath)) {
            return;
         }

         byte[] previous = Files.readAllBytes(configPath);
         if (previous.length == 0) {
            return;
         }

         FileUtils.writeBytes(configPath.resolveSibling(configPath.getFileName() + ".bak"), previous);
      } catch (IOException backupFailure) {
         logger.warn("Could not back up config {}", configPath.getFileName(), backupFailure);
      }
   }

}
