/*
 * Licensed under the MIT License.
 */

package dev.schizo.client.pingbypass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PingBypassEngineTest {
   @Test
   void p1LifecycleDetachKeepaliveReattachConfirm() {
      PingBypassEngine engine = new PingBypassEngine();
      assertTrue(engine.ready());
      assertTrue(engine.detach(0L, 60_000L));
      assertEquals(5, engine.tick(4_500L));
      assertTrue(engine.reattach());
      assertTrue(engine.confirm(100));
      assertEquals(PingBypassEngine.State.READY, engine.state());
   }

   @Test
   void p2CeilingExpiresIntoPanic() {
      PingBypassEngine engine = new PingBypassEngine();
      engine.ready();
      engine.detach(0L, 10_000L);
      assertEquals(0, engine.tick(10_000L));
      assertEquals(PingBypassEngine.State.PANIC, engine.state());
      assertEquals(PingBypassEngine.Failure.CEILING_EXCEEDED, engine.failure());
   }

   @Test
   void p3CalibrationTakesTwentyPercentHeadroom() {
      PingBypassEngine engine = new PingBypassEngine();
      assertEquals(4_800L, engine.calibrate(6_000L));
      assertEquals(1_000L, engine.calibrate(100L));
   }

   @Test
   void p4LadderStepsUpAndCorrectionStepsDown() {
      PingBypassEngine engine = new PingBypassEngine();
      assertEquals("yaw-0.01", engine.beginInjection(0L).label());
      assertEquals("yaw-0.01-fast", engine.beginInjection(1_000L).label());
      assertEquals("yaw-0.01", engine.corrected(2_000L).label());
      assertEquals("none", engine.corrected(3_000L).label());
      assertEquals(PingBypassEngine.Failure.INJECTION_CORRECTED, engine.failure());
   }

   @Test
   void p5RungHoldExpires() {
      PingBypassEngine engine = new PingBypassEngine();
      engine.beginInjection(0L);
      assertFalse(engine.holdExpired(29_999L));
      assertTrue(engine.holdExpired(30_000L));
   }

   @Test
   void p6FailureVocabularyCoversSectionNine() {
      assertEquals(16, PingBypassEngine.Failure.values().length);
      for (PingBypassEngine.Failure failure : PingBypassEngine.Failure.values()) {
         PingBypassEngine engine = new PingBypassEngine();
         assertFalse(engine.fail(failure));
         assertEquals(PingBypassEngine.State.FAILED, engine.state());
      }
   }

   @Test
   void p7DuplicateDetachAndReattachWithoutDetachFail() {
      PingBypassEngine engine = new PingBypassEngine();
      engine.ready();
      engine.detach(0L, 1_000L);
      assertFalse(engine.detach(1L, 1_000L));
      assertEquals(PingBypassEngine.Failure.DUPLICATE_DETACH, engine.failure());

      PingBypassEngine fresh = new PingBypassEngine();
      fresh.ready();
      assertFalse(fresh.reattach());
      assertEquals(PingBypassEngine.Failure.REATTACH_WITHOUT_DETACH, fresh.failure());
   }

   @Test
   void p8ShortResyncDoesNotConfirm() {
      PingBypassEngine engine = new PingBypassEngine();
      engine.ready();
      engine.detach(0L, 1_000L);
      engine.reattach();
      assertFalse(engine.confirm(99));
      assertEquals(PingBypassEngine.Failure.RESYNC_UNCONFIRMED, engine.failure());
   }
}
