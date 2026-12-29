package hmjn023.sgex.mixin.productivemetalworks;

import hmjn023.sgex.block.furnace.PMWFurnaceBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "cy.jdkdigital.productivemetalworks.common.block.entity.FoundryControllerBlockEntity$EnergyMelter", remap = false)
public abstract class RFFurnaceMelterMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
    private void sgex$tickRfFurnace(Level level, BlockPos pos, BlockState state, @Coerce Object controller,
                                   CallbackInfo callback) {
        if (PMWFurnaceBridge.tick(this, level, controller)) {
            callback.cancel();
        }
    }

    @Inject(method = "getFoundryFuel", at = @At("HEAD"), cancellable = true, remap = false)
    private void sgex$getRfFurnaceFuel(Level level, @Coerce Object controller, CallbackInfoReturnable<Object> callback) {
        Object fuel = PMWFurnaceBridge.foundryFuel(level, controller);
        if (fuel != null) {
            callback.setReturnValue(fuel);
        }
    }
}
