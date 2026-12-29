package hmjn023.sgex.block.furnace;

import hmjn023.sgex.SGEX;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;

/** Optional Productive Metalworks-compatible replacement for the TiCEX RF furnaces. */
public final class RFFurnaceModule {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SGEX.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SGEX.MODID);

    public static final DeferredBlock<RFFurnaceBlock> SEARED = block("seared_rf_furnace", false);
    public static final DeferredBlock<RFFurnaceBlock> SCORCHED = block("scorched_rf_furnace", false);
    public static final DeferredBlock<RFFurnaceBlock> CREATIVE_SEARED = block("creative_seared_rf_furnace", true);
    public static final DeferredBlock<RFFurnaceBlock> CREATIVE_SCORCHED = block("creative_scorched_rf_furnace", true);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RFFurnaceBlockEntity>> ENTITY =
            BLOCK_ENTITIES.register("rf_furnace", () -> BlockEntityType.Builder.of(
                    RFFurnaceBlockEntity::new, SEARED.get(), SCORCHED.get(), CREATIVE_SEARED.get(), CREATIVE_SCORCHED.get()
            ).build(null));

    private RFFurnaceModule() {
    }

    private static DeferredBlock<RFFurnaceBlock> block(String id, boolean creative) {
        DeferredBlock<RFFurnaceBlock> block = BLOCKS.register(id, () -> new RFFurnaceBlock(creative));
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(RFFurnaceModule::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ENTITY.get(),
                (blockEntity, side) -> blockEntity.energy());
    }
}
