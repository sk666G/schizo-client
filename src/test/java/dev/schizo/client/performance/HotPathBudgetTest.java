/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.schizo.client.desync.DesyncQueue;
import dev.schizo.client.phase.PhaseMachine;
import dev.schizo.client.phase.PhaseProofBook;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Hot-path budget checks for the two new state machines. These are not
 * microbenchmarks; they assert that a full tick's worth of work stays far below
 * the 50 ms tick budget on the JVM that runs the client.
 */
class HotPathBudgetTest {
   private static final int BURST = 200_000;
   private static final long BUDGET_NANOS = 1_000_000_000L;

   @Test
   void queueSustainsOneHundredTwentyEightPacketChurnPerTick() {
      DesyncQueue queue = new DesyncQueue(message -> {
      });
      queue.connect("live", "pin", 769);
      List<DesyncQueue.Token> drained = new ArrayList<>(DesyncQueue.CAPACITY);

      long start = System.nanoTime();
      for (int index = 0; index < BURST; index++) {
         queue.add(new DesyncQueue.Token(index, "live", 769, "pin", DesyncQueue.Kind.POSITION));
         if (queue.size() >= DesyncQueue.CAPACITY) {
            queue.drain(drained::add);
            drained.clear();
         }
      }
      long elapsed = System.nanoTime() - start;

      assertTrue(elapsed < BUDGET_NANOS, "queue burst took " + elapsed + " ns");
      assertEquals(0, queue.refusedCount());
   }

   @Test
   void proofBookStaysCheapAtCapacity() {
      PhaseMachine machine = new PhaseMachine(PhaseMachine.Tier.F, "pin");
      PhaseProofBook book = machine.proofs();
      book.setClassEnabled(PhaseMachine.PhaseClass.SHAPE_DESYNC, true);

      long start = System.nanoTime();
      for (int index = 0; index < 64; index++) {
         book.record(PhaseMachine.PhaseClass.SHAPE_DESYNC,
            new PhaseProofBook.Proof(index, "pin", 2.0, PhaseMachine.QUIET_TICKS, false));
      }
      int valid = book.validCount(PhaseMachine.PhaseClass.SHAPE_DESYNC);
      long elapsed = System.nanoTime() - start;

      assertEquals(64, valid);
      assertTrue(elapsed < 50_000_000L, "proof book took " + elapsed + " ns");
   }
}
