package hmjn023.sgex.block.transmuter;

import hmjn023.sgex.block.entity.SGEXBlockEntities;
import hmjn023.sgex.config.SGEXConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class FluidTransmuterBlockEntity extends BlockEntity implements MenuProvider {
    static final TagKey<Block> FUEL_SOURCES = BlockTags.create(
            ResourceLocation.fromNamespaceAndPath("sgex", "transmuter_fuel_sources")
    );
    static final TagKey<Block> INPUT_TANKS = BlockTags.create(
            ResourceLocation.fromNamespaceAndPath("sgex", "transmuter_tanks")
    );
    private static final int TANK_CAPACITY = 16_000;
    private static final int CONVERSION_INTERVAL = 4;
    private static final int CONVERSION_AMOUNT = 20;
    private static final int DATA_INPUT_FLUID = 0;
    private static final int DATA_OUTPUT_FLUID = 1;
    private static final int DATA_INPUT_AMOUNT = 2;
    private static final int DATA_OUTPUT_AMOUNT = 3;
    private static final int DATA_ENERGY_LOW = 4;
    private static final int DATA_ENERGY_HIGH = 5;
    private static final int DATA_CAPACITY_LOW = 6;
    private static final int DATA_CAPACITY_HIGH = 7;
    private static final int DATA_RUNNING = 8;
    static final int DATA_NEIGHBOR_BASE = 9;
    static final int DATA_FIELDS_PER_NEIGHBOR = 5;
    static final int DATA_FUEL_BASE = DATA_NEIGHBOR_BASE + DATA_FIELDS_PER_NEIGHBOR * 6;
    public static final int DATA_COUNT = DATA_FUEL_BASE + 6;

    private final FluidTank inputTank = new FluidTank(TANK_CAPACITY) {
        @Override
        public boolean isFluidValid(FluidStack stack) {
            return !stack.isEmpty() && nextCompatibleFluid(stack.getFluid()).isPresent();
        }

        @Override
        protected void onContentsChanged() {
            markAndSync();
        }
    };
    private final FluidTank outputTank = new FluidTank(TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            markAndSync();
        }
    };
    private final TransmuterEnergyStorage energyStorage = new TransmuterEnergyStorage(
            SGEXConfig.TRANSMUTER_ENERGY_CAPACITY.get(),
            SGEXConfig.TRANSMUTER_ENERGY_RATE.get()
    );
    private final IFluidHandler fluidHandler = new TransmuterFluidHandler(false);
    private boolean running;
    /** Remaining four-tick processing cycles supplied by the heater below. */
    private int fuelCycles;
    private int fuelTemperature;
    private int fuelRate;
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= DATA_NEIGHBOR_BASE && index < DATA_FUEL_BASE) {
                int offset = index - DATA_NEIGHBOR_BASE;
                IFluidHandler tank = adjacentTank(FluidTransmuterMenu.NEIGHBOR_TANKS[offset / DATA_FIELDS_PER_NEIGHBOR]);
                if (tank == null || tank.getTanks() == 0) {
                    return offset % DATA_FIELDS_PER_NEIGHBOR == 0 ? -1 : 0;
                }
                int fluidSlot = 0;
                for (int i = 0; i < tank.getTanks(); i++) {
                    if (!tank.getFluidInTank(i).isEmpty()) {
                        fluidSlot = i;
                        break;
                    }
                }
                FluidStack fluid = tank.getFluidInTank(fluidSlot);
                int amount = fluid.getAmount();
                int capacity = tank.getTankCapacity(fluidSlot);
                return switch (offset % DATA_FIELDS_PER_NEIGHBOR) {
                    case 0 -> fluidId(fluid);
                    case 1 -> amount & 0xFFFF;
                    case 2 -> amount >>> 16;
                    case 3 -> capacity & 0xFFFF;
                    default -> capacity >>> 16;
                };
            }
            return switch (index) {
                case DATA_INPUT_FLUID -> fluidId(inputTank.getFluid());
                case DATA_OUTPUT_FLUID -> fluidId(outputTank.getFluid());
                case DATA_INPUT_AMOUNT -> inputTank.getFluidAmount();
                case DATA_OUTPUT_AMOUNT -> outputTank.getFluidAmount();
                case DATA_ENERGY_LOW -> energyStorage.getEnergyStored() & 0xFFFF;
                case DATA_ENERGY_HIGH -> energyStorage.getEnergyStored() >>> 16;
                case DATA_CAPACITY_LOW -> energyStorage.getMaxEnergyStored() & 0xFFFF;
                case DATA_CAPACITY_HIGH -> energyStorage.getMaxEnergyStored() >>> 16;
                case DATA_RUNNING -> running ? 1 : 0;
                case DATA_FUEL_BASE -> fuelCycles & 0xFFFF;
                case DATA_FUEL_BASE + 1 -> fuelCycles >>> 16;
                case DATA_FUEL_BASE + 2 -> fuelTemperature & 0xFFFF;
                case DATA_FUEL_BASE + 3 -> fuelTemperature >>> 16;
                case DATA_FUEL_BASE + 4 -> fuelRate & 0xFFFF;
                case DATA_FUEL_BASE + 5 -> fuelRate >>> 16;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Fluid, energy, and running state are controlled by the block entity.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public FluidTransmuterBlockEntity(BlockPos pos, BlockState blockState) {
        super(SGEXBlockEntities.FLUID_TRANSMUTER.get(), pos, blockState);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FluidTransmuterBlockEntity blockEntity) {
        if (level.getGameTime() % CONVERSION_INTERVAL != 0) {
            return;
        }

        int fuelBefore = blockEntity.fuelCycles;
        boolean converted = blockEntity.convertBatch();
        boolean burning = blockEntity.hasHeater() && (fuelBefore > 0 || blockEntity.fuelCycles > 0);
        // Once lit, fuel also burns when the input is removed or the output is full.
        if (!converted && burning && blockEntity.fuelCycles > 0) {
            blockEntity.fuelCycles--;
            blockEntity.markAndSync();
        }
        blockEntity.setRunning(level, pos, burning || converted);
    }

    private boolean convertBatch() {
        if (tryConvertFrom(inputTank)) {
            return true;
        }
        if (level == null) {
            return false;
        }
        // The lower face is reserved for the heater. The original machine draws
        // from the other five neighbouring tanks, using their facing capability.
        for (Direction direction : Direction.values()) {
            if (direction == Direction.DOWN) {
                continue;
            }
            IFluidHandler source = adjacentTank(direction);
            if (source != null && tryConvertFrom(source)) {
                return true;
            }
        }
        return false;
    }

    private boolean tryConvertFrom(IFluidHandler source) {
        for (int slot = 0; slot < source.getTanks(); slot++) {
            FluidStack input = source.getFluidInTank(slot);
            if (input.isEmpty()) {
                continue;
            }
            Fluid target = nextCompatibleFluid(input.getFluid()).orElse(null);
            if (target == null) {
                continue;
            }
            FluidStack requested = input.copyWithAmount(Math.min(CONVERSION_AMOUNT, input.getAmount()));
            FluidStack simulated = source.drain(requested, IFluidHandler.FluidAction.SIMULATE);
            if (simulated.isEmpty() || outputTank.fill(new FluidStack(target, simulated.getAmount()),
                    IFluidHandler.FluidAction.SIMULATE) != simulated.getAmount()) {
                if (!simulated.isEmpty() && fuelCycles <= 0) {
                    acquireFuel();
                }
                continue;
            }
            int cost = SGEXConfig.TRANSMUTER_ENERGY_COST.get();
            boolean hasFuel = hasHeater() && (fuelCycles > 0 || acquireFuel());
            boolean useEnergy = !hasFuel && energyStorage.consumeInternalEnergy(cost, true);
            if (!hasFuel && !useEnergy) {
                return false;
            }
            if (!transferBatch(source, outputTank, simulated, target)) {
                return false;
            }
            if (useEnergy) {
                energyStorage.consumeInternalEnergy(cost, false);
            } else {
                fuelCycles--;
                markAndSync();
            }
            return true;
        }
        return false;
    }

    static boolean transferBatch(IFluidHandler source, FluidTank output, FluidStack requested, Fluid target) {
        FluidStack simulated = source.drain(requested, IFluidHandler.FluidAction.SIMULATE);
        if (simulated.isEmpty() || output.fill(new FluidStack(target, simulated.getAmount()),
                IFluidHandler.FluidAction.SIMULATE) != simulated.getAmount()) {
            return false;
        }
        FluidStack drained = source.drain(simulated, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) {
            return false;
        }
        int filled = output.fill(new FluidStack(target, drained.getAmount()), IFluidHandler.FluidAction.EXECUTE);
        if (filled != drained.getAmount()) {
            if (filled > 0) {
                output.drain(new FluidStack(target, filled), IFluidHandler.FluidAction.EXECUTE);
            }
            source.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            return false;
        }
        return true;
    }

    boolean acquireFuel() {
        if (!hasHeater()) {
            return false;
        }
        BlockPos heater = worldPosition.below();
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, heater, null);
        if (fluids != null && fluids.getTanks() > 0) {
            FluidStack first = fluids.getFluidInTank(0);
            TransmuterFuelData fuel = first.isEmpty() ? null
                    : BuiltInRegistries.FLUID.wrapAsHolder(first.getFluid()).getData(TransmuterFuelData.TYPE);
            if (fuel != null && first.getAmount() >= fuel.amount()) {
                FluidStack request = first.copyWithAmount(fuel.amount());
                FluidStack available = fluids.drain(request, IFluidHandler.FluidAction.SIMULATE);
                if (available.getAmount() == fuel.amount()) {
                    FluidStack used = fluids.drain(request, IFluidHandler.FluidAction.EXECUTE);
                    if (used.getAmount() == fuel.amount()) {
                        fuelCycles = fuel.duration();
                        fuelTemperature = fuel.temperature();
                        fuelRate = fuel.rate();
                        markAndSync();
                        return true;
                    }
                    fluids.fill(used, IFluidHandler.FluidAction.EXECUTE);
                }
            }
        }
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, heater, null);
        if (items == null) {
            return false;
        }
        // In vanilla furnaces, only the fuel slot belongs to the heater.
        int firstSlot = level.getBlockEntity(heater) instanceof AbstractFurnaceBlockEntity ? 1 : 0;
        int lastSlot = level.getBlockEntity(heater) instanceof AbstractFurnaceBlockEntity
                ? Math.min(2, items.getSlots()) : items.getSlots();
        for (int slot = firstSlot; slot < lastSlot; slot++) {
            ItemStack available = items.extractItem(slot, 1, true);
            int burnTime = available.getBurnTime(RecipeType.SMELTING);
            if (available.isEmpty() || burnTime < 4) {
                continue;
            }
            ItemStack consumed = items.extractItem(slot, 1, false);
            if (!ItemStack.isSameItemSameComponents(available, consumed)) {
                ItemStack remainder = ItemHandlerHelper.insertItem(items, consumed, false);
                if (!remainder.isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level, heater.getX() + 0.5D, heater.getY() + 0.5D,
                            heater.getZ() + 0.5D, remainder));
                }
                continue;
            }
            ItemStack remainder = ItemHandlerHelper.insertItem(items, consumed.getCraftingRemainingItem(), false);
            if (!remainder.isEmpty()) {
                level.addFreshEntity(new ItemEntity(level, heater.getX() + 0.5D, heater.getY() + 0.5D,
                        heater.getZ() + 0.5D, remainder));
            }
            fuelCycles = burnTime / 4;
            fuelTemperature = 800;
            fuelRate = 8;
            markAndSync();
            return true;
        }
        return false;
    }

    private boolean hasHeater() {
        return level != null && level.hasChunkAt(worldPosition.below())
                && level.getBlockState(worldPosition.below()).is(FUEL_SOURCES);
    }

    public IFluidHandler fluidHandler() {
        return fluidHandler;
    }

    public IFluidHandler fluidHandler(boolean preferInputDrain) {
        return preferInputDrain ? new TransmuterFluidHandler(true) : fluidHandler;
    }

    public IFluidHandler tankInteractionHandler(boolean input) {
        return new SingleTankInteractionHandler(input ? inputTank : outputTank, input);
    }

    public @Nullable IFluidHandler adjacentTank(Direction direction) {
        if (level == null) {
            return null;
        }
        BlockPos neighbor = worldPosition.relative(direction);
        if (!level.hasChunkAt(neighbor) || level.getBlockEntity(neighbor) instanceof FluidTransmuterBlockEntity
                || !level.getBlockState(neighbor).is(direction == Direction.DOWN ? FUEL_SOURCES : INPUT_TANKS)) {
            return null;
        }
        return level.getCapability(Capabilities.FluidHandler.BLOCK, neighbor, direction.getOpposite());
    }

    public IEnergyStorage energyStorage() {
        return energyStorage;
    }

    public ContainerData menuData() {
        return menuData;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.sgex.fluid_transmuter");
    }

    @Override
    public FluidTransmuterMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new FluidTransmuterMenu(containerId, inventory, getBlockPos(), menuData);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(getBlockPos());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("InputTank", inputTank.writeToNBT(registries, new CompoundTag()));
        tag.put("OutputTank", outputTank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("Energy", energyStorage.getEnergyStored());
        tag.putBoolean("Running", running);
        tag.putInt("FuelCycles", fuelCycles);
        tag.putInt("FuelTemperature", fuelTemperature);
        tag.putInt("FuelRate", fuelRate);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inputTank.readFromNBT(registries, tag.getCompound("InputTank"));
        outputTank.readFromNBT(registries, tag.getCompound("OutputTank"));
        energyStorage.setEnergyStored(tag.getInt("Energy"));
        running = tag.getBoolean("Running");
        fuelCycles = Math.max(0, tag.getInt("FuelCycles"));
        fuelTemperature = Math.max(0, tag.getInt("FuelTemperature"));
        fuelRate = Math.max(0, tag.getInt("FuelRate"));
        markAndSync();
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private Optional<Fluid> nextCompatibleFluid(Fluid source) {
        return FluidTransmutationResolver.nextCompatibleFluid(source);
    }

    private static int fluidId(FluidStack stack) {
        return stack.isEmpty() ? -1 : BuiltInRegistries.FLUID.getId(stack.getFluid());
    }

    private void markAndSync() {
        setChanged();
        Level level = getLevel();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 3);
        }
    }

    private void setRunning(Level level, BlockPos pos, boolean active) {
        boolean changed = running != active;
        running = active;
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(FluidTransmuterBlock.ACTIVE)
                && state.getValue(FluidTransmuterBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(FluidTransmuterBlock.ACTIVE, active), 3);
            changed = true;
        }
        if (changed) {
            markAndSync();
        }
    }

    private final class TransmuterEnergyStorage extends EnergyStorage {
        private TransmuterEnergyStorage(int capacity, int maxTransfer) {
            super(capacity, maxTransfer, maxTransfer);
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int received = super.receiveEnergy(maxReceive, simulate);
            if (received > 0 && !simulate) {
                markAndSync();
            }
            return received;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            int extracted = super.extractEnergy(maxExtract, simulate);
            if (extracted > 0 && !simulate) {
                markAndSync();
            }
            return extracted;
        }

        private void setEnergyStored(int amount) {
            energy = Mth.clamp(amount, 0, getMaxEnergyStored());
        }

        private boolean consumeInternalEnergy(int amount, boolean simulate) {
            if (amount < 0 || energy < amount) {
                return false;
            }
            if (!simulate && amount > 0) {
                energy -= amount;
                markAndSync();
            }
            return true;
        }
    }

    private final class TransmuterFluidHandler implements IFluidHandler {
        private final boolean preferInputDrain;

        private TransmuterFluidHandler(boolean preferInputDrain) {
            this.preferInputDrain = preferInputDrain;
        }

        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank == 0 ? inputTank.getFluid() : tank == 1 ? outputTank.getFluid() : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 || tank == 1 ? TANK_CAPACITY : 0;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 && inputTank.isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return inputTank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            FluidTank preferred = preferInputDrain && !inputTank.isEmpty() ? inputTank : outputTank;
            FluidStack drained = preferred.drain(resource, action);
            if (drained.isEmpty() && outputTank.isEmpty() && preferred != inputTank) {
                return inputTank.drain(resource, action);
            }
            return drained;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidTank preferred = preferInputDrain && !inputTank.isEmpty() ? inputTank : outputTank;
            FluidStack drained = preferred.drain(maxDrain, action);
            if (drained.isEmpty() && outputTank.isEmpty() && preferred != inputTank) {
                return inputTank.drain(maxDrain, action);
            }
            return drained;
        }
    }

    private final class SingleTankInteractionHandler implements IFluidHandler {
        private final FluidTank tank;
        private final boolean fillAllowed;

        private SingleTankInteractionHandler(FluidTank tank, boolean fillAllowed) {
            this.tank = tank;
            this.fillAllowed = fillAllowed;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return index == 0 ? tank.getFluid() : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int index) {
            return index == 0 ? TANK_CAPACITY : 0;
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return fillAllowed && index == 0 && tank.isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return fillAllowed ? tank.fill(resource, action) : 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return tank.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tank.drain(maxDrain, action);
        }
    }
}
