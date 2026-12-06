package dev.schizo.client.utils.combat;

final class TotemPopSessionPolicy {
   private TotemPopSessionPolicy() {
   }

   static boolean isCurrentSession(
      long currentGeneration,
      long expectedGeneration,
      Object packetConnection,
      Object activeConnection
   ) {
      return currentGeneration == expectedGeneration
         && packetConnection != null
         && packetConnection == activeConnection;
   }
}
