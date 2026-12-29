package hmjn023.sgex.module.compat.productivemetalworks;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Set;

/** Optional Productive Metalworks recipe IDs, kept free of PMW API linkage. */
public final class ProductiveMetalworksModule implements SGEXModule {
    private static final Logger LOGGER = LoggerFactory.getLogger(SGEX.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SGEX.MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, SGEX.MODID);
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(
            NeoForgeRegistries.Keys.FLUID_TYPES,
            SGEX.MODID
    );

    public static final DeferredHolder<FluidType, FluidType> MOLTEN_RECONSTRUCTION_CORE_TYPE =
            fluidType("molten_reconstruction_core", 1_273);
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_ASTRAL_TYPE = fluidType("molten_astral", 1_773);
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_ETHERIC_TYPE = fluidType("molten_etheric", 2_773);
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_OD_TYPE = fluidType("molten_od", 2_773);

    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_RECONSTRUCTION_CORE_FLOWING =
            flowing("molten_reconstruction_core_flowing", MOLTEN_RECONSTRUCTION_CORE_TYPE,
                    "molten_reconstruction_core", "molten_reconstruction_core_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_RECONSTRUCTION_CORE =
            source("molten_reconstruction_core", MOLTEN_RECONSTRUCTION_CORE_TYPE,
                    "molten_reconstruction_core", "molten_reconstruction_core_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_ASTRAL_FLOWING =
            flowing("molten_astral_flowing", MOLTEN_ASTRAL_TYPE, "molten_astral", "molten_astral_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_ASTRAL =
            source("molten_astral", MOLTEN_ASTRAL_TYPE, "molten_astral", "molten_astral_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_ETHERIC_FLOWING =
            flowing("molten_etheric_flowing", MOLTEN_ETHERIC_TYPE, "molten_etheric", "molten_etheric_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_ETHERIC =
            source("molten_etheric", MOLTEN_ETHERIC_TYPE, "molten_etheric", "molten_etheric_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_OD_FLOWING =
            flowing("molten_od_flowing", MOLTEN_OD_TYPE, "molten_od", "molten_od_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_OD =
            source("molten_od", MOLTEN_OD_TYPE, "molten_od", "molten_od_flowing");

    public static final DeferredHolder<Item, Item> MOLTEN_RECONSTRUCTION_CORE_BUCKET =
            bucket("molten_reconstruction_core_bucket", MOLTEN_RECONSTRUCTION_CORE);
    public static final DeferredHolder<Item, Item> MOLTEN_ASTRAL_BUCKET = bucket("molten_astral_bucket", MOLTEN_ASTRAL);
    public static final DeferredHolder<Item, Item> MOLTEN_ETHERIC_BUCKET =
            bucket("molten_etheric_bucket", MOLTEN_ETHERIC);
    public static final DeferredHolder<Item, Item> MOLTEN_OD_BUCKET = bucket("molten_od_bucket", MOLTEN_OD);
    public static final DeferredHolder<Block, LiquidBlock> MOLTEN_RECONSTRUCTION_CORE_BLOCK =
            fluidBlock("molten_reconstruction_core", MOLTEN_RECONSTRUCTION_CORE);
    public static final DeferredHolder<Block, LiquidBlock> MOLTEN_ASTRAL_BLOCK =
            fluidBlock("molten_astral", MOLTEN_ASTRAL);
    public static final DeferredHolder<Block, LiquidBlock> MOLTEN_ETHERIC_BLOCK =
            fluidBlock("molten_etheric", MOLTEN_ETHERIC);
    public static final DeferredHolder<Block, LiquidBlock> MOLTEN_OD_BLOCK = fluidBlock("molten_od", MOLTEN_OD);

    public static final SGEXModuleRegistry.ModuleSpec SPEC = new SGEXModuleRegistry.ModuleSpec(
            "productivemetalworks", Set.of("productivemetalworks"), null,
            ProductiveMetalworksModule.class.getName()
    );
    public static final List<ResourceLocation> RECIPE_TYPES = List.of(
            ResourceLocation.fromNamespaceAndPath("productivemetalworks", "fluid_alloying"),
            ResourceLocation.fromNamespaceAndPath("productivemetalworks", "item_casting"),
            ResourceLocation.fromNamespaceAndPath("productivemetalworks", "block_casting"),
            ResourceLocation.fromNamespaceAndPath("productivemetalworks", "item_melting")
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        hmjn023.sgex.block.furnace.RFFurnaceModule.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCKS.register(modEventBus);
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
    }

    @Override
    public void initializeClient(IEventBus modEventBus) {
        try {
            Class<?> hook = Class.forName(
                    "hmjn023.sgex.module.compat.productivemetalworks.ProductiveMetalworksClientHooks",
                    true,
                    ProductiveMetalworksModule.class.getClassLoader()
            );
            hook.getMethod("register", IEventBus.class).invoke(null, modEventBus);
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.error("Failed to initialize optional Productive Metalworks client hooks", exception);
        }
    }

    private static DeferredHolder<FluidType, FluidType> fluidType(String id, int temperature) {
        return FLUID_TYPES.register(id, () -> new FluidType(FluidType.Properties.create()
                .density(3_000)
                .viscosity(6_000)
                .temperature(temperature)));
    }

    private static DeferredHolder<Fluid, BaseFlowingFluid> flowing(
            String id,
            DeferredHolder<FluidType, FluidType> type,
            String sourceId,
            String flowingId
    ) {
        return FLUIDS.register(id, () -> new BaseFlowingFluid.Flowing(properties(type, sourceId, flowingId)));
    }

    private static DeferredHolder<Fluid, BaseFlowingFluid> source(
            String id,
            DeferredHolder<FluidType, FluidType> type,
            String sourceId,
            String flowingId
    ) {
        return FLUIDS.register(id, () -> new BaseFlowingFluid.Source(properties(type, sourceId, flowingId)));
    }

    private static BaseFlowingFluid.Properties properties(
            DeferredHolder<FluidType, FluidType> type,
            String sourceId,
            String flowingId
    ) {
        return new BaseFlowingFluid.Properties(
                type,
                () -> fluid(sourceId),
                () -> fluid(flowingId)
        ).bucket(() -> bucketItem(sourceId + "_bucket"))
                .block(() -> block(sourceId));
    }

    private static Fluid fluid(String path) {
        return FLUIDS.getEntries().stream()
                .filter(entry -> entry.getId().getPath().equals(path))
                .findFirst()
                .orElseThrow()
                .get();
    }

    private static Item bucketItem(String path) {
        return ITEMS.getEntries().stream()
                .filter(entry -> entry.getId().getPath().equals(path))
                .findFirst()
                .orElseThrow()
                .get();
    }

    private static LiquidBlock block(String path) {
        return (LiquidBlock) BLOCKS.getEntries().stream()
                .filter(entry -> entry.getId().getPath().equals(path))
                .findFirst()
                .orElseThrow()
                .get();
    }

    private static DeferredHolder<Block, LiquidBlock> fluidBlock(
            String id,
            DeferredHolder<Fluid, BaseFlowingFluid> fluid
    ) {
        return BLOCKS.register(id, () -> new LiquidBlock(fluid.get(), BlockBehaviour.Properties.of()
                .noCollission()
                .strength(100.0F)
                .noLootTable()));
    }

    private static DeferredHolder<Item, Item> bucket(
            String id,
            DeferredHolder<Fluid, BaseFlowingFluid> fluid
    ) {
        return ITEMS.register(id, () -> new BucketItem(fluid.get(), new Item.Properties()
                .craftRemainder(Items.BUCKET)
                .stacksTo(1)));
    }
}
