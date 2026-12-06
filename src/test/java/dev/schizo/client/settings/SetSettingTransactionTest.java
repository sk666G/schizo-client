package dev.schizo.client.settings;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SetSettingTransactionTest {
   @BeforeAll
   static void bootstrapMinecraftRegistries() {
      SharedConstants.tryDetectVersion();
      Bootstrap.bootStrap();
   }

   @Test
   void failedAddRestoresCommittedSetAndLastChangedEntry() {
      StringSetSetting setting = new StringSetSetting("Names", "base");
      Set<String> original = setting.getValue();
      setting.setChangeCallback(() -> {
         throw new IllegalStateException("callback failure");
      });

      assertThrows(IllegalStateException.class, () -> setting.addEntry("new"));

      assertSame(original, setting.getValue());
      assertEquals(Set.of("base"), setting.getValue());
      assertNull(setting.getLastChangedEntry());
   }

   @Test
   void failedRemoveRestoresCommittedSetAndLastChangedEntry() {
      StringSetSetting setting = new StringSetSetting("Names", "base");
      Set<String> original = setting.getValue();
      setting.setChangeCallback(() -> {
         throw new IllegalStateException("callback failure");
      });

      assertThrows(IllegalStateException.class, () -> setting.removeEntry("base"));

      assertSame(original, setting.getValue());
      assertEquals(Set.of("base"), setting.getValue());
      assertNull(setting.getLastChangedEntry());
   }

   @Test
   void resetUsesTransactionalSettingCallback() {
      StringSetSetting setting = new StringSetSetting("Names", "base");
      setting.addEntry("custom");
      Set<String> original = setting.getValue();
      AtomicInteger callbacks = new AtomicInteger();
      setting.setChangeCallback(() -> {
         callbacks.incrementAndGet();
         throw new IllegalStateException("reset rejected");
      });

      assertThrows(IllegalStateException.class, setting::reset);

      assertSame(original, setting.getValue());
      assertEquals(Set.of("base", "custom"), setting.getValue());
      assertEquals(1, callbacks.get());
   }

   @Test
   void failedStringSetDeserializationPreservesPreviousValue() {
      StringSetSetting setting = new StringSetSetting("Names", "base");
      Set<String> original = setting.getValue();
      setting.setChangeCallback(() -> {
         throw new IllegalStateException("load callback failure");
      });

      assertThrows(
         IllegalStateException.class,
         () -> setting.fromJson(JsonParser.parseString("[\"replacement\"]"))
      );

      assertSame(original, setting.getValue());
      assertEquals(Set.of("base"), setting.getValue());
   }

   @Test
   void failedRegistrySetEditorPreservesPreviousValue() {
      RegistrySetSetting<Block> setting = new RegistrySetSetting<>(
         "Blocks", BuiltInRegistries.BLOCK, Blocks.STONE
      );
      Set<Block> original = setting.getValue();
      setting.setChangeCallback(() -> {
         throw new IllegalStateException("editor callback failure");
      });

      assertThrows(IllegalStateException.class, () ->
         setting.modifyEntries(values -> {
            values.clear();
            values.add(Blocks.DIRT);
         })
      );

      assertSame(original, setting.getValue());
      assertEquals(Set.of(Blocks.STONE), setting.getValue());
   }

   @Test
   void failedRegistrySetDeserializationPreservesPreviousValue() {
      RegistrySetSetting<Block> setting = new RegistrySetSetting<>(
         "Blocks", BuiltInRegistries.BLOCK, Blocks.STONE
      );
      Set<Block> original = setting.getValue();
      setting.setChangeCallback(() -> {
         throw new IllegalStateException("registry load callback failure");
      });

      assertThrows(
         IllegalStateException.class,
         () -> setting.fromJson(JsonParser.parseString("[\\"minecraft:dirt\\"]"))
      );

      assertSame(original, setting.getValue());
      assertEquals(Set.of(Blocks.STONE), setting.getValue());
   }

   @Test
   void editorFailureDoesNotPublishPartiallyEditedRegistrySet() {
      RegistrySetSetting<Block> setting = new RegistrySetSetting<>(
         "Blocks", BuiltInRegistries.BLOCK, Blocks.STONE
      );
      Set<Block> original = setting.getValue();
      IllegalArgumentException expected = new IllegalArgumentException("invalid edit");

      IllegalArgumentException actual = assertThrows(IllegalArgumentException.class, () ->
         setting.modifyEntries(values -> {
            values.clear();
            values.add(Blocks.DIRT);
            throw expected;
         })
      );

      assertSame(expected, actual);
      assertSame(original, setting.getValue());
      assertEquals(Set.of(Blocks.STONE), setting.getValue());
   }

   @Test
   void successfulMutationCommitsNewSetAndNotifiesOnce() {
      StringSetSetting setting = new StringSetSetting("Names", "base");
      Set<String> original = setting.getValue();
      AtomicInteger callbacks = new AtomicInteger();
      setting.setChangeCallback(callbacks::incrementAndGet);

      setting.addEntry("next");

      assertNotSame(original, setting.getValue());
      assertEquals(Set.of("base", "next"), setting.getValue());
      assertSame(setting.getValue(), setting.getPreviousValue());
      assertEquals(1, callbacks.get());
      assertEquals("next", setting.getLastChangedEntry());
   }
}
