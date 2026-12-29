package hmjn023.sgex.module.compat.tacz;

import com.tacz.guns.api.TimelessAPI;
import hmjn023.sgex.SGEX;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

final class TaCZClientHooks {
    private TaCZClientHooks() {}

    static void onClientSetup(FMLClientSetupEvent event) {
        // The inherited TaCZ renderer needs a custom item model. Keep the icon for empty recipe previews.
        event.enqueueWork(() -> ItemProperties.register(TaCZModule.BLITZ_GUN.get(),
                ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "has_gun_display"),
                (stack, level, entity, seed) -> TimelessAPI.getGunDisplay(stack).isPresent() ? 1.0F : 0.0F));
    }
}
