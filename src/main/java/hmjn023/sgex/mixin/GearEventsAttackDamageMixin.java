package hmjn023.sgex.mixin;

import hmjn023.sgex.trait.TraitAttackDamageContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.silentchaos512.gear.api.traits.TraitFunction;
import net.silentchaos512.gear.event.GearEvents;
import net.silentchaos512.gear.util.TraitHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Preserve the input damage while Silent Gear applies the attack's trait chain. */
@Mixin(value = GearEvents.class, remap = false)
public abstract class GearEventsAttackDamageMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(method = "onLivingIncomingDamage", at = @At(value = "INVOKE",
            target = "Lnet/silentchaos512/gear/util/TraitHelper;activateTraits(Lnet/minecraft/world/item/ItemStack;Ljava/lang/Object;Lnet/silentchaos512/gear/api/traits/TraitFunction;)Ljava/lang/Object;",
            ordinal = 0, remap = false), remap = false)
    private static Object sgex$captureBaseDamage(ItemStack gear, Object damage, TraitFunction traits,
                                                 LivingIncomingDamageEvent event) {
        if (!(damage instanceof Float baseDamage)) {
            return TraitHelper.activateTraits(gear, damage, traits);
        }
        boolean melee = event.getSource().getEntity() != null
                && event.getSource().getEntity() == event.getSource().getDirectEntity();
        return TraitAttackDamageContext.withAttack(baseDamage, melee,
                () -> TraitHelper.activateTraits(gear, damage, traits));
    }
}
