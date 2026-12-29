package hmjn023.sgex.block.transmuter;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.block.SGEXBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class FluidTransmuterGameTests {
    private FluidTransmuterGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(FluidTransmuterGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fluidTransferPreservesAmountsAndStopsAtFullOutput(GameTestHelper helper) {
        FluidTank source = new FluidTank(1000);
        FluidTank output = new FluidTank(1000);
        source.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE);
        boolean success = FluidTransmuterBlockEntity.transferBatch(
                source, output, new FluidStack(Fluids.WATER, 20), Fluids.LAVA
        );
        helper.assertTrue(success && source.getFluidAmount() == 80 && output.getFluidAmount() == 20,
                "A batch must consume and produce exactly the same amount");
        output.fill(new FluidStack(Fluids.LAVA, 980), FluidAction.EXECUTE);
        boolean blocked = FluidTransmuterBlockEntity.transferBatch(
                source, output, new FluidStack(Fluids.WATER, 20), Fluids.LAVA
        );
        helper.assertTrue(!blocked && source.getFluidAmount() == 80 && output.getFluidAmount() == 1000,
                "A full output must not consume input");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void furnaceFuelBelowIsConsumedAndPersisted(GameTestHelper helper) {
        BlockPos transmuterPos = new BlockPos(1, 2, 1);
        helper.setBlock(transmuterPos.below(), Blocks.FURNACE);
        helper.setBlock(transmuterPos, SGEXBlocks.FLUID_TRANSMUTER.get());
        var level = helper.getLevel();
        BlockPos worldPos = helper.absolutePos(transmuterPos);
        if (!(level.getBlockEntity(worldPos) instanceof FluidTransmuterBlockEntity transmuter)
                || !(level.getBlockEntity(worldPos.below()) instanceof AbstractFurnaceBlockEntity furnace)) {
            helper.fail("Expected transmuter and furnace block entities");
            return;
        }
        furnace.setItem(1, new ItemStack(Items.COAL, 2));
        helper.assertTrue(transmuter.acquireFuel(), "Fuel from the lower furnace should be acquired");
        helper.assertTrue(furnace.getItem(1).getCount() == 1, "Exactly one fuel item must be consumed");
        helper.assertTrue(transmuter.getUpdateTag(level.registryAccess()).getInt("FuelCycles") == 400,
                "Coal burn time divided by four must be saved as fuel cycles");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fluidFuelDataMapLoadsAndTagsRestrictSources(GameTestHelper helper) {
        TransmuterFuelData lava = BuiltInRegistries.FLUID.wrapAsHolder(Fluids.LAVA).getData(TransmuterFuelData.TYPE);
        helper.assertTrue(lava != null && lava.amount() == 50 && lava.duration() == 100
                        && lava.temperature() == 1000 && lava.rate() == 10,
                "The lava fuel data map must load its amount, duration, temperature and rate");
        helper.assertTrue(Blocks.FURNACE.defaultBlockState().is(FluidTransmuterBlockEntity.FUEL_SOURCES),
                "A furnace should be an allowed heater");
        helper.assertTrue(!Blocks.FURNACE.defaultBlockState().is(FluidTransmuterBlockEntity.INPUT_TANKS),
                "An unrelated furnace must not be an allowed adjacent input tank");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void neighborAmountsAndFuelValuesUseFullIntRange(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SimpleContainerData data = new SimpleContainerData(FluidTransmuterMenu.DATA_COUNT);
        int offset = FluidTransmuterBlockEntity.DATA_NEIGHBOR_BASE;
        data.set(offset, 42);
        data.set(offset + 1, 100_000 & 0xFFFF);
        data.set(offset + 2, 100_000 >>> 16);
        data.set(offset + 3, 1_000_000 & 0xFFFF);
        data.set(offset + 4, 1_000_000 >>> 16);
        int fuel = FluidTransmuterBlockEntity.DATA_FUEL_BASE;
        data.set(fuel, 200_000 & 0xFFFF);
        data.set(fuel + 1, 200_000 >>> 16);
        FluidTransmuterMenu menu = new FluidTransmuterMenu(0, player.getInventory(), BlockPos.ZERO, data);
        helper.assertTrue(menu.neighborFluidId(0) == 42 && menu.neighborAmount(0) == 100_000
                        && menu.neighborCapacity(0) == 1_000_000 && menu.fuelCycles() == 200_000,
                "Large tank amounts and fuel cycles must survive menu word encoding");
        helper.succeed();
    }
}
