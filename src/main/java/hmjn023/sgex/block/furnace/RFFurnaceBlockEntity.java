package hmjn023.sgex.block.furnace;

import hmjn023.sgex.config.SGEXConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;

/** The RF furnace uses the last nonzero per-tick input rate to choose heat, consuming up to 1000 FE/t. */
public final class RFFurnaceBlockEntity extends BlockEntity {
    public static final int DEFAULT_MAX_RATE = 100_000;
    private static final int[] TEMPERATURES = {
            20, 90, 225, 402, 625, 902, 1230, 1603, 2026, 2494,
            3036, 3594, 4240, 5095, 5647, 6397, 7242, 8101, 9039, 10000
    };
    private final FurnaceEnergy storage = new FurnaceEnergy();
    private int heatStage;

    public RFFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(RFFurnaceModule.ENTITY.get(), pos, state);
    }

    public IEnergyStorage energy() {
        return storage;
    }

    public int heatStage() {
        return heatStage;
    }

    /** TiCEX's fuel textures use grayscale steps of 0x0c per zero-based fuel index. */
    public static int fuelColorForStage(int stage) {
        int index = Math.max(0, Math.min(19, stage - 1));
        return 0xFF000000 | index * 0x0C0C0C;
    }

    public int temperature() {
        return temperatureForStage(heatStage, SGEXConfig.RF_FURNACE_USE_MORE_CONFIG.get(),
                SGEXConfig.RF_FURNACE_FUEL_TEMP.get());
    }

    public float speed() {
        return speedForStage(heatStage, SGEXConfig.RF_FURNACE_USE_MORE_CONFIG.get(),
                SGEXConfig.RF_FURNACE_FUEL_RATE.get());
    }

    public static int temperatureForStage(int stage, boolean overrides, List<? extends String> entries) {
        if (stage < 1 || stage > TEMPERATURES.length) {
            return 0;
        }
        return overrides ? configuredValue(entries, stage - 1, TEMPERATURES[stage - 1]) : TEMPERATURES[stage - 1];
    }

    public static float speedForStage(int stage, boolean overrides, List<? extends String> entries) {
        if (stage < 1 || stage > TEMPERATURES.length) {
            return 0.0F;
        }
        int rate = 5 * stage;
        return (overrides ? configuredValue(entries, stage - 1, rate) : rate) / 10.0F;
    }

    private static int configuredValue(List<? extends String> entries, int index, int fallback) {
        for (String entry : entries) {
            String[] parts = entry.split("\\|", -1);
            if (parts.length == 2 && parts[0].equals(Integer.toString(index))) {
                try {
                    int value = Integer.parseInt(parts[1]);
                    return value >= 0 ? value : fallback;
                } catch (NumberFormatException ignored) {
                    return fallback;
                }
            }
        }
        return fallback;
    }

    public static int stageForRate(int rate) {
        return stageForRate(rate, DEFAULT_MAX_RATE);
    }

    public static int stageForRate(int rate, int maxRate) {
        int maximum = Math.max(1, maxRate);
        int bounded = Math.clamp(rate, 0, maximum);
        if (bounded == maximum) {
            return 20;
        }
        return Math.round(20.0F * (1.0F - (float) Math.exp(-Math.PI * bounded / maximum)));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RFFurnaceBlockEntity furnace) {
        boolean creative = state.getBlock() instanceof RFFurnaceBlock block && block.isCreativeFurnace();
        int previous = furnace.heatStage;
        furnace.storage.finishInputTick();
        if (creative) {
            furnace.heatStage = 20;
        } else if (furnace.storage.extractEnergy(1_000, false) > 0) {
            furnace.heatStage = stageForRate(furnace.storage.lastRate, furnace.storage.getMaxEnergyStored());
            furnace.setChanged();
        } else {
            furnace.storage.lastRate = 0;
            furnace.heatStage = 0;
        }
        if (previous != furnace.heatStage) {
            furnace.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("energy", storage.energyStored());
        tag.putInt("lastRate", storage.lastRate);
        tag.putInt("pendingRate", storage.pendingRate);
        tag.putInt("heatStage", heatStage);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        storage.restore(tag.getInt("energy"), tag.getInt("lastRate"), tag.getInt("pendingRate"));
        heatStage = Math.clamp(tag.getInt("heatStage"), 0, 20);
    }

    private final class FurnaceEnergy extends EnergyStorage {
        private int lastRate;
        private int pendingRate;

        private FurnaceEnergy() {
            super(SGEXConfig.RF_FURNACE_RATE_CAPACITY.get(), SGEXConfig.RF_FURNACE_RATE_CAPACITY.get(),
                    SGEXConfig.RF_FURNACE_RATE_CAPACITY.get());
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int requested = Math.max(0, amount);
            int received = Math.min(requested, Math.min(capacity - energy, maxReceive - pendingRate));
            if (!simulate && received > 0) {
                energy += received;
                pendingRate += received;
                setChanged();
            }
            return received;
        }

        private int energyStored() {
            return energy;
        }

        private void finishInputTick() {
            if (pendingRate > 0) {
                lastRate = pendingRate;
                pendingRate = 0;
            }
        }

        private void restore(int amount, int rate, int pending) {
            energy = Math.clamp(amount, 0, capacity);
            lastRate = Math.clamp(rate, 0, maxReceive);
            pendingRate = Math.clamp(pending, 0, maxReceive);
        }
    }
}
