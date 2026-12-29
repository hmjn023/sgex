package hmjn023.sgex.module.compat.productivemetalworks;

import net.minecraft.resources.ResourceLocation;
import hmjn023.sgex.block.furnace.RFFurnaceClientColors;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.fluids.FluidType;

/** Client-only molten fluid texture extensions for the Productive Metalworks module. */
public final class ProductiveMetalworksClientHooks {
    private ProductiveMetalworksClientHooks() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ProductiveMetalworksClientHooks::registerClientExtensions);
        modEventBus.addListener(RFFurnaceClientColors::registerBlocks);
        modEventBus.addListener(RFFurnaceClientColors::registerItems);
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        registerFluid(event, ProductiveMetalworksModule.MOLTEN_RECONSTRUCTION_CORE_TYPE.get(), "reconstruction_core");
        registerFluid(event, ProductiveMetalworksModule.MOLTEN_ASTRAL_TYPE.get(), "astral");
        registerFluid(event, ProductiveMetalworksModule.MOLTEN_ETHERIC_TYPE.get(), "etheric");
        registerFluid(event, ProductiveMetalworksModule.MOLTEN_OD_TYPE.get(), "od");
    }

    private static void registerFluid(RegisterClientExtensionsEvent event, FluidType type, String name) {
        ResourceLocation still = ResourceLocation.fromNamespaceAndPath("sgex", "fluid/molten/" + name + "/still");
        ResourceLocation flowing = ResourceLocation.fromNamespaceAndPath("sgex", "fluid/molten/" + name + "/flowing");
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return still;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return flowing;
            }
        }, type);
    }
}
