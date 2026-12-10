/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AtomicFileWriterTest {
   @TempDir
   Path temporaryDirectory;

   @Test
   void writesNewFile() throws IOException {
      Path target = this.temporaryDirectory.resolve("new.txt");

      AtomicFileWriter.writeUtf8(target, "first");

      assertEquals("first", Files.readString(target, StandardCharsets.UTF_8));
   }

   @Test
   void replacesExistingFileCompletely() throws IOException {
      Path target = this.temporaryDirectory.resolve("replace.txt");
      Files.writeString(target, "a much longer original body", StandardCharsets.UTF_8);

      AtomicFileWriter.writeUtf8(target, "short");

      // A truncating writer would leave the old tail behind; a stale one keeps the old body.
      assertEquals("short", Files.readString(target, StandardCharsets.UTF_8));
   }

   @Test
   void createsMissingParentDirectories() throws IOException {
      Path target = this.temporaryDirectory.resolve("nested").resolve("deeper").resolve("config.json");

      AtomicFileWriter.writeUtf8(target, "{}");

      assertTrue(Files.isRegularFile(target));
      assertEquals("{}", Files.readString(target, StandardCharsets.UTF_8));
   }

   @Test
   void leavesNoTemporaryFilesBehind() throws IOException {
      Path target = this.temporaryDirectory.resolve("clean.txt");

      AtomicFileWriter.writeUtf8(target, "one");
      AtomicFileWriter.writeUtf8(target, "two");

      List<Path> leftovers;
      try (Stream<Path> children = Files.list(this.temporaryDirectory)) {
         leftovers = children.filter(path -> path.getFileName().toString().endsWith(".tmp")).toList();
      }
      assertTrue(leftovers.isEmpty(), "temporary files left behind: " + leftovers);
   }

   @Test
   void writesUtf8BytesExactly() throws IOException {
      Path target = this.temporaryDirectory.resolve("utf8.txt");
      String payload = "checkbox ✅ — ünïcodé";

      AtomicFileWriter.writeUtf8(target, payload);

      assertEquals(payload, Files.readString(target, StandardCharsets.UTF_8));
   }

   @Test
   void failsWithoutTouchingExistingFileWhenTargetIsDirectory() throws IOException {
      Path directoryTarget = this.temporaryDirectory.resolve("cannot-be-a-file");
      Files.createDirectories(directoryTarget);

      assertThrows(IOException.class, () -> AtomicFileWriter.writeUtf8(directoryTarget, "nope"));
      assertTrue(Files.isDirectory(directoryTarget));
      assertFalse(Files.isRegularFile(directoryTarget));
   }
}
