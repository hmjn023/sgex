package hmjn023.sgex.mixin.create;

import hmjn023.sgex.module.compat.create.CreateModule;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.equipment.armor.CardboardArmorHandler", remap = false)
public abstract class CardboardArmorHandlerMixin {
    @Inject(method = "testForStealth", at = @At("RETURN"), cancellable = true, remap = false)
    private static void sgex$cardboardStealth(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValue() && CreateModule.hasCardboardStealth(entity)) {
            result.setReturnValue(true);
        }
    }
}
