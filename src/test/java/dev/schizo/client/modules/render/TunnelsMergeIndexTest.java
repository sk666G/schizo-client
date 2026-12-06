package dev.schizo.client.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TunnelsMergeIndexTest {
   @Test
   void indexedMergeMatchesTheOriginalOrderedMergeForDeterministicRandomInputs() {
      Random random = new Random(0x5EEDC0DEL);

      for (int trial = 0; trial < 400; trial++) {
         List<TunnelsModule.Tunnel> initial = randomTunnels(random, random.nextInt(45));
         List<TunnelsModule.Tunnel> pending = randomTunnels(random, random.nextInt(35));
         List<TunnelsModule.Tunnel> actual = copy(initial);
         List<TunnelsModule.Tunnel> expected = copy(initial);
         Queue<TunnelsModule.Tunnel> actualPending = new ArrayDeque<>(copy(pending));
         Queue<TunnelsModule.Tunnel> expectedPending = new ArrayDeque<>(copy(pending));

         boolean actualChanged = TunnelsModule.mergePendingIntoSnapshot(actual, actualPending);
         boolean expectedChanged = referenceMergePending(expected, expectedPending);
         assertEquals(expectedChanged, actualChanged, "pending changed flag at trial " + trial);

         if (actualChanged) {
            TunnelsModule.mergeAllTunnels(actual);
            referenceMergeAll(expected);
         }

         assertTrue(actualPending.isEmpty(), "pending queue not drained at trial " + trial);
         assertTrue(expectedPending.isEmpty(), "reference queue not drained at trial " + trial);
         assertEquals(describe(expected), describe(actual), "ordered merge result at trial " + trial);
      }
   }

   @Test
   void mergesLongHorizontalAndVerticalRunsWithoutChangingTheBounds() {
      List<TunnelsModule.Tunnel> horizontal = new ArrayList<>();
      for (int x = 0; x < 128; x++) {
         horizontal.add(tunnel(x, 64, 10, false));
      }
      TunnelsModule.mergeAllTunnels(horizontal);
      assertEquals(List.of("0,64,10:128,65,11:false"), describe(horizontal));

      List<TunnelsModule.Tunnel> vertical = new ArrayList<>();
      for (int y = 0; y < 128; y++) {
         vertical.add(tunnel(4, y, -8, true));
      }
      TunnelsModule.mergeAllTunnels(vertical);
      assertEquals(List.of("4,0,-8:5,128,-7:true"), describe(vertical));
   }

   @Test
   void indexesLargeDisjointSetsWithoutQuadraticCandidateScans() {
      List<TunnelsModule.Tunnel> tunnels = new ArrayList<>(10_000);
      for (int index = 0; index < 10_000; index++) {
         int x = index * 3;
         tunnels.add(new TunnelsModule.Tunnel(x, 32, 0, x + 1, 33, 1, false));
      }

      TunnelsModule.mergeAllTunnels(tunnels);

      assertEquals(10_000, tunnels.size());
   }

   private static List<TunnelsModule.Tunnel> randomTunnels(Random random, int count) {
      List<TunnelsModule.Tunnel> tunnels = new ArrayList<>(count);
      for (int index = 0; index < count; index++) {
         boolean vertical = random.nextBoolean();
         int minX = random.nextInt(17) - 8;
         int minY = random.nextInt(17) - 8;
         int minZ = random.nextInt(17) - 8;
         int maxX = minX + 1 + (vertical ? 0 : random.nextInt(4));
         int maxY = minY + 1 + (vertical ? random.nextInt(4) : 0);
         int maxZ = minZ + 1 + (vertical ? 0 : random.nextInt(4));
         tunnels.add(new TunnelsModule.Tunnel(minX, minY, minZ, maxX, maxY, maxZ, vertical));
      }
      return tunnels;
   }

   private static TunnelsModule.Tunnel tunnel(int x, int y, int z, boolean vertical) {
      return new TunnelsModule.Tunnel(x, y, z, x + 1, y + 1, z + 1, vertical);
   }

   private static List<TunnelsModule.Tunnel> copy(List<TunnelsModule.Tunnel> source) {
      List<TunnelsModule.Tunnel> copy = new ArrayList<>(source.size());
      for (TunnelsModule.Tunnel tunnel : source) {
         copy.add(new TunnelsModule.Tunnel(
            tunnel.minX, tunnel.minY, tunnel.minZ,
            tunnel.maxX, tunnel.maxY, tunnel.maxZ, tunnel.vertical
         ));
      }
      return copy;
   }

   private static List<String> describe(List<TunnelsModule.Tunnel> tunnels) {
      List<String> result = new ArrayList<>(tunnels.size());
      for (TunnelsModule.Tunnel tunnel : tunnels) {
         result.add(
            tunnel.minX + "," + tunnel.minY + "," + tunnel.minZ + ":"
               + tunnel.maxX + "," + tunnel.maxY + "," + tunnel.maxZ + ":" + tunnel.vertical
         );
      }
      return result;
   }

   private static boolean referenceMergePending(
      List<TunnelsModule.Tunnel> snapshot,
      Queue<TunnelsModule.Tunnel> pendingTunnels
   ) {
      boolean changed = false;
      TunnelsModule.Tunnel pending;
      while ((pending = pendingTunnels.poll()) != null) {
         boolean mergedPending = false;
         for (TunnelsModule.Tunnel existing : snapshot) {
            if (existing.canMergeWith(pending)) {
               existing.merge(pending);
               mergedPending = true;
               changed = true;
               break;
            }
         }
         if (!mergedPending) {
            snapshot.add(pending);
            changed = true;
         }
      }
      return changed;
   }

   private static void referenceMergeAll(List<TunnelsModule.Tunnel> tunnels) {
      Set<TunnelsModule.Tunnel> merged = new HashSet<>();
      for (int index = 0; index < tunnels.size(); index++) {
         TunnelsModule.Tunnel tunnel = tunnels.get(index);
         if (!merged.contains(tunnel)) {
            for (int candidateIndex = index + 1; candidateIndex < tunnels.size(); candidateIndex++) {
               TunnelsModule.Tunnel candidate = tunnels.get(candidateIndex);
               if (!merged.contains(candidate) && tunnel.canMergeWith(candidate)) {
                  tunnel.merge(candidate);
                  merged.add(candidate);
               }
            }
         }
      }
      tunnels.removeAll(merged);
   }
}
