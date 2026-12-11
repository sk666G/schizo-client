/*
 * Licensed under the MIT License.
 * Zio is not affiliated with or endorsed by Mio.
 */

package dev.schizo.client.pingbypass;

import java.util.List;

/** Pure sidecar state: detach lifetime, keepalive cadence, injection ladder, §9 failures. */
public final class PingBypassEngine {
   public enum State { OFFLINE, READY, DETACHED, ATTACHING, PANIC, FAILED }

   public enum Failure {
      AUTH, VERSION, MODE, TIMEOUT, EVICTED, UPSTREAM_EOF, JVM_KILL, AFK_UNSAFE,
      QUEUE_STALLED, INJECTION_CORRECTED, CEILING_EXCEEDED, PANIC,
      DUPLICATE_DETACH, REATTACH_WITHOUT_DETACH, TOKEN_MISMATCH, RESYNC_UNCONFIRMED
   }

   public record Rung(String label, double yawDelta, double pitchDelta, long holdMs) {
   }

   public static final List<Rung> LADDER = List.of(
      new Rung("none", 0.0, 0.0, 30_000L),
      new Rung("yaw-0.01", 0.01, 0.0, 30_000L),
      new Rung("yaw-0.01-fast", 0.01, 0.0, 12_000L),
      new Rung("yaw-pitch-0.01", 0.01, 0.01, 12_000L),
      new Rung("yaw-1.0-swing", 1.0, 0.0, 20_000L)
   );

   public static final double CEILING_HEADROOM = 0.8;
   public static final long KEEPALIVE_INTERVAL_MS = 1_000L;
   public static final int RESYNC_CONFIRM_TICKS = 100;

   private State state = State.OFFLINE;
   private Failure failure;
   private long detachedAt;
   private long ceilingMs;
   private long nextKeepaliveAt;
   private long keepalives;
   private int rungIndex;
   private long rungStartedAt;
   private int resyncTicks;

   public State state() { return this.state; }
   public Failure failure() { return this.failure; }
   public long keepalives() { return this.keepalives; }
   public int rung() { return this.rungIndex; }
   public int resyncTicks() { return this.resyncTicks; }
   public long ceilingMs() { return this.ceilingMs; }
   public Rung currentRung() { return LADDER.get(this.rungIndex); }

   public boolean fail(Failure reason) {
      this.failure = reason;
      this.state = State.FAILED;
      return false;
   }

   public boolean ready() {
      if (this.state != State.OFFLINE) {
         return false;
      }
      this.state = State.READY;
      return true;
   }

   /** Lowest surviving measurement minus 20%, never below one keepalive interval. */
   public long calibrate(long lowestSurvivingMs) {
      long headroom = Math.round(lowestSurvivingMs * CEILING_HEADROOM);
      this.ceilingMs = Math.max(KEEPALIVE_INTERVAL_MS, headroom);
      return this.ceilingMs;
   }

   public boolean detach(long now, long requestedCeilingMs) {
      if (this.state == State.DETACHED) {
         return this.fail(Failure.DUPLICATE_DETACH);
      }
      if (this.state != State.READY) {
         return false;
      }
      long effective = this.ceilingMs > 0 ? this.ceilingMs : Math.max(KEEPALIVE_INTERVAL_MS, requestedCeilingMs);
      this.ceilingMs = effective;
      this.detachedAt = now;
      this.nextKeepaliveAt = now;
      this.state = State.DETACHED;
      return true;
   }

   /** Emits due keepalives; expires into PANIC once the ceiling passes. */
   public int tick(long now) {
      if (this.state != State.DETACHED) {
         return 0;
      }
      if (now - this.detachedAt >= this.ceilingMs) {
         this.state = State.PANIC;
         this.failure = Failure.CEILING_EXCEEDED;
         return 0;
      }
      int sent = 0;
      while (this.nextKeepaliveAt <= now) {
         sent++;
         this.keepalives++;
         this.nextKeepaliveAt += KEEPALIVE_INTERVAL_MS;
      }
      return sent;
   }

   public boolean reattach() {
      if (this.state != State.DETACHED) {
         return this.fail(Failure.REATTACH_WITHOUT_DETACH);
      }
      this.state = State.ATTACHING;
      this.resyncTicks = 0;
      return true;
   }

   /** 100 quiet ticks confirm the reattach; corrections or short counts do not. */
   public boolean confirm(int quietTicks) {
      if (this.state != State.ATTACHING) {
         return false;
      }
      this.resyncTicks = quietTicks;
      if (quietTicks < RESYNC_CONFIRM_TICKS) {
         this.fail(Failure.RESYNC_UNCONFIRMED);
         return false;
      }
      this.state = State.READY;
      return true;
   }

   public Rung beginInjection(long now) {
      this.rungIndex = Math.min(this.rungIndex + 1, LADDER.size() - 1);
      this.rungStartedAt = now;
      return this.currentRung();
   }

   /** A correction drops one rung; never below the no-injection rung. */
   public Rung corrected(long now) {
      this.rungIndex = Math.max(0, this.rungIndex - 1);
      this.rungStartedAt = now;
      if (this.rungIndex == 0) {
         this.failure = Failure.INJECTION_CORRECTED;
      }
      return this.currentRung();
   }

   public boolean holdExpired(long now) {
      return now - this.rungStartedAt >= this.currentRung().holdMs();
   }

   public boolean panic() {
      this.state = State.PANIC;
      this.failure = Failure.PANIC;
      return true;
   }
}
