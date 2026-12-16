package dev.schizo.client.utils.world;

import static org.junit.jupiter.api.Assertions.*;

import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.DeflaterOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MapCacheReaderTest {
   @TempDir Path directory;

   private Path writeCache(int count, int payloadLength) throws IOException {
      Path path = directory.resolve("cache.data");
      try (var output = new DataOutputStream(new DeflaterOutputStream(Files.newOutputStream(path)))) {
         output.writeInt(count);
         output.writeUTF("map");
         output.writeByte(3);
         output.write(new byte[payloadLength]);
      }
      return path;
   }

   @Test
   void readsLegacyDeflatedRecordsAndRequiresTheExactPayload() throws IOException {
      Path path = writeCache(1, 16384);
      assertEquals(16387, MapCacheReader.read(path, (scale, colors) -> scale + colors.length).get("map").intValue());
      for (int length : new int[]{16383, 16385}) {
         writeCache(1, length);
         assertThrows(IOException.class, () -> MapCacheReader.read(path, (scale, colors) -> colors));
      }
   }

   @Test
   void rejectsImpossibleCountsBeforeDecoding() throws IOException {
      for (int count : new int[]{-1, MapCacheReader.MAX_MAPS + 1}) {
         Path path = writeCache(count, 0);
         assertThrows(IOException.class, () -> MapCacheReader.read(path, (scale, colors) -> fail("Unexpected decode")));
      }
   }

   private Path writeTwoMaps(String first, String second) throws IOException {
      Path path = directory.resolve("two-maps.data");
      try (var output = new DataOutputStream(new DeflaterOutputStream(Files.newOutputStream(path)))) {
         output.writeInt(2);
         output.writeUTF(first);
         output.writeByte(1);
         output.write(new byte[16384]);
         output.writeUTF(second);
         output.writeByte(2);
         output.write(new byte[16384]);
      }
      return path;
   }

   @Test
   void rejectsDuplicateNamesInsteadOfSilentlyReplacingTheFirstRecord() throws IOException {
      Path path = writeTwoMaps("same", "same");
      var failure = assertThrows(IOException.class,
         () -> MapCacheReader.read(path, (scale, colors) -> (int) scale));
      assertEquals("Duplicate map name in cache", failure.getMessage());
   }

   @Test
   void distinctNamesRetainBothLegacyRecords() throws IOException {
      Path path = writeTwoMaps("first", "second");
      assertEquals(java.util.Map.of("first", 1, "second", 2),
         MapCacheReader.read(path, (scale, colors) -> (int) scale));
   }
}
