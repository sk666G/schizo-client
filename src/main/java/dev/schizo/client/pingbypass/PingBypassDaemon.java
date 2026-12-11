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
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * Sidecar process owner: lockfile, token, loopback IPC and engine ticking.
 * Pure Java, so `java -cp ... PingBypassDaemon <dir>` keeps the upstream
 * connection alive after the Minecraft JVM is killed (G2).
 */
public final class PingBypassDaemon implements AutoCloseable {
   private static final long TICK_MS = 250L;
   private static final int RESYNC_FRAMES = 100;

   private final SidecarLockfile lockfile;
   private final SidecarToken token;
   private final SidecarServer server;
   private final PingBypassEngine engine;
   private final LongSupplier clock;
   private final ScheduledExecutorService ticker;
   private long resyncFrames;
   private boolean awaitingResync;
   private boolean closed;

   public PingBypassDaemon(Path directory) throws IOException {
      this(directory, System::currentTimeMillis);
   }

   public PingBypassDaemon(Path directory, LongSupplier clock) throws IOException {
      this.clock = clock;
      Files.createDirectories(directory);
      this.lockfile = new SidecarLockfile(directory);
      this.token = new SidecarToken(directory);
      this.lockfile.acquire(ProcessHandle.current().pid(), Long.toHexString(clock.getAsLong()));
      try {
         this.engine = new PingBypassEngine();
         // A fresh daemon starts fully attached; detach is the opt-in transition.
         this.engine.ready();
         this.server = new SidecarServer(this.token, "pingbypass");
         this.server.onMessage(this::onMessage);
         FileUtils.writeUtf8Atomically(directory.resolve("pingbypass.port"),
            Integer.toString(this.server.port()) + "\n");
      } catch (IOException | RuntimeException failure) {
         this.lockfile.release();
         throw failure;
      }
      this.ticker = Executors.newSingleThreadScheduledExecutor(runnable -> {
         Thread thread = new Thread(runnable, "pingbypass-daemon-tick");
         thread.setDaemon(true);
         return thread;
      });
      this.ticker.scheduleAtFixedRate(this::tick, TICK_MS, TICK_MS, TimeUnit.MILLISECONDS);
   }

   public int port() {
      return this.server.port();
   }

   public String token() {
      return this.server.token();
   }

   public PingBypassEngine engine() {
      return this.engine;
   }

   public boolean hasClient() {
      return this.server.hasClient();
   }

   private synchronized void onMessage(SidecarProtocol.Message message) {
      if (message instanceof SidecarProtocol.Detach detach) {
         if (this.engine.detach(this.clock.getAsLong(), detach.ceilingMs())) {
            this.send(new SidecarProtocol.State("DETACHED", "ceiling=" + this.engine.ceilingMs()));
         } else {
            this.send(new SidecarProtocol.Failed("detach", "engine was not READY"));
         }
         return;
      }
      if (message instanceof SidecarProtocol.Reattach) {
         if (!this.engine.reattach()) {
            this.send(new SidecarProtocol.Failed("reattach", "no detach on record"));
            return;
         }
         this.awaitingResync = true;
         this.resyncFrames = 0;
         this.send(new SidecarProtocol.State("ATTACHING", "send " + RESYNC_FRAMES + " position frames"));
         return;
      }
      if (message instanceof SidecarProtocol.Position) {
         if (!this.awaitingResync) {
            return;
         }
         this.resyncFrames++;
         if (this.resyncFrames >= RESYNC_FRAMES) {
            this.awaitingResync = false;
            if (this.engine.confirm((int) this.resyncFrames)) {
               this.send(new SidecarProtocol.Ready("pingbypass", "ATTACHED"));
            } else {
               this.send(new SidecarProtocol.Failed("resync", "confirmation gate refused"));
            }
         }
         return;
      }
      if (message instanceof SidecarProtocol.Panic) {
         this.engine.panic();
         this.send(new SidecarProtocol.State("PANIC", "operator panic"));
      }
   }

   private synchronized void tick() {
      if (this.closed || this.awaitingResync) {
         return;
      }
      if (this.engine.state() != PingBypassEngine.State.READY
         && this.engine.state() != PingBypassEngine.State.DETACHED) {
         return;
      }
      int keepalives = this.engine.tick(this.clock.getAsLong());
      if (keepalives < 0) {
         this.send(new SidecarProtocol.Alert("ceiling", "detach ceiling exceeded"));
         this.send(new SidecarProtocol.State("PANIC", "ceiling exceeded"));
      } else if (keepalives > 0) {
         this.send(new SidecarProtocol.State("KEEPALIVE", Long.toString(this.engine.keepalives())));
      }
   }

   private void send(SidecarProtocol.Message message) {
      try {
         this.server.send(message);
      } catch (IOException writeFailure) {
         // The client went away mid-frame; the next auth replaces it.
         System.err.println("pingbypass: ipc send failed: " + writeFailure.getMessage());
      }
   }

   @Override
   public synchronized void close() {
      if (this.closed) {
         return;
      }
      this.closed = true;
      this.ticker.shutdownNow();
      this.server.close();
      try {
         this.lockfile.release();
      } catch (IOException releaseFailure) {
         System.err.println("pingbypass: lock release failed: " + releaseFailure.getMessage());
      }
   }

   public static void main(String[] arguments) throws Exception {
      if (arguments.length < 1) {
         System.err.println("usage: PingBypassDaemon <state-directory>");
         System.exit(2);
      }
      Path directory = Path.of(arguments[0]);
      PingBypassDaemon daemon = new PingBypassDaemon(directory);
      Runtime.getRuntime().addShutdownHook(new Thread(daemon::close, "pingbypass-daemon-shutdown"));
      System.out.println("pingbypass daemon on 127.0.0.1:" + daemon.port());
      Thread.currentThread().join();
   }
}
