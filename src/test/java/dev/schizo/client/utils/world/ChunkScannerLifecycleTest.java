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
   void detectsWorldIdentityReplacementIncludingWorldLossAndCreation() {
      Object firstLevel = new Object();
      Object replacementLevel = new Object();

      assertFalse(ChunkScanner.isLevelReplacement(firstLevel, firstLevel));
      assertTrue(ChunkScanner.isLevelReplacement(firstLevel, replacementLevel));
      assertTrue(ChunkScanner.isLevelReplacement(firstLevel, null));
      assertTrue(ChunkScanner.isLevelReplacement(null, replacementLevel));
   }

   @Test
   void queuedCallbacksAreRejectedAfterTheSessionIsInvalidated() throws Exception {
      Object lifecycleLock = new Object();
      AtomicBoolean current = new AtomicBoolean(true);
      AtomicBoolean invoked = new AtomicBoolean();
      CountDownLatch taskQueued = new CountDownLatch(1);
      CountDownLatch allowCallback = new CountDownLatch(1);
      CountDownLatch taskFinished = new CountDownLatch(1);
      ExecutorService executor = Executors.newSingleThreadExecutor();

      try {
         Future<?> task = executor.submit(() -> {
            taskQueued.countDown();
            await(allowCallback);
            ChunkScanner.runCallbackIfCurrent(
               lifecycleLock,
               current::get,
               () -> invoked.set(true)
            );
            taskFinished.countDown();
         });

         assertTrue(taskQueued.await(5, TimeUnit.SECONDS));
         synchronized (lifecycleLock) {
            current.set(false);
         }
         allowCallback.countDown();

         assertTrue(taskFinished.await(5, TimeUnit.SECONDS));
         task.get(5, TimeUnit.SECONDS);
         assertFalse(invoked.get());
      } finally {
         allowCallback.countDown();
         executor.shutdownNow();
      }
   }

   @Test
   void lifecycleTransitionWaitsForAnAlreadyRunningCallbackToFinish() throws Exception {
      Object lifecycleLock = new Object();
      AtomicBoolean current = new AtomicBoolean(true);
      CountDownLatch callbackEntered = new CountDownLatch(1);
      CountDownLatch releaseCallback = new CountDownLatch(1);
      CountDownLatch stopAttempted = new CountDownLatch(1);
      CountDownLatch stopFinished = new CountDownLatch(1);
      ExecutorService executor = Executors.newFixedThreadPool(2);

      try {
         Future<?> callback = executor.submit(() ->
            ChunkScanner.runCallbackIfCurrent(lifecycleLock, current::get, () -> {
               callbackEntered.countDown();
               await(releaseCallback);
               assertTrue(current.get(), "the lifecycle transition must wait for this callback");
            })
         );

         assertTrue(callbackEntered.await(5, TimeUnit.SECONDS));
         Future<?> stop = executor.submit(() -> {
            stopAttempted.countDown();
            ChunkScanner.runCallbackIfCurrent(lifecycleLock, () -> true, () -> current.set(false));
            stopFinished.countDown();
         });

         assertTrue(stopAttempted.await(5, TimeUnit.SECONDS));
         assertFalse(stopFinished.await(100, TimeUnit.MILLISECONDS));

         releaseCallback.countDown();
         callback.get(5, TimeUnit.SECONDS);
         stop.get(5, TimeUnit.SECONDS);
         assertTrue(stopFinished.await(5, TimeUnit.SECONDS));
         assertFalse(current.get());
      } finally {
         releaseCallback.countDown();
         executor.shutdownNow();
      }
   }

   private static void await(CountDownLatch latch) {
      try {
         if (!latch.await(5, TimeUnit.SECONDS)) {
            throw new AssertionError("Timed out waiting for test latch");
         }
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
         throw new AssertionError("Interrupted while waiting for test latch", interrupted);
      }
   }

}
