/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.pingbypass;

import dev.schizo.client.utils.FileUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Optional;

/**
 * §5 token: 32 random bytes as hex, written once per sidecar start, rotated on
 * every restart. The client re-reads it and never caches across restarts.
 */
public final class SidecarToken {
   public static final String FILE_NAME = "pingbypass.token";
   public static final int BYTES = 32;

   private final Path path;
   private final SecureRandom random = new SecureRandom();

   public SidecarToken(Path directory) {
      this.path = directory.resolve(FILE_NAME);
   }

   public Path path() {
      return this.path;
   }

   /** Writes a fresh token and returns its hex value. */
   public String rotate() throws IOException {
      byte[] bytes = new byte[BYTES];
      this.random.nextBytes(bytes);
      String hex = HexFormat.of().formatHex(bytes);
      FileUtils.writeBytesAtomically(this.path, (hex + System.lineSeparator()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
      return hex;
   }

   public Optional<String> read() {
      if (!Files.isRegularFile(this.path)) {
         return Optional.empty();
      }
      try {
         String hex = Files.readString(this.path).trim();
         if (hex.length() != BYTES * 2) {
            return Optional.empty();
         }
         HexFormat.of().parseHex(hex);
         return Optional.of(hex.toLowerCase(java.util.Locale.ROOT));
      } catch (IOException | IllegalArgumentException malformed) {
         return Optional.empty();
      }
   }

   /** Constant-time comparison of a presented token against a stored one. */
   public static boolean matches(String expected, String presented) {
      if (expected == null || presented == null) {
         return false;
      }
      byte[] a = expected.toLowerCase(java.util.Locale.ROOT).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
      byte[] b = presented.toLowerCase(java.util.Locale.ROOT).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
      return MessageDigest.isEqual(a, b);
   }
}
