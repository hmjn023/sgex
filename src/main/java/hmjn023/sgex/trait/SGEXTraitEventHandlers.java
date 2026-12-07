package hmjn023.sgex.trait;

import hmjn023.sgex.core.CoreEffectHandlers;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class SGEXTraitEventHandlers {
    private SGEXTraitEventHandlers() {
    }

    public static boolean hasFullTranscendental(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD,
                EquipmentSlot.CHEST,
                EquipmentSlot.LEGS,
                EquipmentSlot.FEET
        }) {
            ItemStack armor = entity.getItemBySlot(slot);
            if (armor.isEmpty() || CoreEffectHandlers.effectiveTraitLevel(armor, "transcendental") < 1) {
                return false;
            }
        }
        return true;
    }

    public static void onCriticalHit(CriticalHitEvent event) {
        LivingEntity attacker = event.getEntity();
        if (attacker.level().isClientSide()) {
            return;
        }
        int sassy = maxHeldOrArmorTraitLevel(attacker, "sassy");
        if (sassy > 0) {
            event.setCriticalHit(true);
            event.setDamageMultiplier(Math.max(event.getDamageMultiplier(), 1.5F));
            return;
        }
        int planetarium = heldTraitLevel(attacker, "planetarium");
        if (planetarium > 0) {
            int starcharged = maxHeldStarchargedLevel(attacker);
            if (isPlanetariumCritical(attacker, planetarium + starcharged)) {
                event.setCriticalHit(true);
                event.setDamageMultiplier(Math.max(event.getDamageMultiplier(), 1.5F));
            }
        }
    }

    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }
        if (hasFullTranscendental(entity) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setNewDamage(0.0F);
            return;
        }
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && maxArmorTraitLevel(entity, "blazing_flame") > 0) {
            entity.clearFire();
            event.setNewDamage(0.0F);
        }
    }

    public static void onLivingKnockBack(LivingKnockBackEvent event) {
        if (hasFullTranscendental(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }
        if (hasFullTranscendental(entity) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            entity.setHealth(entity.getMaxHealth());
        }
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        if (!(arrow.getOwner() instanceof LivingEntity owner)) {
            return;
        }

        int sassy = maxHeldOrArmorTraitLevel(owner, "sassy");
        int planetarium = heldTraitLevel(owner, "planetarium");
        int planetariumStarcharged = maxHeldStarchargedLevel(owner);
        int afloat = maxHeldOrArmorTraitLevel(owner, "afloat");
        int dungeonMaster = maxHeldOrArmorTraitLevel(owner, "dungeon_master");
        int telescope = maxHeldOrArmorTraitLevel(owner, "telescope");
        int telescopeStarcharged = Math.max(maxHeldStarchargedLevel(owner), maxArmorStarchargedLevel(owner));
        int dragonForce = heldTraitLevel(owner, "dragon_force");

        if (sassy > 0 || (planetarium > 0 && isPlanetariumCritical(owner, planetarium + planetariumStarcharged))) {
            arrow.setCritArrow(true);
        }
        if (afloat > 0 && (owner.isPassenger() || owner.getVehicle() != null)) {
            arrow.setBaseDamage(arrow.getBaseDamage() + 5.0D * afloat);
        }
        if (dungeonMaster > 0 && !owner.level().canSeeSky(owner.blockPosition())) {
            arrow.setBaseDamage(arrow.getBaseDamage() + 5.0D * dungeonMaster);
        }
        if (telescope > 0 && SGEXMaterialTraitEffect.canSeeStars(owner, telescopeStarcharged)) {
            arrow.setBaseDamage(arrow.getBaseDamage() * (1.0D + 0.1D * (telescope + telescopeStarcharged)));
        }
        if (dragonForce > 0) {
            arrow.setBaseDamage(arrow.getBaseDamage() * (1.0D + 0.2D * dragonForce));
        }
    }

    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide() || event.getEntity().isCreative()) {
            return;
        }
        if (heldTraitLevel(event.getEntity(), "bedrock_breaker") < 1) {
            return;
        }

        var state = event.getLevel().getBlockState(event.getPos());
        if (state.is(Blocks.BEDROCK) || state.is(Blocks.END_PORTAL_FRAME) || state.is(Blocks.END_PORTAL)) {
            event.getLevel().setBlock(event.getPos(), Blocks.AIR.defaultBlockState(), 3);
            event.setCanceled(true);
        }
    }

    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack mainHand = event.getEntity().getMainHandItem();
        int level = traitLevel(mainHand, "telescope");
        if (level > 0) {
            int starcharged = SGEXMaterialTraitEffect.getStarchargedLevel(mainHand);
            if (SGEXMaterialTraitEffect.canSeeStars(event.getEntity(), starcharged)) {
                event.setNewSpeed(event.getNewSpeed() * (1.0F + 0.1F * (level + starcharged)));
            }
        }
        int omnipotence = traitLevel(mainHand, "omnipotence");
        if (omnipotence > 0) {
            event.setNewSpeed(Float.MAX_VALUE);
        }
    }

    private static int heldTraitLevel(LivingEntity entity, String name) {
        return Math.max(
                traitLevel(entity.getMainHandItem(), name),
                traitLevel(entity.getOffhandItem(), name)
        );
    }

    private static int maxArmorTraitLevel(LivingEntity entity, String name) {
        int max = 0;
        for (ItemStack armor : entity.getArmorSlots()) {
            max = Math.max(max, traitLevel(armor, name));
        }
        return max;
    }

    private static int maxHeldOrArmorTraitLevel(LivingEntity entity, String name) {
        return Math.max(heldTraitLevel(entity, name), maxArmorTraitLevel(entity, name));
    }

    private static int maxHeldStarchargedLevel(LivingEntity entity) {
        return Math.max(
                SGEXMaterialTraitEffect.getStarchargedLevel(entity.getMainHandItem()),
                SGEXMaterialTraitEffect.getStarchargedLevel(entity.getOffhandItem())
        );
    }

    private static int maxArmorStarchargedLevel(LivingEntity entity) {
        int max = 0;
        for (ItemStack armor : entity.getArmorSlots()) {
            max = Math.max(max, SGEXMaterialTraitEffect.getStarchargedLevel(armor));
        }
        return max;
    }

    private static int traitLevel(ItemStack stack, String name) {
        return stack.isEmpty() ? 0 : CoreEffectHandlers.effectiveTraitLevel(stack, name);
    }

    private static boolean isPlanetariumCritical(LivingEntity owner, int level) {
        int range = Math.abs(4 - owner.level().getMoonPhase()) + 1;
        return owner.getRandom().nextInt(range) < level;
    }
}
