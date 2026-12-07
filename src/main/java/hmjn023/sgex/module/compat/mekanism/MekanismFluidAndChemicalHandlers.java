package hmjn023.sgex.module.compat.mekanism;

import mekanism.api.Action;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.api.gear.IModuleHelper;
import mekanism.common.attachments.containers.chemical.AttachedChemicals;
import mekanism.common.attachments.containers.fluid.AttachedFluids;
import mekanism.common.config.MekanismConfig;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.registries.MekanismFluids;
import mekanism.common.registries.MekanismModules;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * ItemStack-backed Chemical (Hydrogen for Jetpack) and Fluid (Nutritional Paste for Helmet) handlers
 * using Mekanism's native {@link AttachedChemicals} and {@link AttachedFluids} data components.
 */
public final class MekanismFluidAndChemicalHandlers {
    private MekanismFluidAndChemicalHandlers() {
    }

    public static final class JetpackHydrogenHandler implements IChemicalHandler {
        private final ItemStack stack;

        public JetpackHydrogenHandler(ItemStack stack) {
            this.stack = stack;
        }

        private long capacity() {
            return MekanismConfig.gear.isLoaded()
                    ? MekanismConfig.gear.mekaSuitJetpackMaxStorage.get()
                    : 24_000L;
        }

        @Override
        public int getChemicalTanks() {
            return 1;
        }

        @Override
        public ChemicalStack getChemicalInTank(int tank) {
            if (tank != 0) {
                return ChemicalStack.EMPTY;
            }
            AttachedChemicals attached = stack.get(MekanismDataComponents.ATTACHED_CHEMICALS.get());
            if (attached == null || attached.containers().isEmpty()) {
                return ChemicalStack.EMPTY;
            }
            return attached.containers().get(0);
        }

        @Override
        public void setChemicalInTank(int tank, ChemicalStack chemicalStack) {
            if (tank == 0) {
                stack.set(
                        MekanismDataComponents.ATTACHED_CHEMICALS.get(),
                        new AttachedChemicals(List.of(chemicalStack.isEmpty() ? ChemicalStack.EMPTY : chemicalStack.copy()))
                );
            }
        }

        @Override
        public long getChemicalTankCapacity(int tank) {
            return tank == 0 ? capacity() : 0L;
        }

        @Override
        public boolean isValid(int tank, ChemicalStack chemicalStack) {
            return tank == 0
                    && IModuleHelper.INSTANCE.isEnabled(stack, MekanismModules.JETPACK_UNIT)
                    && chemicalStack.is(MekanismChemicals.HYDROGEN);
        }

        @Override
        public ChemicalStack insertChemical(int tank, ChemicalStack chemicalStack, Action action) {
            if (tank != 0 || chemicalStack.isEmpty() || !isValid(tank, chemicalStack)) {
                return chemicalStack;
            }
            ChemicalStack existing = getChemicalInTank(0);
            if (!existing.isEmpty() && !ChemicalStack.isSameChemical(existing, chemicalStack)) {
                return chemicalStack;
            }
            long cap = capacity();
            long currentAmt = existing.isEmpty() ? 0L : existing.getAmount();
            long space = Math.max(0L, cap - currentAmt);
            long toInsert = Math.min(space, chemicalStack.getAmount());
            if (toInsert <= 0L) {
                return chemicalStack;
            }
            if (action.execute()) {
                setChemicalInTank(0, chemicalStack.copyWithAmount(currentAmt + toInsert));
            }
            long remainder = chemicalStack.getAmount() - toInsert;
            return remainder <= 0L ? ChemicalStack.EMPTY : chemicalStack.copyWithAmount(remainder);
        }

        @Override
        public ChemicalStack extractChemical(int tank, long amount, Action action) {
            if (tank != 0 || amount <= 0L) {
                return ChemicalStack.EMPTY;
            }
            ChemicalStack existing = getChemicalInTank(0);
            if (existing.isEmpty()) {
                return ChemicalStack.EMPTY;
            }
            long toExtract = Math.min(amount, existing.getAmount());
            ChemicalStack extracted = existing.copyWithAmount(toExtract);
            if (action.execute()) {
                long remaining = existing.getAmount() - toExtract;
                setChemicalInTank(0, remaining <= 0L ? ChemicalStack.EMPTY : existing.copyWithAmount(remaining));
            }
            return extracted;
        }
    }

    public static final class NutritionalPasteFluidHandler implements IFluidHandlerItem {
        private final ItemStack stack;

        public NutritionalPasteFluidHandler(ItemStack stack) {
            this.stack = stack;
        }

        private int capacity() {
            return MekanismConfig.gear.isLoaded()
                    ? MekanismConfig.gear.mekaSuitNutritionalMaxStorage.get()
                    : 128_000;
        }

        @Override
        public @NotNull ItemStack getContainer() {
            return stack;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            if (tank != 0) {
                return FluidStack.EMPTY;
            }
            AttachedFluids attached = stack.get(MekanismDataComponents.ATTACHED_FLUIDS.get());
            if (attached == null || attached.containers().isEmpty()) {
                return FluidStack.EMPTY;
            }
            return attached.containers().get(0);
        }

        private void setFluid(FluidStack fluid) {
            stack.set(
                    MekanismDataComponents.ATTACHED_FLUIDS.get(),
                    new AttachedFluids(List.of(fluid.isEmpty() ? FluidStack.EMPTY : fluid.copy()))
            );
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 ? capacity() : 0;
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack fluid) {
            return tank == 0
                    && IModuleHelper.INSTANCE.isEnabled(stack, MekanismModules.NUTRITIONAL_INJECTION_UNIT)
                    && fluid.is(MekanismFluids.NUTRITIONAL_PASTE.get());
        }

        @Override
        public int fill(@NotNull FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isFluidValid(0, resource)) {
                return 0;
            }
            FluidStack existing = getFluidInTank(0);
            if (!existing.isEmpty() && !FluidStack.isSameFluidSameComponents(existing, resource)) {
                return 0;
            }
            int currentAmt = existing.isEmpty() ? 0 : existing.getAmount();
            int space = Math.max(0, capacity() - currentAmt);
            int filled = Math.min(space, resource.getAmount());
            if (filled > 0 && action.execute()) {
                setFluid(resource.copyWithAmount(currentAmt + filled));
            }
            return filled;
        }

        @Override
        public @NotNull FluidStack drain(@NotNull FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) {
                return FluidStack.EMPTY;
            }
            FluidStack existing = getFluidInTank(0);
            if (existing.isEmpty() || !FluidStack.isSameFluidSameComponents(existing, resource)) {
                return FluidStack.EMPTY;
            }
            return drain(resource.getAmount(), action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) {
                return FluidStack.EMPTY;
            }
            FluidStack existing = getFluidInTank(0);
            if (existing.isEmpty()) {
                return FluidStack.EMPTY;
            }
            int drained = Math.min(maxDrain, existing.getAmount());
            FluidStack result = existing.copyWithAmount(drained);
            if (action.execute()) {
                int remaining = existing.getAmount() - drained;
                setFluid(remaining <= 0 ? FluidStack.EMPTY : existing.copyWithAmount(remaining));
            }
            return result;
        }
    }
}
