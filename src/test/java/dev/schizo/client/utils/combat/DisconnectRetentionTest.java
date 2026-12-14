/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.utils.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class DisconnectRetentionTest {
   private static final long RETENTION_NANOS = TimeUnit.SECONDS.toNanos(120);

   @Test
   void retainsCountsUntilStrictlyAfterTheExistingTwoMinuteBoundary() {
      long start = 1_000_000L;
      assertFalse(TotemPopTracker.DisconnectRetention.expired(start, start));
      assertFalse(TotemPopTracker.DisconnectRetention.expired(start, start + RETENTION_NANOS - 1));
      assertFalse(TotemPopTracker.DisconnectRetention.expired(start, start + RETENTION_NANOS));
      assertTrue(TotemPopTracker.DisconnectRetention.expired(start, start + RETENTION_NANOS + 1));
   }

   @Test
   void negativeMonotonicOriginDoesNotChangeTheRetentionWindow() {
      long start = -RETENTION_NANOS - 10;
      assertFalse(TotemPopTracker.DisconnectRetention.expired(start, start + RETENTION_NANOS));
      assertTrue(TotemPopTracker.DisconnectRetention.expired(start, start + RETENTION_NANOS + 1));
   }

   @Test
   void signedNanoTimeWrapDoesNotExpireCountsEarly() {
      long start = Long.MAX_VALUE - RETENTION_NANOS / 2;
      long boundary = start + RETENTION_NANOS;
      assertTrue(boundary < 0);
      assertFalse(TotemPopTracker.DisconnectRetention.expired(start, boundary));
      assertTrue(TotemPopTracker.DisconnectRetention.expired(start, boundary + 1));
   }
}
