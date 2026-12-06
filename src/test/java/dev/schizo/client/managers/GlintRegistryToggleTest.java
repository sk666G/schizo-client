package dev.schizo.client.managers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GlintRegistryToggleTest {
   @BeforeAll
   static void bootstrapMinecraftRegistries() {
      SharedConstants.tryDetectVersion();
      Bootstrap.bootStrap();
   }

   @Test
   void togglingGlintMovesItemBetweenExclusiveListsAndCanRemoveIt() {
      GlintRegistry registry = new GlintRegistry();

      assertTrue(registry.toggle(Items.DIAMOND, GlintRegistry.GlintMode.NEVER));
      assertTrue(registry.getItems(GlintRegistry.GlintMode.NEVER).getValue().contains(Items.DIAMOND));
      assertFalse(registry.getItems(GlintRegistry.GlintMode.ALWAYS).getValue().contains(Items.DIAMOND));

      assertTrue(registry.toggle(Items.DIAMOND, GlintRegistry.GlintMode.ALWAYS));
      assertFalse(registry.getItems(GlintRegistry.GlintMode.NEVER).getValue().contains(Items.DIAMOND));
      assertTrue(registry.getItems(GlintRegistry.GlintMode.ALWAYS).getValue().contains(Items.DIAMOND));

      assertFalse(registry.toggle(Items.DIAMOND, GlintRegistry.GlintMode.ALWAYS));
      assertFalse(registry.getItems(GlintRegistry.GlintMode.ALWAYS).getValue().contains(Items.DIAMOND));
   }
}
