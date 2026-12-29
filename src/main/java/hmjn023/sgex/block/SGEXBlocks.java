package hmjn023.sgex.block;

import hmjn023.sgex.block.transmuter.FluidTransmuterBlock;
import hmjn023.sgex.registry.SGEXRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.Map;

public final class SGEXBlocks {
    public static final DeferredBlock<Block> ETHERIC_BLOCK = material("etheric_block");
    public static final DeferredBlock<Block> OD_BLOCK = material("od_block");
    public static final DeferredBlock<Block> ASTRAL_BLOCK = material("astral_block");
    public static final DeferredBlock<GearWorkbenchBlock> GEAR_WORKBENCH =
            SGEXRegistries.BLOCKS.register("gear_workbench", GearWorkbenchBlock::new);
    public static final DeferredBlock<FluidTransmuterBlock> FLUID_TRANSMUTER = SGEXRegistries.BLOCKS.register(
            "fluid_transmuter",
            FluidTransmuterBlock::new
    );

    private static final Map<String, DeferredBlock<Block>> MATERIAL_BLOCKS = Map.of(
            "etheric", ETHERIC_BLOCK,
            "od", OD_BLOCK,
            "astral", ASTRAL_BLOCK
    );

    private SGEXBlocks() {
    }

    private static DeferredBlock<Block> material(String id) {
        return SGEXRegistries.BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of()
                .strength(5.0F, 6.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL)));
    }

    public static DeferredBlock<Block> materialBlock(String material) {
        return MATERIAL_BLOCKS.get(material);
    }

    public static void register() {
        // Loads this class so all block entries are registered before registry events fire.
    }
}
