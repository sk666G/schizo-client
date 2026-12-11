package dev.schizo.client.desync;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DesyncQueueTest {
   private static DesyncQueue.Token token(long seq, DesyncQueue.Kind kind) {
      return new DesyncQueue.Token(seq, "conn", 100, "pin", kind);
   }

   private static DesyncQueue queue(List<String> log) {
      return new DesyncQueue(log::add);
   }

   @Test void ds01OneTokenPerConnection() {
      List<String> log = new ArrayList<>();
      DesyncQueue q = queue(log);
      q.connect("a", "pin", 100);
      assertFalse(q.acceptsIdentity("b"));
      q.connect("a", "pin", 100);
      assertEquals(1, q.refusedCount());
   }

   @Test void ds02Bounded128WithLoggedOverflow() {
      List<String> log = new ArrayList<>();
      DesyncQueue q = queue(log);
      q.connect("conn", "pin", 100);
      for (int i = 0; i < 129; i++) q.add(token(i, DesyncQueue.Kind.POSITION));
      assertEquals(128, q.size());
      assertEquals(1, q.overflowCount());
      assertTrue(log.stream().anyMatch(s -> s.startsWith("overflow 1")));
   }

   @Test void ds03StaleTagDroppedAtDrain() {
      List<String> log = new ArrayList<>();
      DesyncQueue q = queue(log);
      q.connect("conn", "new-pin", 100);
      assertTrue(q.add(new DesyncQueue.Token(0, "conn", 100, "old-pin", DesyncQueue.Kind.POSITION)));
      assertEquals(0, q.drain(t -> {}));
      assertEquals(1, q.staleCount());
   }

   @Test void ds04StrictFifo() {
      List<String> log = new ArrayList<>();
      DesyncQueue q = queue(log);
      q.connect("conn", "pin", 100);
      for (int i = 0; i < 5; i++) q.add(token(i, DesyncQueue.Kind.POSITION));
      List<Long> sent = new ArrayList<>();
      q.drain(t -> sent.add(t.seq()));
      assertEquals(List.of(0L, 1L, 2L, 3L, 4L), sent);
   }

   @Test void ds05TransactionAlwaysEgressesWhileDeferred() {
      List<String> log = new ArrayList<>();
      DesyncQueue q = queue(log);
      q.connect("conn", "pin", 100);
      q.add(token(0, DesyncQueue.Kind.POSITION));
      q.add(token(1, DesyncQueue.Kind.TRANSACTION));
      q.defer(true);
      List<Long> sent = new ArrayList<>();
      q.drain(t -> sent.add(t.seq()));
      assertEquals(List.of(1L), sent);
      assertEquals(1, q.size());
   }

   @Test void ds06KeepaliveAlwaysEgressesWhileDeferred() {
      List<String> log = new ArrayList<>();
      DesyncQueue q = queue(log);
      q.connect("conn", "pin", 100);
      q.add(token(0, DesyncQueue.Kind.KEEPALIVE));
      q.defer(true);
      List<Long> sent = new ArrayList<>();
      q.drain(t -> sent.add(t.seq()));
      assertEquals(List.of(0L), sent);
   }

   @Test void ds07OffThreadMutationRefused() throws Exception {
      List<String> log = new ArrayList<>();
      DesyncQueue q = queue(log);
      q.connect("conn", "pin", 100);
      boolean[] accepted = {true};
      Thread worker = new Thread(() -> accepted[0] = q.add(token(0, DesyncQueue.Kind.POSITION)));
      worker.start();
      worker.join();
      assertFalse(accepted[0]);
      assertEquals(1, q.refusedCount());
   }

   @Test void ds08ReleaseSendsTruePositionBeforeQueue() {
      List<String> log = new ArrayList<>();
      DesyncQueue q = queue(log);
      q.connect("conn", "pin", 100);
      q.add(token(5, DesyncQueue.Kind.POSITION));
      List<String> order = new ArrayList<>();
      q.release(true, t -> order.add("true:" + t.seq()), t -> order.add("queued:" + t.seq()));
      assertEquals("true:6", order.get(0));
      assertEquals("queued:5", order.get(1));
   }
}
