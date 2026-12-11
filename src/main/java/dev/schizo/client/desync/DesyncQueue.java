/*
 * Licensed under the MIT License.
 * Zio is not affiliated with or endorsed by Mio.
 */

package dev.schizo.client.desync;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Queue every exploit sits behind (OMEGA §8). Pure Java so DS-01..DS-14 are
 * testable without the Minecraft classpath; consumers may only attach after the
 * unit contract is green. State is owned by the client thread.
 */
public final class DesyncQueue {
   public enum State { IDLE, HOLDING, DRAINING, DEFERRED, RESYNC, DEAD }

   public enum Kind { POSITION, TRANSACTION, KEEPALIVE }

   /** `(seq, identity, protocolVersion, viaPin)` per DS-03. */
   public record Token(long seq, String identity, int protocolVersion, String viaPin, Kind kind) {
      public Token {
         Objects.requireNonNull(identity, "identity");
         Objects.requireNonNull(viaPin, "viaPin");
         Objects.requireNonNull(kind, "kind");
      }
   }

   @FunctionalInterface
   public interface Sink { void send(Token token); }

   @FunctionalInterface
   public interface Logger { void log(String message); }

   public static final int CAPACITY = 128;

   private final ArrayDeque<Token> tokens = new ArrayDeque<>(CAPACITY);
   private final List<Token> drainBuffer = new ArrayList<>(CAPACITY);
   private final Set<String> owners = new HashSet<>();
   private final Thread ownerThread = Thread.currentThread();
   private final Logger logger;

   private State state = State.IDLE;
   private String connectionIdentity;
   private long nextSeq;
   private String expectedPin;
   private int expectedProtocol = Integer.MIN_VALUE;
   private int overflowCount;
   private int refusedCount;
   private int staleCount;

   public DesyncQueue(Logger logger) {
      this.logger = Objects.requireNonNull(logger, "logger");
   }

   public synchronized State state() { return this.state; }

   public synchronized int size() { return this.tokens.size(); }

   public synchronized int overflowCount() { return this.overflowCount; }

   public synchronized int refusedCount() { return this.refusedCount; }

   public synchronized int staleCount() { return this.staleCount; }

   /** DS-01 / DS-13: one connection identity and one owner per identity. */
   public synchronized void connect(String identity, String pin, int protocolVersion) {
      Objects.requireNonNull(identity, "identity");
      if (!this.owners.add(identity)) {
         this.refusedCount++;
         this.logger.log("owner already registered: " + identity);
         return;
      }
      this.connectionIdentity = identity;
      this.expectedPin = pin;
      this.expectedProtocol = protocolVersion;
      this.state = State.IDLE;
   }

   /** DS-01: a different connection cannot inject while one is live. */
   public synchronized boolean acceptsIdentity(String identity) {
      return this.connectionIdentity == null || this.connectionIdentity.equals(identity);
   }

   /** DS-10: RESYNC clears without resending anything it rejected. */
   public synchronized void resync() {
      this.tokens.clear();
      this.state = this.state == State.DEAD ? State.DEAD : State.RESYNC;
   }

   /** DS-12: DEAD keeps no state and refuses further callbacks. */
   public synchronized void markDead() {
      this.tokens.clear();
      this.drainBuffer.clear();
      this.connectionIdentity = null;
      this.state = State.DEAD;
   }

   /** DS-07: only the client thread mutates. */
   public synchronized boolean add(Token token) {
      if (Thread.currentThread() != this.ownerThread) {
         this.refusedCount++;
         this.logger.log("off-thread mutation refused: " + token.seq());
         return false;
      }
      if (this.state == State.DEAD) {
         this.refusedCount++;
         this.logger.log("queue is DEAD, token " + token.seq() + " refused");
         return false;
      }
      if (!this.acceptsIdentity(token.identity())) {
         this.refusedCount++;
         this.logger.log("identity mismatch: " + token.identity());
         return false;
      }
      if (this.tokens.size() >= CAPACITY) {
         this.overflowCount++;
         this.logger.log("overflow " + this.overflowCount + " at " + CAPACITY + ", dropping oldest");
         this.tokens.pollFirst();
      }
      if (token.seq() < this.nextSeq) {
         this.staleCount++;
         this.logger.log("stale seq " + token.seq() + " < " + this.nextSeq);
         return false;
      }
      this.nextSeq = Math.max(this.nextSeq, token.seq() + 1);
      this.tokens.addLast(token);
      if (this.state == State.IDLE || this.state == State.RESYNC) {
         this.state = State.HOLDING;
      }
      return true;
   }

   /**
    * DS-03/04/05/06: strict FIFO drain, stale tags dropped, transactions and
    * keepalives egress even while DEFERRED. Returns the number sent.
    */
   public synchronized int drain(Sink sink) {
      if (this.state == State.DEAD) {
         return 0;
      }
      this.drainBuffer.clear();
      this.drainBuffer.addAll(this.tokens);
      this.tokens.clear();
      boolean deferredAtStart = this.state == State.DEFERRED;
      this.state = State.DRAINING;
      int sent = 0;
      for (Token token : this.drainBuffer) {
         boolean bypass = token.kind() != Kind.POSITION;
         boolean stale = this.expectedPin != null && !this.expectedPin.equals(token.viaPin())
            || this.expectedProtocol != Integer.MIN_VALUE && this.expectedProtocol != token.protocolVersion();
         if (stale) {
            this.staleCount++;
            this.logger.log("stale pin/protocol dropped: " + token.seq());
            continue;
         }
         if (deferredAtStart && !bypass) {
            this.tokens.addLast(token);
            continue;
         }
         sink.send(token);
         sent++;
      }
      if (this.tokens.isEmpty() && this.state == State.DRAINING) {
         this.state = State.IDLE;
      }
      return sent;
   }

   /** DS-08: disable reports the true position before draining anything queued. */
   public synchronized void release(boolean truePosition, Sink positionSink, Sink sink) {
      if (truePosition && this.state != State.DEAD && positionSink != null) {
         positionSink.send(new Token(this.nextSeq++, this.connectionIdentity == null ? "local" : this.connectionIdentity,
            this.expectedProtocol, this.expectedPin == null ? "" : this.expectedPin, Kind.POSITION));
      }
      this.drain(sink);
   }

   /** DS-09/11: a dead connection never fires the sink again. */
   public synchronized int drainIfAlive(Sink sink) {
      return this.state == State.DEAD ? 0 : this.drain(sink);
   }

   public synchronized void defer(boolean deferred) {
      if (this.state != State.DEAD) {
         this.state = deferred ? State.DEFERRED : (this.tokens.isEmpty() ? State.IDLE : State.HOLDING);
      }
   }
}
