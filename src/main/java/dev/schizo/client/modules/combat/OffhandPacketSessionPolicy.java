package dev.schizo.client.modules.combat;

final class OffhandPacketSessionPolicy {
   private OffhandPacketSessionPolicy() {
   }

   static boolean isCurrentSession(
      boolean moduleEnabled,
      long currentGeneration,
      long expectedGeneration,
      Object packetConnection,
      Object activeConnection
   ) {
      return moduleEnabled
         && currentGeneration == expectedGeneration
         && packetConnection != null
         && packetConnection == activeConnection;
   }
}
