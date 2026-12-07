package hmjn023.sgex.module.compat.curios;

import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class HomingGearProjectile extends ThrowableItemProjectile {
    public HomingGearProjectile(EntityType<? extends HomingGearProjectile> type, Level level) {
        super(type, level);
    }

    public HomingGearProjectile(Level level, LivingEntity owner, ItemStack gear) {
        super(CuriosModule.RESONANCE_PROJECTILE.get(), owner, level);
        setItem(gear.copyWithCount(1));
    }

    @Override
    protected net.minecraft.world.item.Item getDefaultItem() {
        return Items.IRON_SWORD;
    }

    @Override
    public void tick() {
        super.tick();
        int remainTicks = SGEXConfig.GAUNTLET_REMAIN_TICKS.get();
        if (remainTicks >= 0 && tickCount > remainTicks) {
            discard();
            return;
        }
        if (level().isClientSide) {
            return;
        }
        LivingEntity target = level().getEntitiesOfClass(
                        LivingEntity.class,
                        getBoundingBox().inflate(12.0D),
                        entity -> entity.isAlive() && entity != getOwner()
                ).stream()
                .min(java.util.Comparator.comparingDouble(entity -> entity.distanceToSqr(this)))
                .orElse(null);
        if (target != null) {
            Vec3 desired = target.getEyePosition().subtract(position()).normalize().scale(0.16D);
            setDeltaMovement(getDeltaMovement().scale(0.94D).add(desired));
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide && result.getEntity() instanceof LivingEntity target) {
            ItemStack gear = getItem();
            float baseDamage = (float) CompatReflection.gearAttackDamage(gear);
            if (baseDamage <= 0.0F) {
                baseDamage = 6.0F;
            }
            if (getOwner() instanceof Player player) {
                float finalDamage = CompatReflection.applyGearAttack(player, gear, target, baseDamage, false);
                if (finalDamage > 0.0F) {
                    target.hurt(level().damageSources().thrown(this, player), finalDamage);
                }
            } else {
                target.hurt(level().damageSources().thrown(this, getOwner()), baseDamage);
            }
            discard();
        }
    }

    @Override
    protected void onHitBlock(net.minecraft.world.phys.BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) {
            discard();
        }
    }
}
