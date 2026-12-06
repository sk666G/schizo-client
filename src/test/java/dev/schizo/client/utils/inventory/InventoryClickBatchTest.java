package dev.schizo.client.utils.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InventoryClickBatchTest {
   @Test
   void alwaysRunsEndAfterSuccessfulBatch() {
      List<String> calls = new ArrayList<>();
      InventoryClickBatch.run(() -> calls.add("begin"), () -> calls.add("action"), () -> calls.add("end"));
      assertEquals(List.of("begin", "action", "end"), calls);
   }

   @Test
   void alwaysRunsEndAfterActionFailureAndPreservesTheOriginalFailure() {
      List<String> calls = new ArrayList<>();
      IllegalStateException actionFailure = new IllegalStateException("action");
      IllegalArgumentException cleanupFailure = new IllegalArgumentException("cleanup");
      IllegalStateException thrown = assertThrows(
         IllegalStateException.class,
         () -> InventoryClickBatch.run(
            () -> calls.add("begin"),
            () -> {
               calls.add("action");
               throw actionFailure;
            },
            () -> {
               calls.add("end");
               throw cleanupFailure;
            }
         )
      );
      assertEquals(actionFailure, thrown);
      assertEquals(List.of(cleanupFailure), List.of(thrown.getSuppressed()));
      assertEquals(List.of("begin", "action", "end"), calls);
   }

   @Test
   void runsEndWhenBatchInitializationFails() {
      List<String> calls = new ArrayList<>();
      IllegalStateException beginFailure = new IllegalStateException("begin");
      IllegalStateException thrown = assertThrows(
         IllegalStateException.class,
         () -> InventoryClickBatch.run(
            () -> {
               calls.add("begin");
               throw beginFailure;
            },
            () -> calls.add("action"),
            () -> calls.add("end")
         )
      );
      assertEquals(beginFailure, thrown);
      assertEquals(List.of("begin", "end"), calls);
   }
}
