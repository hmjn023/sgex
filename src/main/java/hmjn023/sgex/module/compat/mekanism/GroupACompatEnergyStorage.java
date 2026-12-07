package hmjn023.sgex.module.compat.mekanism;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Item-stack backed FE storage, exposed only on the optional equipment that owns it. */
public final class GroupACompatEnergyStorage implements IEnergyStorage {
    private final ItemStack stack;
    private final int capacity;
    private final int transferLimit;

    public GroupACompatEnergyStorage(ItemStack stack, int capacity, int transferLimit) {
        this.stack = stack;
        this.capacity = capacity;
        this.transferLimit = transferLimit;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int received = Math.min(Math.min(maxReceive, transferLimit), capacity - getEnergyStored());
        if (received > 0 && !simulate) {
            stack.set(GroupACompatDataComponents.ENERGY.get(), getEnergyStored() + received);
        }
        return Math.max(0, received);
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        int extracted = Math.min(Math.min(maxExtract, transferLimit), getEnergyStored());
        if (extracted > 0 && !simulate) {
            stack.set(GroupACompatDataComponents.ENERGY.get(), getEnergyStored() - extracted);
        }
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return Math.max(0, Math.min(capacity, stack.getOrDefault(GroupACompatDataComponents.ENERGY.get(), 0)));
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity;
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public boolean canReceive() {
        return true;
    }
}
