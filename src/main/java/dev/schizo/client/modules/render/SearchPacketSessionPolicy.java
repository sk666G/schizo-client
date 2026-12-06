package dev.schizo.client.modules.render;

final class SearchPacketSessionPolicy {
   private SearchPacketSessionPolicy() {
   }

   static boolean shouldResetForRespawn(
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
