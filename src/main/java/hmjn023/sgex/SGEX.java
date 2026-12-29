package hmjn023.sgex;

import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.core.SGEXCoreDefinitions;
import hmjn023.sgex.event.SGEXEventHandlers;
import hmjn023.sgex.module.SGEXModuleRegistry;
import hmjn023.sgex.module.compat.irons.GroupBModuleSpecs;
import hmjn023.sgex.module.compat.curios.GauntletDataComponents;
import hmjn023.sgex.module.compat.mekanism.GroupAModuleSpecs;
import hmjn023.sgex.registry.SGEXRegistries;
import hmjn023.sgex.trait.SGEXTraits;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

@Mod(SGEX.MODID)
public final class SGEX {
    public static final String MODID = "sgex";

    public SGEX(IEventBus modEventBus, ModContainer modContainer) {
        SGEXCoreDefinitions.init();
        SGEXRegistries.register(modEventBus);
        GauntletDataComponents.register(modEventBus);
        SGEXTraits.register(modEventBus);
        SGEXConfig.register(modContainer);

        modEventBus.addListener(SGEXEventHandlers::onEntityAttributeModification);
        modEventBus.addListener(SGEXEventHandlers::onRegisterCapabilities);

        NeoForge.EVENT_BUS.addListener(SGEXEventHandlers::onLivingHeal);
        NeoForge.EVENT_BUS.addListener(SGEXEventHandlers::onLivingDamagePre);
        NeoForge.EVENT_BUS.addListener(SGEXEventHandlers::onItemTooltip);
        NeoForge.EVENT_BUS.addListener(hmjn023.sgex.core.ArcaneArmorCore::onItemAttributes);
        NeoForge.EVENT_BUS.addListener(SGEXEventHandlers::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(SGEXEventHandlers::onPlayerTick);

        GroupAModuleSpecs.registerAll();
        GroupBModuleSpecs.registerAll();
        SGEXModuleRegistry.initialize(modEventBus, NeoForge.EVENT_BUS);
        registerClientEvents(modEventBus);
    }

    private static void registerClientEvents(IEventBus modEventBus) {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        try {
            Class<?> clientEvents = Class.forName(
                    "hmjn023.sgex.client.SGEXClientEvents",
                    true,
                    SGEX.class.getClassLoader()
            );
            clientEvents.getMethod("register", IEventBus.class).invoke(null, modEventBus);
        } catch (ReflectiveOperationException | LinkageError exception) {
            throw new IllegalStateException("Could not register SGEX client events", exception);
        }
    }
}
