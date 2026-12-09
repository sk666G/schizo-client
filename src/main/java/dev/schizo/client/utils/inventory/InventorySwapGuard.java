/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.utils.inventory;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/** Provides exception-safe cleanup for inventory actions and temporary swaps. */
public final class InventorySwapGuard {
   private InventorySwapGuard() {
   }

   static void run(Runnable swapIn, Runnable action, Runnable swapBack) {
      run(swapIn, action, swapBack, () -> false);
   }

   static void run(
      Runnable swapIn,
      Runnable action,
      Runnable swapBack,
      BooleanSupplier swapAppliedAfterFailure
   ) {
      Objects.requireNonNull(swapIn, "swapIn");
      Objects.requireNonNull(action, "action");
      Objects.requireNonNull(swapBack, "swapBack");
      Objects.requireNonNull(swapAppliedAfterFailure, "swapAppliedAfterFailure");

      try {
         swapIn.run();
      } catch (RuntimeException | Error swapFailure) {
         boolean swapApplied;
         try {
            swapApplied = swapAppliedAfterFailure.getAsBoolean();
         } catch (RuntimeException | Error inspectionFailure) {
            if (inspectionFailure != swapFailure) {
               swapFailure.addSuppressed(inspectionFailure);
            }
            throw swapFailure;
         }

         if (swapApplied) {
            try {
               swapBack.run();
            } catch (RuntimeException | Error restoreFailure) {
               if (restoreFailure != swapFailure) {
                  swapFailure.addSuppressed(restoreFailure);
               }
            }
         }
         throw swapFailure;
      }

      try {
         action.run();
      } catch (RuntimeException | Error actionFailure) {
         try {
            swapBack.run();
         } catch (RuntimeException | Error restoreFailure) {
            if (restoreFailure != actionFailure) {
               actionFailure.addSuppressed(restoreFailure);
            }
         }
         throw actionFailure;
      }

      swapBack.run();
   }

   public static void runWithCleanup(Runnable action, Runnable cleanup) {
      Objects.requireNonNull(action, "action");
      Objects.requireNonNull(cleanup, "cleanup");

      Throwable actionFailure = null;
      try {
         action.run();
      } catch (RuntimeException | Error failure) {
         actionFailure = failure;
         throw failure;
      } finally {
         if (actionFailure == null) {
            cleanup.run();
         } else {
            try {
               cleanup.run();
            } catch (RuntimeException | Error cleanupFailure) {
               if (cleanupFailure != actionFailure) {
                  actionFailure.addSuppressed(cleanupFailure);
               }
            }
         }
      }
   }

}
