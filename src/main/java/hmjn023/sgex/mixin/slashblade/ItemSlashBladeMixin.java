package hmjn023.sgex.mixin.slashblade;

import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import hmjn023.sgex.module.compat.slashblade.NativeReforgedSlashBladeItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(value = ItemSlashBlade.class, remap = false)
public abstract class ItemSlashBladeMixin {
    @Inject(method = "getOnBroken", at = @At("HEAD"), cancellable = true)
    private static void sgex$preserveReforgedBladeOnBroken(
            ItemStack stack,
            CallbackInfoReturnable<Consumer<LivingEntity>> cir
    ) {
        if (stack.getItem() instanceof NativeReforgedSlashBladeItem) {
            cir.setReturnValue(entity -> BladeStateAccess.of(stack).ifPresent(state -> state.setBroken(true)));
        }
    }
}
