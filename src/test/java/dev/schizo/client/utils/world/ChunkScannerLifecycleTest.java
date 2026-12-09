package dev.schizo.client.utils.world;

import static org.junit.jupiter.api.Assertions.*;

import dev.schizo.client.ClientAccess;
import org.junit.jupiter.api.Test;

class ChunkScannerLifecycleTest {
   @Test
   void stoppedOrWorldlessScannerDoesNotEnumerateLoadedChunks() {
      ChunkScanner scanner = new ChunkScanner(
         0,
         (chunkPos, chunk) -> fail("chunk callback must not run without a world"),
         null,
         null
      );

      assertDoesNotThrow(scanner::scanLoadedChunks);

      scanner.start();
      try {
         assertDoesNotThrow(scanner::scanLoadedChunks);
      } finally {
         scanner.stop();
      }
   }

   @Test
   void callbacksRequireAnActiveMatchingSessionAndWorld() {
      Object level = new Object();
      Object replacementLevel = new Object();

      assertTrue(ChunkScanner.matchesSessionContext(true, 7L, 7L, level, level, level));
      assertFalse(ChunkScanner.matchesSessionContext(false, 7L, 7L, level, level, level));
      assertFalse(ChunkScanner.matchesSessionContext(true, 7L, 8L, level, level, level));
      assertFalse(ChunkScanner.matchesSessionContext(true, 7L, 7L, level, replacementLevel, level));
      assertFalse(ChunkScanner.matchesSessionContext(true, 7L, 7L, level, level, null));
      assertFalse(ChunkScanner.matchesSessionContext(true, 7L, 7L, null, null, null));
   }

   @Test
   void disconnectInvalidatesTheOldLevelBeforeMinecraftDropsItsReference() {
      Object oldLevel = new Object();

      assertFalse(ChunkScanner.matchesSessionContext(
         true, 8L, 8L, oldLevel, oldLevel, null
      ));
   }

   @Test
   void restartingExecutorInvalidatesPreviouslyCapturedCallbacks() {
      ChunkScanner scanner = new ChunkScanner(0, null, null, null);
      Object level = new Object();
      scanner.start();
      try {
         long capturedGeneration = scanner.sessionGeneration();

         scanner.restartExecutor();

         assertFalse(ChunkScanner.matchesSessionContext(
            true, capturedGeneration, scanner.sessionGeneration(), level, level, level
         ));
      } finally {
         scanner.stop();
         ClientAccess.eventBus.unsubscribe(scanner);
      }
   }

   @Test
   void detectsWorldIdentityReplacementIncludingWorldLossAndCreation() {
      Object firstLevel = new Object();
      Object replacementLevel = new Object();

      assertFalse(ChunkScanner.isLevelReplacement(firstLevel, firstLevel));
      assertTrue(ChunkScanner.isLevelReplacement(firstLevel, replacementLevel));
      assertTrue(ChunkScanner.isLevelReplacement(firstLevel, null));
      assertTrue(ChunkScanner.isLevelReplacement(null, replacementLevel));
      assertTrue(ChunkScanner.isInvalidatedLevel(firstLevel, firstLevel));
      assertFalse(ChunkScanner.isInvalidatedLevel(firstLevel, replacementLevel));
      assertFalse(ChunkScanner.isInvalidatedLevel(null, null));
   }
}
