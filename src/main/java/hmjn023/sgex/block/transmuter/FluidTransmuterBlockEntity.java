package hmjn023.sgex.block.transmuter;

import hmjn023.sgex.block.entity.SGEXBlockEntities;
import hmjn023.sgex.config.SGEXConfig;
import net.minecraft.core.BlockPos;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class FluidTransmuterBlockEntity extends BlockEntity implements MenuProvider {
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
    private static final int DATA_COUNT = 9;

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
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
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

        blockEntity.setRunning(level, pos, blockEntity.convertBatch());
    }

    private boolean convertBatch() {
        FluidStack input = inputTank.getFluid();
        int cost = SGEXConfig.TRANSMUTER_ENERGY_COST.get();
        if (input.isEmpty() || !energyStorage.consumeInternalEnergy(cost, true)) {
            return false;
        }

        Fluid target = nextCompatibleFluid(input.getFluid()).orElse(null);
        if (target == null) {
            return false;
        }

        int maxTransfer = Math.min(CONVERSION_AMOUNT, Math.min(input.getAmount(), outputTank.getSpace()));
        if (maxTransfer <= 0) {
            return false;
        }

        FluidStack simulatedDrain = inputTank.drain(maxTransfer, IFluidHandler.FluidAction.SIMULATE);
        if (simulatedDrain.isEmpty() || simulatedDrain.getAmount() <= 0) {
            return false;
        }
        FluidStack converted = new FluidStack(target, simulatedDrain.getAmount());
        int simulatedFill = outputTank.fill(converted, IFluidHandler.FluidAction.SIMULATE);
        if (simulatedFill != simulatedDrain.getAmount()) {
            return false;
        }

        FluidStack drained = inputTank.drain(simulatedDrain.getAmount(), IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount() != simulatedDrain.getAmount()) {
            if (!drained.isEmpty()) {
                inputTank.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            }
            return false;
        }

        int filled = outputTank.fill(new FluidStack(target, drained.getAmount()), IFluidHandler.FluidAction.EXECUTE);
        if (filled != drained.getAmount()) {
            if (filled > 0) {
                outputTank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
            }
            inputTank.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            return false;
        }

        if (!energyStorage.consumeInternalEnergy(cost, false)) {
            outputTank.drain(new FluidStack(target, filled), IFluidHandler.FluidAction.EXECUTE);
            inputTank.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            return false;
        }
        return true;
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
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inputTank.readFromNBT(registries, tag.getCompound("InputTank"));
        outputTank.readFromNBT(registries, tag.getCompound("OutputTank"));
        energyStorage.setEnergyStored(tag.getInt("Energy"));
        running = tag.getBoolean("Running");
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
        if (isExcludedFluid(source)) {
            return Optional.empty();
        }

        List<TagKey<Fluid>> tags = BuiltInRegistries.FLUID.wrapAsHolder(source).tags()
                .filter(tag -> matchesAny(SGEXConfig.FLUID_TRANSMUTER_PATTERNS.get(), tag.location()))
                .filter(tag -> !matchesAny(SGEXConfig.FLUID_TRANSMUTER_EXCLUDE_PATTERNS.get(), tag.location()))
                .sorted(Comparator.comparing(TagKey::location))
                .toList();
        for (TagKey<Fluid> tag : tags) {
            List<Fluid> fluids = BuiltInRegistries.FLUID.getTag(tag)
                    .map(holders -> holders.stream()
                            .map(Holder::value)
                            .filter(fluid -> !isExcludedFluid(fluid))
                            .distinct()
                            .sorted(Comparator.comparing(BuiltInRegistries.FLUID::getKey))
                            .toList())
                    .orElse(List.of());
            if (fluids.size() < 2) {
                continue;
            }

            int index = fluids.indexOf(source);
            if (index >= 0) {
                return Optional.of(fluids.get((index + 1) % fluids.size()));
            }
        }
        return Optional.empty();
    }

    private static boolean isExcludedFluid(Fluid fluid) {
        return !fluid.isSource(fluid.defaultFluidState())
                || fluid == Fluids.WATER
                || fluid == Fluids.FLOWING_WATER
                || fluid == Fluids.LAVA
                || fluid == Fluids.FLOWING_LAVA
                || BuiltInRegistries.FLUID.wrapAsHolder(fluid).is(FluidTags.WATER)
                || BuiltInRegistries.FLUID.wrapAsHolder(fluid).is(FluidTags.LAVA);
    }

    private static int fluidId(FluidStack stack) {
        return stack.isEmpty() ? -1 : BuiltInRegistries.FLUID.getId(stack.getFluid());
    }

    private static boolean matchesAny(List<? extends String> prefixes, ResourceLocation tagId) {
        String value = tagId.toString();
        return prefixes.stream().anyMatch(value::startsWith);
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
