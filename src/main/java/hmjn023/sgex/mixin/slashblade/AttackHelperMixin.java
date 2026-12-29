package hmjn023.sgex.mixin.slashblade;

import mods.flammpfeil.slashblade.util.AttackHelper;
import hmjn023.sgex.module.compat.draconicevolution.DraconicDamageSources;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.module.compat.slashblade.SlashBladeModule;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AttackHelper.class, remap = false)
public abstract class AttackHelperMixin {
    @Redirect(
            method = "attack(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/damagesource/DamageSource;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z")
    )
    private static boolean sgex$draconicSpecialAttack(
            Entity victim, DamageSource source, float damage,
            LivingEntity attacker, Entity target, float comboRatio, DamageSource suppliedSource
    ) {
        if (suppliedSource != null && attacker instanceof Player player
                && SlashBladeModule.isReforgedOrSlashBladeHost(player.getMainHandItem())) {
            source = DraconicDamageSources.forGear(player, player.getMainHandItem(), source);
        }
        return victim.hurt(source, damage);
    }

    @Inject(method = "calculateTotalDamage", at = @At("RETURN"), cancellable = true)
    private static void sgex$applySilentGearAttackDamage(
            LivingEntity attacker,
            Entity target,
            float comboRatio,
            boolean isCritical,
            CallbackInfoReturnable<Double> cir
    ) {
        if (!(attacker instanceof Player player) || !(target instanceof LivingEntity livingTarget)) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (!SlashBladeModule.isReforgedOrSlashBladeHost(weapon)) {
            return;
        }
        double base = cir.getReturnValue();
        double gearAttack = CompatReflection.gearAttackDamage(weapon);
        int refine = SlashBladeModule.getEffectiveRefine(weapon);
        float combined = (float) Math.max(base, Math.hypot(Math.max(0.0D, base), Math.max(0.0D, gearAttack + refine * 0.5D) * Math.max(0.5F, comboRatio)));
        float adjusted = CompatReflection.applyGearAttack(player, weapon, livingTarget, combined, isCritical);
        if (adjusted > base) {
            cir.setReturnValue((double) adjusted);
        }
    }
}
