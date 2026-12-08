package hmjn023.sgex.mixin.mekanism;

import mekanism.common.content.gear.ModuleContainer;
import mekanism.common.content.gear.ModuleHelper;
import hmjn023.sgex.module.compat.mekanism.MekanismModule;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModuleHelper.class, remap = false)
public abstract class ModuleHelperMixin {
    @Inject(
            method = "getModuleContainer(Lnet/minecraft/world/item/ItemStack;)Lmekanism/common/content/gear/ModuleContainer;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void sgex$gateSilentGearModuleContainer(ItemStack stack, CallbackInfoReturnable<ModuleContainer> cir) {
        if (!MekanismModule.isMekanicCoreAllowed(stack)) {
            cir.setReturnValue(null);
        }
    }
}
