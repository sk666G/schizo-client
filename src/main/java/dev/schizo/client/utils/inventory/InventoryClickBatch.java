package dev.schizo.client.utils.inventory;

public final class InventoryClickBatch {
   private InventoryClickBatch() {
   }

   public static void run(Runnable begin, Runnable action, Runnable end) {
      Throwable failure = null;
      try {
         begin.run();
         action.run();
      } catch (RuntimeException | Error actionFailure) {
         failure = actionFailure;
         throw actionFailure;
      } finally {
         try {
            end.run();
         } catch (RuntimeException | Error cleanupFailure) {
            if (failure != null) {
               failure.addSuppressed(cleanupFailure);
            } else {
               throw cleanupFailure;
            }
         }
      }
   }
}
