package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.block.furnace.RFFurnaceBlockEntity;
import hmjn023.sgex.block.furnace.RFFurnaceModule;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class RFFurnaceGameTests {
    private RFFurnaceGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(RFFurnaceGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void rfFurnaceLootMatchesOptionalModule(GameTestHelper helper) {
        var level = helper.getLevel();
        boolean loaded = ModList.get().isLoaded("productivemetalworks");
        for (String path : java.util.List.of("seared_rf_furnace", "scorched_rf_furnace",
                "creative_seared_rf_furnace", "creative_scorched_rf_furnace")) {
            var blockId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
            var lootId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "blocks/" + path);
            var lootKey = net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.LOOT_TABLE, lootId);
            var loot = level.getServer().reloadableRegistries().getLootTable(lootKey);
            if (!loaded) {
                helper.assertTrue(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(blockId),
                        "Optional RF furnace item should not register without Productive Metalworks: " + path);
                helper.assertTrue(loot == net.minecraft.world.level.storage.loot.LootTable.EMPTY,
                        "RF furnace loot should be disabled without Productive Metalworks: " + path);
                continue;
            }
            var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(blockId)
                    .orElseThrow(() -> new IllegalStateException("Missing RF furnace " + blockId));
            BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
            var drops = net.minecraft.world.level.block.Block.getDrops(block.defaultBlockState(), level, pos, null);
            helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(block.asItem())),
                    "RF furnace must drop its own item when Productive Metalworks is loaded: " + path);
        }
        helper.succeed();
    }

    /** Builds an actual PMW foundry and melts an SGEX item using only the RF furnace. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void rfFurnacePowersActualFoundry(GameTestHelper helper) throws Exception {
        if (!ModList.get().isLoaded("productivemetalworks")) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var registry = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var brick = registry.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                "productivemetalworks", "black_fire_bricks"));
        var coil = registry.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                "productivemetalworks", "powered_heating_coil"));
        var controllerBlock = registry.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                "productivemetalworks", "black_foundry_controller"));
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                boolean edge = x == 0 || x == 4 || z == 0 || z == 4;
                BlockState bottom = edge ? brick.defaultBlockState() : coil.defaultBlockState();
                if (x == 2 && z == 2) {
                    bottom = RFFurnaceModule.SEARED.get().defaultBlockState();
                }
                level.setBlock(helper.absolutePos(new BlockPos(x, 1, z)), bottom, 3);
                if (edge && !(x == 2 && z == 0)) {
                    level.setBlock(helper.absolutePos(new BlockPos(x, 2, z)), brick.defaultBlockState(), 3);
                }
            }
        }
        BlockPos controllerPos = helper.absolutePos(new BlockPos(2, 2, 0));
        level.setBlock(controllerPos, controllerBlock.defaultBlockState().setValue(
                net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
                net.minecraft.core.Direction.NORTH), 3);
        Object controller = level.getBlockEntity(controllerPos);
        helper.assertTrue(controller != null, "PMW controller block entity must exist");
        Object data = controllerBlock.getClass().getMethod("detectMultiblock", net.minecraft.world.level.Level.class,
                BlockPos.class).invoke(null, level, controllerPos);
        helper.assertTrue(data != null, "PMW must recognise the actual foundry structure");
        controller.getClass().getMethod("setMultiBlockData", data.getClass()).invoke(controller, data);
        Object coilType = controller.getClass().getMethod("getCoilType").invoke(controller);
        helper.assertTrue("ENERGY".equals(coilType.toString()), "RF furnace must activate PMW energy melting");
        BlockPos furnacePos = helper.absolutePos(new BlockPos(2, 1, 2));
        var energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, furnacePos, null);
        helper.assertTrue(energy != null && energy.receiveEnergy(100_000, false) > 0,
                "RF furnace must accept energy from a connected source");
        var furnace = (RFFurnaceBlockEntity) level.getBlockEntity(furnacePos);
        RFFurnaceBlockEntity.serverTick(level, furnacePos, level.getBlockState(furnacePos), furnace);
        var items = (net.neoforged.neoforge.items.IItemHandler) controller.getClass()
                .getMethod("getItemHandler").invoke(controller);
        var leftover = items.insertItem(0, new net.minecraft.world.item.ItemStack(
                hmjn023.sgex.item.SGEXItems.RECONSTRUCTION_CORE.get()), false);
        helper.assertTrue(leftover.isEmpty(), "Foundry must accept the reconstruction core to melt");
        // PMW uses the 1000 mB result amount as its initial melting ticker.
        // The RF furnace burns 1000 FE each tick, so keep feeding it during the melt.
        helper.runAfterDelay(40, () -> energy.receiveEnergy(100_000, false));
        helper.runAfterDelay(80, () -> energy.receiveEnergy(100_000, false));
        helper.runAfterDelay(140, () -> {
            try {
                var fluids = (net.neoforged.neoforge.fluids.capability.IFluidHandler) controller.getClass()
                        .getMethod("getFluidHandler").invoke(controller);
                var expected = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        "sgex", "molten_reconstruction_core");
                boolean found = false;
                for (int index = 0; index < fluids.getTanks(); index++) {
                    var stack = fluids.getFluidInTank(index);
                    if (!stack.isEmpty() && expected.equals(
                            net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(stack.getFluid()))
                            && stack.getAmount() >= 1_000) {
                        found = true;
                    }
                }
                helper.assertTrue(found, "Powered RF furnace must melt the core into 1,000 mB reconstruction fluid");
                helper.succeed();
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Failed to inspect Productive Metalworks foundry", exception);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void rfFurnaceUsesInputRateAndCreativeHeat(GameTestHelper helper) {
        if (!ModList.get().isLoaded("productivemetalworks")) {
            helper.succeed();
            return;
        }
        helper.assertTrue(RFFurnaceBlockEntity.temperatureForStage(6, false, java.util.List.of("5|1234")) == 902,
                "Disabled TiCEX overrides must preserve the default fuel temperature");
        helper.assertTrue(RFFurnaceBlockEntity.temperatureForStage(6, true, java.util.List.of("5|1234")) == 1234,
                "TiCEX fuel index overrides must address the corresponding furnace stage");
        helper.assertTrue(RFFurnaceBlockEntity.speedForStage(6, true, java.util.List.of("5|125")) == 12.5F,
                "TiCEX speed rate overrides must be divided by ten");
        helper.assertTrue(RFFurnaceBlockEntity.temperatureForStage(6, true, java.util.List.of("5|invalid")) == 902,
                "Malformed furnace overrides must fall back to the default temperature");
        BlockPos normalPos = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos creativePos = helper.absolutePos(new BlockPos(2, 2, 1));
        var level = helper.getLevel();
        BlockState normal = RFFurnaceModule.SEARED.get().defaultBlockState();
        BlockState creative = RFFurnaceModule.CREATIVE_SCORCHED.get().defaultBlockState();
        level.setBlock(normalPos, normal, 3);
        level.setBlock(creativePos, creative, 3);
        var energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, normalPos, null);
        helper.assertTrue(energy != null, "RF furnace must expose an FE input capability");
        int initial = energy.receiveEnergy(10_000, false);
        helper.assertTrue(initial == 10_000, "RF furnace should accept the requested FE rate");
        helper.assertTrue(energy.receiveEnergy(5_000, true) == 5_000 && energy.getEnergyStored() == 10_000,
                "A simulated FE transfer must not mutate stored energy or the measured input rate");
        helper.assertTrue(energy.receiveEnergy(5_000, false) == 5_000 && energy.getEnergyStored() == 15_000,
                "Multiple FE inputs must accumulate without discarding previously received energy");
        RFFurnaceBlockEntity normalEntity = (RFFurnaceBlockEntity) level.getBlockEntity(normalPos);
        RFFurnaceBlockEntity creativeEntity = (RFFurnaceBlockEntity) level.getBlockEntity(creativePos);
        RFFurnaceBlockEntity.serverTick(level, normalPos, normal, normalEntity);
        RFFurnaceBlockEntity.serverTick(level, creativePos, creative, creativeEntity);
        helper.assertTrue(normalEntity.heatStage() == RFFurnaceBlockEntity.stageForRate(15_000),
                "Heat stage must use the accumulated actual FE input rate, excluding simulation");
        helper.assertTrue(RFFurnaceBlockEntity.fuelColorForStage(1) == 0xFF000000
                        && RFFurnaceBlockEntity.fuelColorForStage(20) == 0xFFE4E4E4,
                "Fuel tint must use the original TiCEX grayscale endpoints");
        helper.assertTrue(normalEntity.getUpdateTag(level.registryAccess()).getInt("heatStage")
                        == normalEntity.heatStage(),
                "Heat stage must be included in the client block-entity update");
        helper.assertTrue(energy.getEnergyStored() == 14_000, "RF furnace must consume at most 1,000 FE/t");
        int remainingCapacity = energy.getMaxEnergyStored() - energy.getEnergyStored();
        helper.assertTrue(energy.receiveEnergy(Integer.MAX_VALUE, false) == remainingCapacity,
                "FE input must report only the remaining capacity as accepted");
        helper.assertTrue(energy.getEnergyStored() == energy.getMaxEnergyStored()
                        && energy.receiveEnergy(1, false) == 0,
                "A full RF furnace must reject additional energy without discarding its contents");
        helper.assertTrue(creativeEntity.heatStage() == 20 && creativeEntity.temperature() == 10_000,
                "Creative furnace must supply the maximum heat without power");
        helper.succeed();
    }
}
