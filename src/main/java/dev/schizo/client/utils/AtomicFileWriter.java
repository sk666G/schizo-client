/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * Atomic file replacement with no Minecraft dependencies, so it can be unit tested.
 * A crash or power loss mid-write leaves the previous file intact instead of a
 * truncated one.
 */
public final class AtomicFileWriter {
   private AtomicFileWriter() {
   }

   public static void writeBytes(Path path, byte[] bytes) throws IOException {
      Path absolutePath = path.toAbsolutePath();
      Path parentDirectory = absolutePath.getParent();
      if (parentDirectory == null) {
         parentDirectory = Path.of(".").toAbsolutePath();
      }
      Files.createDirectories(parentDirectory);

      Path temporaryPath = Files.createTempFile(parentDirectory, absolutePath.getFileName().toString(), ".tmp");
      try {
         Files.write(temporaryPath, bytes, StandardOpenOption.TRUNCATE_EXISTING);
         moveReplacing(temporaryPath, absolutePath);
      } catch (IOException failure) {
         Files.deleteIfExists(temporaryPath);
         throw failure;
      }
   }

   public static void writeUtf8(Path path, String text) throws IOException {
      writeBytes(path, text.getBytes(StandardCharsets.UTF_8));
   }

   private static void moveReplacing(Path source, Path target) throws IOException {
      try {
         Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException atomicUnavailable) {
         Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
      }
   }
}
