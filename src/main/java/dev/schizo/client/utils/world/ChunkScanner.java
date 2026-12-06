/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.utils.world;

import dev.schizo.client.ClientAccess;
import dev.schizo.client.events.ClientChunkCacheReplaceWithPacketDataEvent;
import dev.schizo.client.events.ConnectScreenConnectEvent;
import dev.schizo.client.events.EventHandler;
import dev.schizo.client.events.MinecraftDisconnectEvent;
import dev.schizo.client.events.LocalPlayerTickEvent;
import dev.schizo.client.events.PacketEvent;

import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.BooleanSupplier;
import java.util.function.BiConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

public class ChunkScanner implements ClientAccess {
   private final int workerCount;
   private final Object callbackLock = new Object();
   private final BiConsumer chunkLoadCallback;
   private final BiConsumer chunkUnloadCallback;
   private final BiConsumer blockUpdateCallback;
   private volatile ExecutorService executor;
   private volatile boolean running;
   private volatile long sessionGeneration;
   private volatile ClientLevel observedLevel;

   public synchronized void start() {
      if (this.running) {
         return;
      }
      this.sessionGeneration++;
      this.observedLevel = ClientAccess.schizoMinecraft == null
         ? null
         : ClientAccess.schizoMinecraft.level;
      this.running = true;
      if (this.workerCount > 0) {
         this.executor = createExecutor(this.workerCount);
      }
      ClientAccess.eventBus.subscribe(this);
   }

   public void scanLoadedChunks() {
      if (!this.running || this.chunkLoadCallback == null || this.isWorldUnavailable()) {
         return;
      }

      ClientLevel expectedLevel = ClientAccess.schizoMinecraft.level;
      long expectedGeneration = this.sessionGeneration;
      if (!this.isCurrentSession(expectedGeneration, expectedLevel)) {
         return;
      }

      Iterator chunks = WorldUtils.getLoadedChunks().iterator();
      while (chunks.hasNext()) {
         if (!this.isCurrentSession(expectedGeneration, expectedLevel)) {
            return;
         }
         LevelChunk chunk = (LevelChunk)chunks.next();
         this.dispatch(() -> this.chunkLoadCallback.accept(chunk.getPos(), chunk),
            expectedLevel, expectedGeneration);
      }
   }

   public void restartExecutor() {
      ExecutorService previous;
      synchronized (this) {
         this.sessionGeneration++;
         previous = this.executor;
         this.executor = this.running && this.workerCount > 0
            ? createExecutor(this.workerCount)
            : null;
      }
      this.awaitCallbacks();
      if (previous != null) {
         previous.shutdownNow();
      }
   }

   public ChunkScanner(int workerCount, BiConsumer chunkLoadCallback, BiConsumer chunkUnloadCallback, BiConsumer blockUpdateCallback) {
      this.workerCount = workerCount;
      this.chunkLoadCallback = chunkLoadCallback;
      this.chunkUnloadCallback = chunkUnloadCallback;
      this.blockUpdateCallback = blockUpdateCallback;
   }

   public ChunkScanner(int workerCount, ChunkScanner.Listener listener) {
      this(
         workerCount,
         (java.util.function.BiConsumer<net.minecraft.world.level.ChunkPos, net.minecraft.world.level.chunk.LevelChunk>)listener::onChunkLoaded,
         (java.util.function.BiConsumer<net.minecraft.world.level.ChunkPos, net.minecraft.world.level.chunk.LevelChunk>)listener::onChunkUnloaded,
         (java.util.function.BiConsumer<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>)listener::onBlockUpdated
      );
   }

   public ExecutorService getExecutor() {
      return this.executor;
   }

   @EventHandler
   private void onClientChunkCacheReplaceWithPacketDataEvent(
      ClientChunkCacheReplaceWithPacketDataEvent event
   ) {
      if (this.chunkLoadCallback == null) {
         return;
      }

      ClientLevel expectedLevel = ClientAccess.schizoMinecraft.level;
      long expectedGeneration = this.sessionGeneration;
      if (!this.isCurrentSession(expectedGeneration, expectedLevel)) {
         return;
      }

      LevelChunk chunk = event.getChunk();
      this.dispatch(() -> this.chunkLoadCallback.accept(chunk.getPos(), chunk),
         expectedLevel, expectedGeneration);
   }

   @EventHandler
   public void onPacketReceive(PacketEvent.Receive event) {
      if (!event.isFrom(ClientAccess.currentPlayConnection())) {
         return;
      }

      ClientLevel expectedLevel = ClientAccess.schizoMinecraft.level;
      long expectedGeneration = this.sessionGeneration;
      if (!this.isCurrentSession(expectedGeneration, expectedLevel)) {
         return;
      }

      if (this.blockUpdateCallback != null
         && event.getPacket() instanceof ClientboundBlockUpdatePacket blockPacket) {
         BlockPos blockPosition = blockPacket.getPos().immutable();
         BlockState blockState = blockPacket.getBlockState();
         this.dispatchPacketCallback(
            () -> this.blockUpdateCallback.accept(blockPosition, blockState),
            expectedLevel,
            expectedGeneration
         );
         return;
      }

      if (this.blockUpdateCallback != null
         && event.getPacket() instanceof ClientboundSectionBlocksUpdatePacket sectionPacket) {
         this.dispatchPacketCallback(() -> sectionPacket.runUpdates((position, state) -> {
            if (this.isCurrentSession(expectedGeneration, expectedLevel)) {
               this.blockUpdateCallback.accept(position.immutable(), state);
            }
         }), expectedLevel, expectedGeneration);
         return;
      }

      if (this.chunkUnloadCallback != null
         && event.getPacket() instanceof ClientboundForgetLevelChunkPacket forgetPacket) {
         net.minecraft.world.level.ChunkPos extractedChunkPosition;
         try {
            extractedChunkPosition = forgetPacket.pos();
         } catch (Throwable extractionFailure) {
            throw new MatchException(extractionFailure.toString(), extractionFailure);
         }

         ChunkPos copiedChunkPosition = new ChunkPos(extractedChunkPosition.x, extractedChunkPosition.z);
         ClientAccess.schizoMinecraft.executeIfPossible(() -> {
            if (!this.isCurrentSession(expectedGeneration, expectedLevel)) {
               return;
            }

            LevelChunk chunk = expectedLevel.getChunk(copiedChunkPosition.x, copiedChunkPosition.z);
            this.dispatch(
               () -> this.chunkUnloadCallback.accept(copiedChunkPosition, chunk),
               expectedLevel,
               expectedGeneration
            );
         });
      }
   }

   private void dispatchPacketCallback(
      Runnable action,
      ClientLevel expectedLevel,
      long expectedGeneration
   ) {
      if (!this.isCurrentSession(expectedGeneration, expectedLevel)) {
         return;
      }

      if (this.workerCount == 0) {
         ClientAccess.schizoMinecraft.executeIfPossible(
            () -> this.dispatch(action, expectedLevel, expectedGeneration)
         );
      } else {
         this.dispatch(action, expectedLevel, expectedGeneration);
      }
   }

   private void dispatch(
      Runnable action,
      ClientLevel expectedLevel,
      long expectedGeneration
   ) {
      if (!this.isCurrentSession(expectedGeneration, expectedLevel)) {
         return;
      }
      if (this.workerCount == 0) {
         runCallbackIfCurrentSession(this.callbackLock,
            () -> this.isCurrentSession(expectedGeneration, expectedLevel), action);
         return;
      }

      ExecutorService target = this.executor;
      if (target == null || target.isShutdown()) {
         return;
      }
      try {
         target.execute(() -> runCallbackIfCurrentSession(
            this.callbackLock,
            () -> this.isCurrentSession(expectedGeneration, expectedLevel),
            action
         ));
      } catch (RejectedExecutionException ignoredDuringShutdown) {
         // A concurrent stop/restart owns cancellation of work that has not started yet.
      }
   }

   private boolean isCurrentSession(long expectedGeneration, ClientLevel expectedLevel) {
      return matchesSessionContext(
         this.running,
         expectedGeneration,
         this.sessionGeneration,
         expectedLevel,
         ClientAccess.schizoMinecraft == null ? null : ClientAccess.schizoMinecraft.level
      );
   }

   static boolean matchesSessionContext(
      boolean running,
      long expectedGeneration,
      long currentGeneration,
      Object expectedLevel,
      Object currentLevel
   ) {
      return running
         && expectedGeneration == currentGeneration
         && expectedLevel != null
         && expectedLevel == currentLevel;
   }

   long sessionGeneration() {
      return this.sessionGeneration;
   }

   public void stop() {
      ExecutorService previous;
      synchronized (this) {
         if (!this.running) {
            return;
         }
         this.running = false;
         this.sessionGeneration++;
         previous = this.executor;
         this.executor = null;
         this.observedLevel = null;
         ClientAccess.eventBus.unsubscribe(this);
      }
      this.awaitCallbacks();
      if (previous != null) {
         previous.shutdownNow();
      }
   }

   private void awaitCallbacks() {
      synchronized (this.callbackLock) {
         // Acquiring this lock waits for any callback already in progress.
      }
   }

   static boolean runCallbackIfCurrentSession(
      Object callbackLock, BooleanSupplier isCurrentSession, Runnable action
   ) {
      synchronized (callbackLock) {
         if (!isCurrentSession.getAsBoolean()) {
            return false;
         }
         action.run();
         return true;
      }
   }

   private static ExecutorService createExecutor(int requestedWorkers) {
      return Executors.newFixedThreadPool(requestedWorkers);
   }

   // Run before default-priority module callbacks so they scan with the new generation.
   @EventHandler(priority = 200)
   private void onLocalPlayerTickEvent(LocalPlayerTickEvent event) {
      ClientLevel currentLevel = ClientAccess.schizoMinecraft.level;
      if (isLevelReplacement(this.observedLevel, currentLevel)) {
         this.observedLevel = currentLevel;
         this.restartExecutor();
      }
   }

   static boolean isLevelReplacement(Object observedLevel, Object currentLevel) {
      return observedLevel != currentLevel;
   }

   @EventHandler(priority = 200)
   private void onConnectScreenConnectEvent(ConnectScreenConnectEvent event) {
      this.restartExecutor();
   }

   @EventHandler(priority = 200)
   private void onMinecraftDisconnectEvent(MinecraftDisconnectEvent event) {
      this.restartExecutor();
   }

   public interface Listener {
      void onChunkLoaded(ChunkPos chunkPosition, LevelChunk chunk);

      void onChunkUnloaded(ChunkPos chunkPosition, LevelChunk chunk);

      void onBlockUpdated(BlockPos position, BlockState state);
   }
}
