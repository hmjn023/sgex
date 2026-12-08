package hmjn023.sgex.mixin.mekanism;

import mekanism.client.gui.GuiModuleTweaker;
import mekanism.client.gui.element.button.TranslationButton;
import hmjn023.sgex.module.compat.mekanism.MekanismModule;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GuiModuleTweaker.class, remap = false)
public abstract class GuiModuleTweakerMixin {
    @Shadow
    private TranslationButton optionsButton;

    @Shadow
    private ItemStack getStack(int index) {
        throw new AssertionError();
    }

    @Inject(method = "select(I)Z", at = @At("RETURN"))
    private void sgex$enableHelmetOptionsButton(int index, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && optionsButton != null && !optionsButton.active) {
            ItemStack stack = getStack(index);
            if (MekanismModule.isMekaHelmet(stack)) {
                optionsButton.active = true;
            }
        }
    }
}
