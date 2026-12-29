package hmjn023.sgex.mixin.productivemetalworks;

import hmjn023.sgex.block.furnace.PMWFurnaceBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "cy.jdkdigital.productivemetalworks.common.block.entity.FoundryControllerBlockEntity", remap = false)
public abstract class RFFurnaceControllerMixin {
    @Inject(method = "lambda$setMultiBlockData$8", at = @At("TAIL"), remap = false)
    private void sgex$acceptRfFurnace(ServerLevel level, BlockPos pos, CallbackInfo callback) {
        PMWFurnaceBridge.acceptCoil(this, level, pos);
    }
}
