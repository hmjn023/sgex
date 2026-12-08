package hmjn023.sgex.module.compat.mekanism;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Registers Mekanism compat client renderers (e.g. {@link MekanicArrowRenderer}). */
public final class MekanismClientHooks {
    private MekanismClientHooks() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(MekanismClientHooks::onRegisterRenderers);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MekanismModule.MEKANIC_PROJECTILE.get(), MekanicArrowRenderer::new);
    }
}
