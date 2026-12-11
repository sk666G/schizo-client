package dev.schizo.client.phase;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PhaseGateTest {
   private static PhaseMachine p0() {
      return new PhaseMachine(PhaseMachine.Tier.P0, "pin-1");
   }

   private static PhaseProofBook.Proof proof(String pin) {
      return new PhaseProofBook.Proof(7L, pin, 1.5, 20, false);
   }

   @Test void ph09PerClassToggleRefusesArm() {
      PhaseMachine m = p0();
      m.proofs().record(PhaseMachine.PhaseClass.TRUST_DEFICIT, proof("pin-1"));
      m.proofs().setClassEnabled(PhaseMachine.PhaseClass.TRUST_DEFICIT, false);
      assertFalse(m.arm(PhaseMachine.PhaseClass.TRUST_DEFICIT, 1L, true, true, true, true));
      assertTrue(m.blockedReason().contains("class disabled"));
   }

   @Test void ph10ClassFDryRunsUntilThreeProofs() {
      PhaseMachine f = new PhaseMachine(PhaseMachine.Tier.F, "lan");
      assertFalse(f.arm(PhaseMachine.PhaseClass.SHAPE_DESYNC, 1L, true, true, true, true));
      assertTrue(f.blockedReason().contains("dry-run"));
      for (int i = 0; i < 3; i++) f.proofs().record(PhaseMachine.PhaseClass.SHAPE_DESYNC, new PhaseProofBook.Proof(i, "lan", 1.2, 20, false));
      assertTrue(f.arm(PhaseMachine.PhaseClass.SHAPE_DESYNC, 1L, true, true, true, true));
      assertTrue(f.dryRun());
   }

   @Test void ph11P0RefusesFirstCommitAtZeroProofs() {
      PhaseMachine m = p0();
      assertFalse(m.arm(PhaseMachine.PhaseClass.ENTITY_CARRY, 3L, true, true, true, true));
      assertTrue(m.blockedReason().contains("P0 refuses"));
      m.proofs().record(PhaseMachine.PhaseClass.ENTITY_CARRY, proof("pin-1"));
      assertTrue(m.arm(PhaseMachine.PhaseClass.ENTITY_CARRY, 3L, true, true, true, true));
      assertFalse(m.dryRun());
   }

   @Test void ph12ProofWithoutPinIsInvalid() {
      PhaseProofBook book = new PhaseProofBook(PhaseMachine.Tier.P1, "pin-1");
      book.record(PhaseMachine.PhaseClass.INTERACTION_SEQUENCED, new PhaseProofBook.Proof(1L, "", 2.0, 20, false));
      assertEquals(0, book.validCount(PhaseMachine.PhaseClass.INTERACTION_SEQUENCED));
   }

   @Test void ph13StalePinProofRejectedOnP0() {
      PhaseProofBook book = new PhaseProofBook(PhaseMachine.Tier.P0, "pin-2");
      PhaseProofBook.Proof stale = proof("pin-1");
      assertTrue(book.isStale(stale));
      book.record(PhaseMachine.PhaseClass.TRUST_DEFICIT, stale);
      assertEquals(0, book.validCount(PhaseMachine.PhaseClass.TRUST_DEFICIT));
   }

   @Test void ph14SeedRecheckedAgainstServerTruth() {
      PhaseMachine m = p0();
      m.proofs().record(PhaseMachine.PhaseClass.TRUST_DEFICIT, proof("pin-1"));
      assertFalse(m.arm(PhaseMachine.PhaseClass.TRUST_DEFICIT, 42L, true, true, false, true));
      assertTrue(m.blockedReason().contains("seed mismatch"));
   }

   @Test void ph15InvalidBlockRefusesArm() {
      PhaseMachine m = p0();
      m.proofs().record(PhaseMachine.PhaseClass.SHAPE_DESYNC, proof("pin-1"));
      assertFalse(m.arm(PhaseMachine.PhaseClass.SHAPE_DESYNC, 42L, true, true, true, false));
      assertTrue(m.blockedReason().contains("invalid block"));
   }
}
