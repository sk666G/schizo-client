package dev.schizo.client.desync;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DesyncQueueLifecycleTest {
   private static DesyncQueue.Token token(long seq) {
      return new DesyncQueue.Token(seq, "conn", 100, "pin", DesyncQueue.Kind.POSITION);
   }

   @Test void ds09NoCallbackAfterDeadConnection() {
      DesyncQueue q = new DesyncQueue(s -> {});
      q.connect("conn", "pin", 100);
      q.add(token(0));
      q.markDead();
      List<Long> sent = new ArrayList<>();
      assertEquals(0, q.drainIfAlive(t -> sent.add(t.seq())));
      assertTrue(sent.isEmpty());
   }

   @Test void ds10ResyncNeverResendsRejected() {
      DesyncQueue q = new DesyncQueue(s -> {});
      q.connect("conn", "pin", 100);
      q.add(new DesyncQueue.Token(0, "conn", 100, "wrong", DesyncQueue.Kind.POSITION));
      q.resync();
      List<Long> sent = new ArrayList<>();
      assertEquals(0, q.drain(t -> sent.add(t.seq())));
      assertTrue(sent.isEmpty());
   }

   @Test void ds11DrainReusesTokenInstances() {
      DesyncQueue q = new DesyncQueue(s -> {});
      q.connect("conn", "pin", 100);
      List<DesyncQueue.Token> added = new ArrayList<>();
      for (int i = 0; i < 4; i++) {
         DesyncQueue.Token t = token(i);
         added.add(t);
         q.add(t);
      }
      List<DesyncQueue.Token> sent = new ArrayList<>();
      q.drain(sent::add);
      assertEquals(4, sent.size());
      for (int i = 0; i < 4; i++) assertSame(added.get(i), sent.get(i));
   }

   @Test void ds12DeadCleansEveryToken() {
      DesyncQueue q = new DesyncQueue(s -> {});
      q.connect("conn", "pin", 100);
      q.add(token(0));
      q.add(token(1));
      q.markDead();
      assertEquals(DesyncQueue.State.DEAD, q.state());
      assertEquals(0, q.size());
      assertFalse(q.add(token(2)));
   }

   @Test void ds13OneOwnerPerIdentity() {
      DesyncQueue q = new DesyncQueue(s -> {});
      q.connect("conn", "pin", 100);
      q.connect("conn", "pin", 100);
      assertEquals(1, q.refusedCount());
      assertTrue(q.add(token(0)));
   }

   @Test void ds14OverflowLoggedBeforeDrop() {
      List<Integer> sizesAtLog = new ArrayList<>();
      DesyncQueue[] holder = new DesyncQueue[1];
      DesyncQueue q = new DesyncQueue(s -> sizesAtLog.add(holder[0].size()));
      holder[0] = q;
      q.connect("conn", "pin", 100);
      for (int i = 0; i < 130; i++) q.add(token(i));
      assertEquals(2, q.overflowCount());
      assertTrue(sizesAtLog.stream().allMatch(size -> size == DesyncQueue.CAPACITY),
         "log must fire while the queue is still full, before the drop");
   }
}
