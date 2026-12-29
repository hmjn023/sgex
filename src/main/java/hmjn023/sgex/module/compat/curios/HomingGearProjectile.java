package hmjn023.sgex.module.compat.curios;

import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class HomingGearProjectile extends ThrowableItemProjectile {
    private boolean projectileHit;
    private int targetId = -1;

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
        if (remainTicks >= 0 && tickCount >= remainTicks) {
            discard();
            return;
        }
        if (level().isClientSide || projectileHit) {
            return;
        }
        LivingEntity target = level().getEntity(targetId) instanceof LivingEntity existing && isValidTarget(existing)
                ? existing : null;
        if (target == null) {
            target = level().getEntitiesOfClass(
                            LivingEntity.class,
                            getBoundingBox().inflate(35.0D),
                            this::isValidTarget
                    ).stream()
                    .min(java.util.Comparator.comparingDouble(entity -> entity.distanceToSqr(this)))
                    .orElse(null);
            targetId = target == null ? -1 : target.getId();
        }
        if (target != null) {
            Vec3 targetPosition = new Vec3(target.getX(), target.getY(0.5D), target.getZ());
            Vec3 velocity = getDeltaMovement().normalize().scale(distanceTo(target) * 0.1D)
                    .add(targetPosition.subtract(position()).normalize());
            shoot(velocity.x, velocity.y, velocity.z, 2.0F, 1.0F);
        }
    }

    private boolean isValidTarget(LivingEntity target) {
        if (!(getOwner() instanceof LivingEntity shooter) || target == shooter || target.isDeadOrDying()) {
            return false;
        }
        if (target instanceof Player player && player.getServer() != null && !player.getServer().isPvpAllowed()) {
            return false;
        }
        if (!TargetingConditions.forCombat().test(shooter, target)) {
            return false;
        }
        Vec3 start = shooter.getEyePosition();
        Vec3 end = target.getEyePosition();
        BlockHitResult hit = level().clip(new ClipContext(
                start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter
        ));
        return hit.getType() == HitResult.Type.MISS
                || hit.getLocation().distanceToSqr(start) >= start.distanceToSqr(end);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide && !projectileHit && result.getEntity() instanceof LivingEntity target
                && target != getOwner()) {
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
            projectileHit = true;
            setDeltaMovement(getDeltaMovement().scale(-0.1D));
        }
    }

    @Override
    protected void onHitBlock(net.minecraft.world.phys.BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) {
            projectileHit = true;
            setDeltaMovement(Vec3.ZERO);
            setNoGravity(true);
        }
    }
}
