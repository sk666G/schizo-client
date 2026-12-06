package dev.schizo.client.managers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.schizo.client.ClientAccess;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.util.List;

class HoleManagerSessionTest {
   @Test
   void replacingSessionClearsPublishedHolesAndInHoleState() throws Exception {
      HoleManager manager = new HoleManager();
      try {
         Field holesField = HoleManager.class.getDeclaredField("holes");
         Field inHoleField = HoleManager.class.getDeclaredField("inHole");
         holesField.setAccessible(true);
         inHoleField.setAccessible(true);

         holesField.set(manager, null);
         inHoleField.setBoolean(manager, true);

         manager.beginSessionScan(null, null, BlockPos.ZERO);

         assertEquals(List.of(), manager.getHoles());
         assertFalse(manager.isInHole());
      } finally {
         ClientAccess.eventBus.unsubscribe(manager);
      }
   }
}
