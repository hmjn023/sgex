package hmjn023.sgex.block.entity;

import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.block.transmuter.FluidTransmuterBlockEntity;
import hmjn023.sgex.registry.SGEXRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class SGEXBlockEntities {
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidTransmuterBlockEntity>>
            FLUID_TRANSMUTER = SGEXRegistries.BLOCK_ENTITY_TYPES.register(
                    "fluid_transmuter",
                    () -> BlockEntityType.Builder.of(
                            FluidTransmuterBlockEntity::new,
                            SGEXBlocks.FLUID_TRANSMUTER.get()
                    ).build(null)
            );

    private SGEXBlockEntities() {
    }

    public static void register() {
        // Loads this class so the block entity type is registered before registry events fire.
    }
}
