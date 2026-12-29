package hmjn023.sgex.core;

import hmjn023.sgex.module.compat.draconicevolution.DraconicDamageSources;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.module.compat.irons.IronsSpellbookModule;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;

/** A missing or unrelated projectile source must never inherit the current hand's bonuses. */
public final class AttackGear {
    private AttackGear() {}

    public static ItemStack weapon(DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity attacker)) return ItemStack.EMPTY;
        if (DraconicDamageSources.isExternalAttack(source)) return DraconicDamageSources.externalWeapon(source);
        if (IronsSpellbookModule.isSpell(source)) {
            return attacker instanceof Player player
                    ? IronsSpellbookModule.spellWeapon(player, source) : ItemStack.EMPTY;
        }
        if (source.getDirectEntity() instanceof AbstractArrow arrow) {
            var bow = arrow.getWeaponItem();
            return bow != null ? bow : ItemStack.EMPTY;
        }
        if (source.getDirectEntity() == attacker || CompatReflection.matchesModSource(source, "slashblade")) {
            return attacker.getMainHandItem();
        }
        return ItemStack.EMPTY;
    }
}
