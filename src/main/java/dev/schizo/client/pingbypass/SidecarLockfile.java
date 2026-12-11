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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * §5 lockfile: PID plus boot token, held for the sidecar's lifetime. A crashed
 * sidecar leaves a stale file; a stale PID must be detected and replaced, never
 * refused forever.
 */
public final class SidecarLockfile {
   public static final String FILE_NAME = "pingbypass.lock";

   public record Holder(long pid, String bootToken) {
   }

   public static final class AlreadyRunningException extends IOException {
      private final long holderPid;

      public AlreadyRunningException(long holderPid) {
         super("pingbypass sidecar already running with pid " + holderPid);
         this.holderPid = holderPid;
      }

      public long holderPid() {
         return this.holderPid;
      }
   }

   private final Path path;
   private boolean held;

   public SidecarLockfile(Path directory) {
      this.path = directory.resolve(FILE_NAME);
   }

   public Path path() {
      return this.path;
   }

   public Optional<Holder> read() {
      if (!Files.isRegularFile(this.path)) {
         return Optional.empty();
      }
      try {
         String text = Files.readString(this.path, StandardCharsets.UTF_8).trim();
         String[] parts = text.split("\\s+");
         if (parts.length < 2) {
            return Optional.empty();
         }
         return Optional.of(new Holder(Long.parseLong(parts[0]), parts[1]));
      } catch (IOException | NumberFormatException malformed) {
         return Optional.empty();
      }
   }

   /**
    * @return the stale PID that was replaced, if any
    * @throws AlreadyRunningException when a live process owns the lock
    */
   public OptionalLong acquire(long pid, String bootToken) throws IOException {
      Optional<Holder> existing = this.read();
      OptionalLong stalePid = OptionalLong.empty();
      if (existing.isPresent()) {
         Holder holder = existing.get();
         if (holder.pid() == pid) {
            // Same JVM already has a daemon; a crashed JVM cannot reach here,
            // so this lock is live and must not be replaced.
            throw new AlreadyRunningException(holder.pid());
         }
         if (isAlive(holder.pid())) {
            throw new AlreadyRunningException(holder.pid());
         }
         stalePid = OptionalLong.of(holder.pid());
      }
      write(pid, bootToken);
      this.held = true;
      return stalePid;
   }

   public boolean isHeld() {
      return this.held;
   }

   public void release() throws IOException {
      if (!this.held) {
         return;
      }
      this.held = false;
      Files.deleteIfExists(this.path);
   }

   private void write(long pid, String bootToken) throws IOException {
      String line = pid + " " + bootToken + System.lineSeparator();
      FileUtils.writeBytesAtomically(this.path, line.getBytes(StandardCharsets.UTF_8));
   }

   private static boolean isAlive(long pid) {
      if (pid <= 0L) {
         return false;
      }
      Optional<ProcessHandle> handle = ProcessHandle.of(pid);
      return handle.isPresent() && handle.get().isAlive();
   }
}
