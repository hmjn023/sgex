package hmjn023.sgex.block.transmuter;

import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.menu.SGEXMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.SlotItemHandler;

public class FluidTransmuterMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = FluidTransmuterBlockEntity.DATA_COUNT;
    public static final Direction[] NEIGHBOR_TANKS = {
            Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private final BlockPos blockPos;
    private final ContainerData data;
    private final BlockEntity initialFuelEntity;

    public FluidTransmuterMenu(int containerId, Inventory inventory, BlockPos blockPos, ContainerData data) {
        super(SGEXMenuTypes.FLUID_TRANSMUTER.get(), containerId);
        this.blockPos = blockPos;
        this.data = data;
        this.initialFuelEntity = inventory.player.level().getBlockEntity(blockPos.below());
        addPlayerInventory(inventory);
        addFuelSlot(inventory.player, blockPos);
        addDataSlots(data);
    }

    public static FluidTransmuterMenu client(int containerId, Inventory inventory, BlockPos blockPos) {
        return new FluidTransmuterMenu(containerId, inventory, blockPos, new SimpleContainerData(DATA_COUNT));
    }

    public BlockPos blockPos() {
        return blockPos;
    }

    public int inputAmount() {
        return data.get(2);
    }

    public int outputAmount() {
        return data.get(3);
    }

    public int energyStored() {
        return (data.get(5) & 0xFFFF) << 16 | data.get(4) & 0xFFFF;
    }

    public int energyCapacity() {
        return (data.get(7) & 0xFFFF) << 16 | data.get(6) & 0xFFFF;
    }

    public int inputFluidId() {
        return data.get(0);
    }

    public int outputFluidId() {
        return data.get(1);
    }

    public boolean isRunning() {
        return data.get(8) != 0;
    }

    public int neighborFluidId(int index) {
        return validNeighbor(index) ? data.get(neighborOffset(index)) : -1;
    }

    public int neighborAmount(int index) {
        return validNeighbor(index) ? intFromWords(neighborOffset(index) + 1) : 0;
    }

    public int neighborCapacity(int index) {
        return validNeighbor(index) ? intFromWords(neighborOffset(index) + 3) : 0;
    }

    public int fuelCycles() {
        return intFromWords(FluidTransmuterBlockEntity.DATA_FUEL_BASE);
    }

    public int fuelTemperature() {
        return intFromWords(FluidTransmuterBlockEntity.DATA_FUEL_BASE + 2);
    }

    public int fuelRate() {
        return intFromWords(FluidTransmuterBlockEntity.DATA_FUEL_BASE + 4);
    }

    private int intFromWords(int offset) {
        return (data.get(offset + 1) & 0xFFFF) << 16 | data.get(offset) & 0xFFFF;
    }

    private static boolean validNeighbor(int index) {
        return index >= 0 && index < NEIGHBOR_TANKS.length;
    }

    private static int neighborOffset(int index) {
        return FluidTransmuterBlockEntity.DATA_NEIGHBOR_BASE
                + FluidTransmuterBlockEntity.DATA_FIELDS_PER_NEIGHBOR * index;
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId >= 2 + NEIGHBOR_TANKS.length || !stillValid(player)) {
            return false;
        }
        if (player.level().isClientSide) {
            return true;
        }
        if (!(player.level().getBlockEntity(blockPos) instanceof FluidTransmuterBlockEntity blockEntity)) {
            return false;
        }

        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            return false;
        }
        ItemStack oneContainer = carried.copyWithCount(1);
        IFluidHandler tank = buttonId < 2
                ? blockEntity.tankInteractionHandler(buttonId == 0)
                : blockEntity.adjacentTank(NEIGHBOR_TANKS[buttonId - 2]);
        if (tank == null) {
            return false;
        }
        FluidActionResult result = FluidUtil.tryEmptyContainer(
                oneContainer,
                tank,
                Integer.MAX_VALUE,
                player,
                true
        );
        if (!result.isSuccess()) {
            result = FluidUtil.tryFillContainer(oneContainer, tank, Integer.MAX_VALUE, player, true);
        }
        if (!result.isSuccess()) {
            return false;
        }

        if (!player.getAbilities().instabuild) {
            ItemStack resultContainer = result.getResult();
            if (carried.getCount() == 1) {
                setCarried(resultContainer);
            } else {
                if (!resultContainer.isEmpty()) {
                    ItemStack overflow = resultContainer.copy();
                    player.getInventory().add(overflow);
                    if (!overflow.isEmpty() && player.drop(overflow, false) == null) {
                        ItemEntity fallback = new ItemEntity(
                                player.level(),
                                player.getX(),
                                player.getY(),
                                player.getZ(),
                                overflow
                        );
                        fallback.setNoPickUpDelay();
                        player.level().addFreshEntity(fallback);
                    }
                }
                carried.shrink(1);
                setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
            }
        }
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return (initialFuelEntity == null || !initialFuelEntity.isRemoved()
                && player.level().getBlockEntity(blockPos.below()) == initialFuelEntity)
                && stillValid(
                ContainerLevelAccess.create(player.level(), blockPos),
                player,
                SGEXBlocks.FLUID_TRANSMUTER.get()
        );
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
    }

    private void addFuelSlot(Player player, BlockPos transmuterPos) {
        BlockPos heater = transmuterPos.below();
        var level = player.level();
        var heaterEntity = level.getBlockEntity(heater);
        boolean validHeater = level.getBlockState(heater).is(FluidTransmuterBlockEntity.FUEL_SOURCES);
        boolean hasContainer = validHeater
                && heaterEntity instanceof Container container && container.getContainerSize() > 0;
        if (validHeater && !hasContainer) {
            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, heater, null);
            if (handler instanceof IItemHandlerModifiable modifiable && handler.getSlots() > 0) {
                addSlot(new SlotItemHandler(modifiable, 0, 152, 48) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return level.getBlockEntity(heater) == heaterEntity
                                && (heaterEntity == null || !heaterEntity.isRemoved())
                                && level.getBlockState(heater).is(FluidTransmuterBlockEntity.FUEL_SOURCES)
                                && stack.getBurnTime(RecipeType.SMELTING) >= 4 && super.mayPlace(stack);
                    }

                    @Override
                    public boolean mayPickup(Player player) {
                        return level.getBlockEntity(heater) == heaterEntity
                                && (heaterEntity == null || !heaterEntity.isRemoved())
                                && level.getBlockState(heater).is(FluidTransmuterBlockEntity.FUEL_SOURCES)
                                && super.mayPickup(player);
                    }
                });
                return;
            }
        }
        Container container = hasContainer ? (Container) heaterEntity : new SimpleContainer(1);
        int index = hasContainer && heaterEntity instanceof AbstractFurnaceBlockEntity ? 1 : 0;
        addSlot(new Slot(container, index, 152, 48) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return hasContainer && level.getBlockEntity(heater) == heaterEntity && !heaterEntity.isRemoved()
                        && stack.getBurnTime(RecipeType.SMELTING) >= 4 && super.mayPlace(stack);
            }

            @Override
            public boolean mayPickup(Player player) {
                return hasContainer && level.getBlockEntity(heater) == heaterEntity && !heaterEntity.isRemoved()
                        && super.mayPickup(player);
            }
        });
    }
}
