package dev.schizo.client.utils.world;

import static org.junit.jupiter.api.Assertions.*;

import dev.schizo.client.ClientAccess;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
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

      assertTrue(ChunkScanner.matchesSessionContext(true, 7L, 7L, level, level));
      assertFalse(ChunkScanner.matchesSessionContext(false, 7L, 7L, level, level));
      assertFalse(ChunkScanner.matchesSessionContext(true, 7L, 8L, level, level));
      assertFalse(ChunkScanner.matchesSessionContext(true, 7L, 7L, level, replacementLevel));
      assertFalse(ChunkScanner.matchesSessionContext(true, 7L, 7L, null, null));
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
            true, capturedGeneration, scanner.sessionGeneration(), level, level
         ));
      } finally {
         scanner.stop();
         ClientAccess.eventBus.unsubscribe(scanner);
      }
   }

   @Test
   void queuedCallbacksAreRejectedAfterTheSessionChanges() {
      Object callbackLock = new Object();
      AtomicBoolean current = new AtomicBoolean(true);
      AtomicBoolean invoked = new AtomicBoolean();

      current.set(false);
      boolean ran = ChunkScanner.runCallbackIfCurrentSession(
         callbackLock, current::get, () -> invoked.set(true)
      );

      assertFalse(ran);
      assertFalse(invoked.get());
   }

   @Test
   void stopBarrierWaitsForAnAlreadyRunningCallbackAndRejectsLaterWork() throws Exception {
      Object callbackLock = new Object();
      AtomicBoolean current = new AtomicBoolean(true);
      CountDownLatch callbackEntered = new CountDownLatch(1);
      CountDownLatch releaseCallback = new CountDownLatch(1);
      CountDownLatch barrierEntered = new CountDownLatch(1);
      CountDownLatch barrierCompleted = new CountDownLatch(1);
      AtomicBoolean laterCallbackInvoked = new AtomicBoolean();
      ExecutorService executor = Executors.newFixedThreadPool(2);

      try {
         Future<?> callback = executor.submit(() ->
            ChunkScanner.runCallbackIfCurrentSession(callbackLock, current::get, () -> {
               callbackEntered.countDown();
               try {
                  if (!releaseCallback.await(5, TimeUnit.SECONDS)) {
                     throw new AssertionError("callback release timed out");
                  }
               } catch (InterruptedException interrupted) {
                  Thread.currentThread().interrupt();
                  throw new AssertionError(interrupted);
               }
            })
         );
         assertTrue(callbackEntered.await(5, TimeUnit.SECONDS));

         current.set(false);
         Future<?> barrier = executor.submit(() -> {
            barrierEntered.countDown();
            synchronized (callbackLock) {
               // Equivalent to stop/restart waiting for in-flight callbacks.
            }
            barrierCompleted.countDown();
         });
         assertTrue(barrierEntered.await(5, TimeUnit.SECONDS));

         releaseCallback.countDown();
         callback.get(5, TimeUnit.SECONDS);
         barrier.get(5, TimeUnit.SECONDS);
         assertTrue(barrierCompleted.await(5, TimeUnit.SECONDS));

         assertFalse(ChunkScanner.runCallbackIfCurrentSession(
            callbackLock, current::get, () -> laterCallbackInvoked.set(true)
         ));
         assertFalse(laterCallbackInvoked.get());
      } finally {
         releaseCallback.countDown();
         executor.shutdownNow();
         assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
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
   }
}
