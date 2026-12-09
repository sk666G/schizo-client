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
   private final BiConsumer chunkLoadCallback;
   private final BiConsumer chunkUnloadCallback;
   private final BiConsumer blockUpdateCallback;
   private volatile ExecutorService executor;
   private volatile boolean running;
   private volatile long sessionGeneration;
   private volatile ClientLevel observedLevel;
   private volatile ClientLevel invalidatedLevel;

   public synchronized void start() {
      if (this.running) {
         return;
      }
      this.sessionGeneration++;
      this.observedLevel = ClientAccess.schizoMinecraft == null
         ? null
         : ClientAccess.schizoMinecraft.level;
      this.invalidatedLevel = null;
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

   public synchronized void restartExecutor() {
      this.sessionGeneration++;
      ExecutorService previous = this.executor;
      if (previous != null) {
         previous.shutdownNow();
      }
      this.executor = this.running && this.workerCount > 0
         ? createExecutor(this.workerCount)
         : null;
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
      // Capture the session before checking the packet connection. If a disconnect
      // and reconnect happen between those operations, the generation check below
      // rejects this packet instead of assigning it to the new session.
      ClientLevel expectedLevel = ClientAccess.schizoMinecraft.level;
      long expectedGeneration = this.sessionGeneration;
      if (!event.isFrom(ClientAccess.currentPlayConnection())) {
         return;
      }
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
         action.run();
         return;
      }

      ExecutorService target = this.executor;
      if (target == null || target.isShutdown()) {
         return;
      }
      try {
         target.execute(() -> {
            if (this.isCurrentSession(expectedGeneration, expectedLevel)) {
               action.run();
            }
         });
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
         ClientAccess.schizoMinecraft == null ? null : ClientAccess.schizoMinecraft.level,
         this.observedLevel
      );
   }

   static boolean matchesSessionContext(
      boolean running,
      long expectedGeneration,
      long currentGeneration,
      Object expectedLevel,
      Object currentLevel,
      Object observedLevel
   ) {
      return running
         && expectedGeneration == currentGeneration
         && expectedLevel != null
         && expectedLevel == currentLevel
         && expectedLevel == observedLevel;
   }

   long sessionGeneration() {
      return this.sessionGeneration;
   }

   public synchronized void stop() {
      if (!this.running) {
         return;
      }
      this.running = false;
      this.sessionGeneration++;
      ClientAccess.eventBus.unsubscribe(this);
      ExecutorService previous = this.executor;
      this.executor = null;
      this.observedLevel = null;
      this.invalidatedLevel = null;
      if (previous != null) {
         previous.shutdownNow();
      }
   }

   private static ExecutorService createExecutor(int requestedWorkers) {
      return Executors.newFixedThreadPool(requestedWorkers);
   }

   // Run before default-priority module callbacks so they scan with the new generation.
   @EventHandler(priority = 200)
   private void onLocalPlayerTickEvent(LocalPlayerTickEvent event) {
      ClientLevel currentLevel = ClientAccess.schizoMinecraft.level;
      if (isInvalidatedLevel(this.invalidatedLevel, currentLevel)) {
         return;
      }
      if (isLevelReplacement(this.observedLevel, currentLevel)) {
         this.observedLevel = currentLevel;
         this.invalidatedLevel = null;
         this.restartExecutor();
      }
   }

   static boolean isLevelReplacement(Object observedLevel, Object currentLevel) {
      return observedLevel != currentLevel;
   }

   static boolean isInvalidatedLevel(Object invalidatedLevel, Object currentLevel) {
      return invalidatedLevel != null && invalidatedLevel == currentLevel;
   }

   @EventHandler(priority = 200)
   private void onConnectScreenConnectEvent(ConnectScreenConnectEvent event) {
      this.invalidatedLevel = ClientAccess.schizoMinecraft == null
         ? null
         : ClientAccess.schizoMinecraft.level;
      this.observedLevel = null;
      this.restartExecutor();
   }

   @EventHandler(priority = 200)
   private void onMinecraftDisconnectEvent(MinecraftDisconnectEvent event) {
      this.invalidatedLevel = ClientAccess.schizoMinecraft == null
         ? null
         : ClientAccess.schizoMinecraft.level;
      this.observedLevel = null;
      this.restartExecutor();
   }

   public interface Listener {
      void onChunkLoaded(ChunkPos chunkPosition, LevelChunk chunk);

      void onChunkUnloaded(ChunkPos chunkPosition, LevelChunk chunk);

      void onBlockUpdated(BlockPos position, BlockState state);
   }
}
