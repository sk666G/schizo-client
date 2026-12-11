package dev.schizo.client.phase;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PhaseMachineTest {
   private static PhaseMachine p1() {
      return new PhaseMachine(PhaseMachine.Tier.P1, "pin-1");
   }

   private static boolean arm(PhaseMachine m) {
      return m.arm(PhaseMachine.PhaseClass.TRUST_DEFICIT, 42L, true, true, true, true);
   }

   @Test void ph01ArmNeedsResolvableExit() {
      PhaseMachine m = p1();
      assertFalse(m.arm(PhaseMachine.PhaseClass.TRUST_DEFICIT, 42L, false, true, true, true));
      assertTrue(m.blockedReason().contains("exit"));
   }

   @Test void ph02RotationSnappedBeforeArm() {
      PhaseMachine m = p1();
      assertFalse(m.arm(PhaseMachine.PhaseClass.TRUST_DEFICIT, 42L, true, false, true, true));
      assertTrue(m.blockedReason().contains("rotation"));
   }

   @Test void ph03CommitBeforeStageRefused() {
      PhaseMachine m = p1();
      assertTrue(arm(m));
      assertEquals(PhaseMachine.State.ALIGNED, m.state());
      assertFalse(m.commit());
      assertTrue(m.blockedReason().contains("stage"));
   }

   @Test void ph04TokenHeldForCommit() {
      PhaseMachine m = p1();
      assertTrue(arm(m));
      assertFalse(m.tokenHeld());
      assertTrue(m.stage());
      assertTrue(m.tokenHeld());
      assertTrue(m.commit());
      assertEquals(PhaseMachine.State.COMMIT, m.state());
   }

   @Test void ph05SuccessIsAbsenceOfCorrection() {
      PhaseMachine m = p1();
      assertTrue(arm(m));
      assertTrue(m.stage());
      assertTrue(m.commit());
      assertFalse(m.observeAfterCommit(false, 1.4, 19));
      assertEquals(PhaseMachine.State.VERIFY, m.state());
      assertTrue(m.observeAfterCommit(false, 1.4, 20));
      assertEquals(PhaseMachine.State.SUCCESS, m.state());
      assertEquals(1, m.proofs().validCount(PhaseMachine.PhaseClass.TRUST_DEFICIT));
   }

   @Test void ph06RollbackBoundedByTenTicks() {
      PhaseMachine m = p1();
      assertTrue(arm(m));
      assertTrue(m.stage());
      assertTrue(m.commit());
      assertFalse(m.observeAfterCommit(true, 0.0, 0));
      assertEquals(PhaseMachine.State.ROLLBACK, m.state());
      for (int i = 1; i <= 10; i++) assertTrue(m.fail("correction"), "tick " + i);
      assertFalse(m.fail("correction"));
   }

   @Test void ph07PanicLadderIsFixedOrder() {
      PhaseMachine m = p1();
      assertTrue(arm(m));
      assertTrue(m.stage());
      assertTrue(m.commit());
      m.fail("suffocate");
      assertEquals(java.util.List.of("water_bucket", "teleport", "relog"), m.panicLadder());
      PhaseMachine v = p1();
      assertTrue(arm(v));
      assertTrue(v.stage());
      assertTrue(v.commit());
      v.fail("void");
      assertEquals(java.util.List.of("teleport", "relog"), v.panicLadder());
   }

   @Test void ph08TerminalClearsTokenAndRestores() {
      PhaseMachine m = p1();
      assertTrue(arm(m));
      assertTrue(m.stage());
      assertTrue(m.commit());
      assertTrue(m.observeAfterCommit(false, 2.0, 20));
      m.finish();
      assertEquals(PhaseMachine.State.IDLE, m.state());
      assertFalse(m.tokenHeld());
      assertTrue(m.dryRun());
   }
}
