package hmjn023.sgex.mixin;

import hmjn023.sgex.module.compat.draconicevolution.DraconicDamageSources;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Supply the DE tier tag for actual melee damage, as TiCEX did through its damage-source hook. */
@Mixin(value = LivingEntity.class, remap = false)
abstract class DraconicDamageSourceMixin {
    @ModifyVariable(
            method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false
    )
    private DamageSource sgex$applyDraconicDamageType(DamageSource original) {
        if (!original.is(DamageTypes.PLAYER_ATTACK)
                || !(original.getEntity() instanceof Player player) || original.getDirectEntity() != player) {
            return original;
        }
        return DraconicDamageSources.forGear(player, player.getMainHandItem(), original);
    }
}
