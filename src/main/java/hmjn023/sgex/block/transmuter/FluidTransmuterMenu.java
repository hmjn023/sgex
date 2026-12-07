package hmjn023.sgex.block.transmuter;

import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.menu.SGEXMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public class FluidTransmuterMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 9;

    private final BlockPos blockPos;
    private final ContainerData data;

    public FluidTransmuterMenu(int containerId, Inventory inventory, BlockPos blockPos, ContainerData data) {
        super(SGEXMenuTypes.FLUID_TRANSMUTER.get(), containerId);
        this.blockPos = blockPos;
        this.data = data;
        addPlayerInventory(inventory);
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

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId > 1 || !stillValid(player)) {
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
        IFluidHandler tank = blockEntity.tankInteractionHandler(buttonId == 0);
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
        return stillValid(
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
}
