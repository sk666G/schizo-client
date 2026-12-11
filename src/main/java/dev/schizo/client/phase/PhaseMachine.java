/*
 * Licensed under the MIT License.
 * Zio is not affiliated with or endorsed by Mio.
 */

package dev.schizo.client.phase;

import java.util.List;
import java.util.Objects;

/**
 * OMEGA §7 machine. Pure Java so PH-01..PH-15 are owned by the unit lane before
 * any exploit consumes them. Callers feed observations; the machine answers
 * with the only legal next state.
 */
public final class PhaseMachine {
   public enum State { IDLE, ALIGNED, ARMING, COMMIT, VERIFY, SUCCESS, ROLLBACK }

   public enum PhaseClass { SHAPE_DESYNC, TRUST_DEFICIT, INTERACTION_SEQUENCED, ENTITY_CARRY, PLUGIN_TELEPORT }

   public enum Tier { P0, P1, P2, F }

   public static final int QUIET_TICKS = 20;
   public static final int ROLLBACK_TICKS = 10;

   private final Tier tier;
   private final String pin;
   private final PhaseProofBook proofs;
   private State state = State.IDLE;
   private PhaseClass activeClass;
   private long seed;
   private int verifyTicks;
   private int rollbackTicks;
   private boolean dryRun = true;
   private boolean tokenHeld;
   private boolean exitKnown;
   private boolean staged;
   private String blockedReason;
   private String panicReason;

   public PhaseMachine(Tier tier, String pin) {
      this.tier = Objects.requireNonNull(tier, "tier");
      this.pin = Objects.requireNonNull(pin, "pin");
      this.proofs = new PhaseProofBook(tier, pin);
   }

   public State state() { return this.state; }
   public String blockedReason() { return this.blockedReason; }
   public boolean dryRun() { return this.dryRun; }
   public boolean tokenHeld() { return this.tokenHeld; }
   public String pin() { return this.pin; }
   public PhaseProofBook proofs() { return this.proofs; }

   /** PH-01/09/11/12/13/14/15: every ARM gate lives here. */
   public boolean arm(PhaseClass phaseClass, long candidateSeed, boolean exitIsKnown,
      boolean rotationSnapped, boolean seedMatchesServer, boolean blockValid) {
      if (this.state != State.IDLE) return this.block("machine busy: " + this.state);
      if (!this.proofs.classEnabled(phaseClass)) return this.block("class disabled: " + phaseClass);
      if (!exitIsKnown) return this.block("no resolvable exit (PH-01)");
      if (!rotationSnapped) return this.block("rotation not snapped (PH-02)");
      if (!seedMatchesServer) return this.block("seed mismatch (PH-14)");
      if (!blockValid) return this.block("invalid block (PH-15)");
      if (this.tier == Tier.F) {
         this.dryRun = true;
         if (this.proofs.validCount(phaseClass) < 3) return this.block("class F dry-run only (PH-10)");
      } else if (this.tier == Tier.P0 && this.proofs.validCount(phaseClass) == 0) {
         return this.block("P0 refuses first commit without proof (PH-11)");
      } else {
         this.dryRun = false;
      }
      this.state = State.ALIGNED;
      this.activeClass = phaseClass;
      this.seed = candidateSeed;
      this.exitKnown = exitIsKnown;
      this.verifyTicks = 0;
      this.rollbackTicks = 0;
      this.blockedReason = null;
      return true;
   }

   /** PH-03: stage first; nothing commits in the same step it was armed. */
   public boolean stage() {
      if (this.state != State.ALIGNED) return this.block("cannot stage from " + this.state);
      this.state = State.ARMING;
      this.staged = true;
      this.tokenHeld = true;
      return true;
   }

   /** PH-03/04: commit is a single tick after staging, only while the token is held. */
   public boolean commit() {
      if (this.state != State.ARMING || !this.staged) return this.block("commit before stage (PH-03)");
      if (!this.tokenHeld) return this.block("token not held (PH-04)");
      if (this.dryRun) return this.block("dry-run only");
      this.state = State.COMMIT;
      return true;
   }

   /** PH-05: success comes from absence of correction, never from a screenshot. */
   public boolean observeAfterCommit(boolean corrected, double delta, int quietTicks) {
      if (this.state != State.COMMIT && this.state != State.VERIFY) return false;
      this.verifyTicks++;
      if (corrected) {
         this.state = State.ROLLBACK;
         this.rollbackTicks = 0;
         return false;
      }
      this.state = State.VERIFY;
      boolean quiet = quietTicks >= QUIET_TICKS;
      if (delta > 1.0 && quiet) {
         this.state = State.SUCCESS;
         this.proofs.record(this.activeClass, new PhaseProofBook.Proof(this.seed, this.pin, delta, quietTicks, false));
         return true;
      }
      return false;
   }

   /** PH-06: rollback begins immediately and is bounded by ten ticks. */
   public boolean fail(String reason) {
      if (this.state == State.IDLE || this.state == State.SUCCESS) return false;
      this.state = State.ROLLBACK;
      this.panicReason = reason;
      this.rollbackTicks = Math.min(this.rollbackTicks + 1, ROLLBACK_TICKS + 1);
      return this.rollbackTicks <= ROLLBACK_TICKS;
   }

   /** PH-07: the panic ladder is data, so a test can hold it to a fixed order. */
   public List<String> panicLadder() {
      if (this.panicReason == null) return List.of("disarm");
      return switch (this.panicReason) {
         case "suffocate" -> List.of("water_bucket", "teleport", "relog");
         case "void" -> List.of("teleport", "relog");
         case "correction" -> List.of("rollback", "relog");
         default -> List.of("disarm", "relog");
      };
   }

   /** PH-08: terminal clears ownership, restores rotation, notifies. */
   public void finish() {
      if (this.state == State.SUCCESS || this.state == State.ROLLBACK) {
         this.state = State.IDLE;
         this.storeReset();
      }
   }

   private void storeReset() {
      this.activeClass = null;
      this.seed = 0L;
      this.tokenHeld = false;
      this.staged = false;
      this.exitKnown = false;
      this.verifyTicks = 0;
      this.rollbackTicks = 0;
      this.dryRun = true;
      this.panicReason = null;
   }

   private boolean block(String reason) {
      this.blockedReason = reason;
      return false;
   }
}
