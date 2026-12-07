package hmjn023.sgex.module.compat.mekanism;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.energy.IMekanismStrictEnergyHandler;
import mekanism.common.attachments.containers.energy.AttachedEnergy;
import mekanism.common.content.gear.shared.ModuleEnergyUnit;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.util.UnitDisplayUtils.EnergyUnit;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.LongSupplier;

/**
 * ItemStack-backed Mekanism strict energy handler that scales capacity and transfer rate with
 * installed {@link ModuleEnergyUnit} modules and interoperates with FE via EnergyCompatUtils.
 */
public final class MekanismStrictEnergyHandler implements IMekanismStrictEnergyHandler {
    private final ItemStack stack;
    private final IEnergyContainer container;
    private final List<IEnergyContainer> containers;

    public MekanismStrictEnergyHandler(
            ItemStack stack,
            LongSupplier baseCapacityJoules,
            LongSupplier baseChargeRateJoules
    ) {
        this.stack = stack;
        this.container = new ItemStackEnergyContainer(stack, baseCapacityJoules, baseChargeRateJoules);
        this.containers = List.of(this.container);
    }

    @Override
    public List<IEnergyContainer> getEnergyContainers(@Nullable Direction side) {
        return containers;
    }

    @Override
    public void onContentsChanged() {
        // State is persisted directly on the ItemStack via MekanismDataComponents.ATTACHED_ENERGY.
    }

    private static final class ItemStackEnergyContainer implements IEnergyContainer {
        private final ItemStack stack;
        private final LongSupplier baseCapacityJoules;
        private final LongSupplier baseChargeRateJoules;

        private ItemStackEnergyContainer(
                ItemStack stack,
                LongSupplier baseCapacityJoules,
                LongSupplier baseChargeRateJoules
        ) {
            this.stack = stack;
            this.baseCapacityJoules = baseCapacityJoules;
            this.baseChargeRateJoules = baseChargeRateJoules;
        }

        @Override
        public long getEnergy() {
            AttachedEnergy attached = stack.get(MekanismDataComponents.ATTACHED_ENERGY.get());
            long joules;
            if (attached != null && !attached.containers().isEmpty()) {
                joules = attached.containers().get(0);
            } else {
                int legacyFe = stack.getOrDefault(GroupACompatDataComponents.ENERGY.get(), 0);
                joules = legacyFe > 0 ? EnergyUnit.FORGE_ENERGY.convertFrom(legacyFe) : 0L;
            }
            return Math.max(0L, Math.min(getMaxEnergy(), joules));
        }

        @Override
        public void setEnergy(long energy) {
            long clamped = Math.max(0L, Math.min(getMaxEnergy(), energy));
            stack.set(MekanismDataComponents.ATTACHED_ENERGY.get(), new AttachedEnergy(List.of(clamped)));
            long fe = EnergyUnit.FORGE_ENERGY.convertToAsLong(clamped);
            int legacyFe = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, fe));
            stack.set(GroupACompatDataComponents.ENERGY.get(), legacyFe);
        }

        @Override
        public long getMaxEnergy() {
            return Math.max(1L, ModuleEnergyUnit.getEnergyCapacity(stack, baseCapacityJoules));
        }

        @Override
        public long insert(long amount, Action action, AutomationType automationType) {
            if (amount <= 0L) {
                return amount;
            }
            long current = getEnergy();
            long needed = getMaxEnergy() - current;
            if (needed <= 0L) {
                return amount;
            }
            long limit = automationType == AutomationType.INTERNAL
                    ? amount
                    : Math.min(amount, ModuleEnergyUnit.getChargeRate(stack, baseChargeRateJoules));
            long inserted = Math.min(limit, needed);
            if (inserted > 0L && action.execute()) {
                setEnergy(current + inserted);
            }
            return amount - inserted;
        }

        @Override
        public long extract(long amount, Action action, AutomationType automationType) {
            if (amount <= 0L) {
                return 0L;
            }
            long current = getEnergy();
            if (current <= 0L) {
                return 0L;
            }
            long extracted = Math.min(amount, current);
            if (extracted > 0L && action.execute()) {
                setEnergy(current - extracted);
            }
            return extracted;
        }

        @Override
        public void onContentsChanged() {
        }

        @Override
        public @NotNull CompoundTag serializeNBT(HolderLookup.@NotNull Provider provider) {
            CompoundTag tag = new CompoundTag();
            tag.putLong("Energy", getEnergy());
            return tag;
        }

        @Override
        public void deserializeNBT(HolderLookup.@NotNull Provider provider, CompoundTag nbt) {
            setEnergy(nbt.getLong("Energy"));
        }
    }
}
