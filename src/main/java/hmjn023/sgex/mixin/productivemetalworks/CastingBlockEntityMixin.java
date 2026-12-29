package hmjn023.sgex.mixin.productivemetalworks;

import hmjn023.sgex.module.compat.productivemetalworks.CatalystCastingBridge;
import hmjn023.sgex.module.compat.productivemetalworks.CastingSafety;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "cy.jdkdigital.productivemetalworks.common.block.entity.CastingBlockEntity", remap = false)
public abstract class CastingBlockEntityMixin implements CastingSafety {
    @Shadow(remap = false) public int coolingTime;
    @Shadow(remap = false) public ItemStackHandler castInv;
    @Shadow(remap = false) ItemStackHandler itemHandler;
    @Shadow(remap = false) FluidTank fluidHandler;
    @Unique private int sgex$initialCoolingTime;
    @Unique private int sgex$initialFluidAmount;

    @Inject(method = "findRecipe", at = @At("RETURN"), cancellable = true, remap = false)
    private void sgex$preserveCatalyst(Level level, ItemStack cast, FluidStack fluid,
                                      CallbackInfoReturnable<Object> callback) {
        Object original = callback.getReturnValue();
        Object replacement = CatalystCastingBridge.adapt(original, cast, fluid, itemHandler.getStackInSlot(0),
                level.registryAccess());
        if (replacement != original) {
            callback.setReturnValue(replacement);
        }
    }

    @Override
    public void sgex$discardUncommittedIfStopped() {
        if (coolingTime <= 0) {
            CatalystCastingBridge.discardUncommitted(castInv, itemHandler);
        }
    }

    @Override
    public void sgex$validateSourceWhileCooling(HolderLookup.Provider registries) {
        if (coolingTime > 0 && CatalystCastingBridge.discardChangedSource(castInv, itemHandler, registries)) {
            coolingTime = 0;
        }
    }

    @Override
    public void sgex$beginTick(HolderLookup.Provider registries) {
        sgex$initialCoolingTime = coolingTime;
        sgex$initialFluidAmount = fluidHandler.getFluidAmount();
        sgex$validateSourceWhileCooling(registries);
    }

    @Override
    public void sgex$endTick(HolderLookup.Provider registries) {
        if (sgex$initialCoolingTime == 1 && coolingTime <= 0) {
            CatalystCastingBridge.finishPending(castInv, itemHandler, registries,
                    fluidHandler.getFluidAmount() < sgex$initialFluidAmount);
        }
        sgex$discardUncommittedIfStopped();
    }

    @Inject(method = "serverTick", at = @At("HEAD"), remap = false)
    private static void sgex$validateCastingSource(Level level, BlockPos pos, BlockState state,
                                                   @Coerce Object entity, CallbackInfo callback) {
        if (!level.isClientSide() && entity instanceof CastingSafety safety) {
            safety.sgex$beginTick(level.registryAccess());
        }
    }

    @Inject(method = "serverTick", at = @At("TAIL"), remap = false)
    private static void sgex$discardFailedCast(Level level, BlockPos pos, BlockState state,
                                                @Coerce Object entity, CallbackInfo callback) {
        if (!level.isClientSide() && entity instanceof CastingSafety safety) {
            safety.sgex$endTick(level.registryAccess());
        }
    }

    @Inject(method = "loadPacketNBT", at = @At("TAIL"), remap = false)
    private void sgex$discardInterruptedCast(CompoundTag tag, HolderLookup.Provider registries,
                                             CallbackInfo callback) {
        sgex$validateSourceWhileCooling(registries);
        sgex$discardUncommittedIfStopped();
    }
}
