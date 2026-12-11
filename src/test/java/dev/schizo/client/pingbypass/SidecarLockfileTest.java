/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.pingbypass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SidecarLockfileTest {
   @TempDir
   Path directory;

   @Test
   void acquireWritesHolderAndReleaseRemovesIt() throws IOException {
      SidecarLockfile lock = new SidecarLockfile(this.directory);

      OptionalLong stale = lock.acquire(ProcessHandle.current().pid(), "boot-a");

      assertTrue(stale.isEmpty());
      assertTrue(lock.isHeld());
      assertEquals(ProcessHandle.current().pid(), lock.read().orElseThrow().pid());

      lock.release();
      assertFalse(Files.exists(lock.path()));
   }

   @Test
   void liveHolderIsRefused() throws IOException {
      SidecarLockfile first = new SidecarLockfile(this.directory);
      first.acquire(ProcessHandle.current().pid(), "boot-a");

      SidecarLockfile second = new SidecarLockfile(this.directory);
      SidecarLockfile.AlreadyRunningException refused = assertThrows(
         SidecarLockfile.AlreadyRunningException.class,
         () -> second.acquire(ProcessHandle.current().pid() + 1, "boot-b")
      );

      assertEquals(ProcessHandle.current().pid(), refused.holderPid());
   }

   @Test
   void stalePidIsReplacedNotRefused() throws IOException {
      SidecarLockfile lock = new SidecarLockfile(this.directory);
      Files.writeString(lock.path(), "999999 deadbeef\n");

      OptionalLong stale = lock.acquire(ProcessHandle.current().pid(), "boot-c");

      assertEquals(999999L, stale.orElseThrow());
      assertEquals(ProcessHandle.current().pid(), lock.read().orElseThrow().pid());
   }

   @Test
   void malformedLockfileReadsEmpty() throws IOException {
      SidecarLockfile lock = new SidecarLockfile(this.directory);
      Files.writeString(lock.path(), "not-a-pid");

      assertEquals(Optional.empty(), lock.read());
   }

   @Test
   void tokenRotatesAndMismatches() throws IOException {
      SidecarToken tokens = new SidecarToken(this.directory);

      String first = tokens.rotate();
      String second = tokens.rotate();

      assertNotEquals(first, second);
      assertEquals(64, first.length());
      assertEquals(second, tokens.read().orElseThrow());
      assertTrue(SidecarToken.matches(first, first.toUpperCase()));
      assertFalse(SidecarToken.matches(first, second));
      assertFalse(SidecarToken.matches(first, null));
   }
}
