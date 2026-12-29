package hmjn023.sgex.menu;

import hmjn023.sgex.block.transmuter.FluidTransmuterMenu;
import hmjn023.sgex.registry.SGEXRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class SGEXMenuTypes {
    public static final DeferredHolder<MenuType<?>, MenuType<FluidTransmuterMenu>> FLUID_TRANSMUTER =
            SGEXRegistries.MENU_TYPES.register("fluid_transmuter", () -> IMenuTypeExtension.create(
                    (containerId, inventory, extraData) -> new FluidTransmuterMenu(
                            containerId,
                            inventory,
                            extraData != null && extraData.isReadable(8) ? extraData.readBlockPos() : BlockPos.ZERO,
                            new SimpleContainerData(FluidTransmuterMenu.DATA_COUNT)
                    )
            ));

    public static final DeferredHolder<MenuType<?>, MenuType<GearWorkbenchMenu>> GEAR_WORKBENCH =
            SGEXRegistries.MENU_TYPES.register("gear_workbench", () -> new MenuType<>(
                    GearWorkbenchMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));

    private SGEXMenuTypes() {
    }

    public static void register() {
        // Loads this class so the menu type is registered before registry events fire.
    }
}
