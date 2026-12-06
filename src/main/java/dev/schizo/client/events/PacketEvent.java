/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.events;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;

public abstract sealed class PacketEvent
   extends CancellableEvent
   permits PacketEvent.Send,
   PacketEvent.Receive,
   PacketEvent.PostSend {
   private final Packet packet;
   private final Connection connection;

   public Packet getPacket() {
      return this.packet;
   }

   public Connection getConnection() {
      return this.connection;
   }

   public boolean isFrom(Connection expectedConnection) {
      return matchesConnection(this.connection, expectedConnection);
   }

   static boolean matchesConnection(Object eventConnection, Object activeConnection) {
      return eventConnection != null && eventConnection == activeConnection;
   }

   protected PacketEvent(Packet packet) {
      this(packet, null);
   }

   protected PacketEvent(Packet packet, Connection connection) {
      this.packet = packet;
      this.connection = connection;
   }

   public static final class PostSend extends PacketEvent {
      public PostSend(Packet packet) {
         super(packet);
      }

      public PostSend(Packet packet, Connection connection) {
         super(packet, connection);
      }
   }

   public static final class Receive extends PacketEvent {
      public Receive(Packet packet) {
         super(packet);
      }

      public Receive(Packet packet, Connection connection) {
         super(packet, connection);
      }
   }

   public static final class Send extends PacketEvent {
      public Send(Packet packet) {
         super(packet);
      }

      public Send(Packet packet, Connection connection) {
         super(packet, connection);
      }
   }
}
