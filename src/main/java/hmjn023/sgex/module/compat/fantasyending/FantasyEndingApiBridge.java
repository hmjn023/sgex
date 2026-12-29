package hmjn023.sgex.module.compat.fantasyending;

import com.mega.uom.common.attribute.ModAttributes;
import com.mega.uom.common.capability.ModCapabilities;
import com.mega.uom.common.capability.entity.runic.IRunicShieldCapability;
import com.mega.uom.common.damagesource.ModDamageSources;
import com.mega.uom.common.items.armor.FantasyEndingArmorItem;
import com.mega.uom.util.entity.EntityASMUtil;
import com.mega.uom.util.entity.EntityActuallyHurt;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Direct bridge to local Fantasy Ending APIs; loaded only when fantasy_ending is present. */
final class FantasyEndingApiBridge {
    private static final ThreadLocal<Boolean> ATTACK_GUARD = ThreadLocal.withInitial(() -> false);
    private static final Map<UUID, Integer> SHOCKWAVE_HITS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_STAND_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private FantasyEndingApiBridge() {
    }

    static boolean hasReconstructedEndingSet(LivingEntity entity, EquipmentSlot[] armorSlots) {
        boolean hasReconstructedPiece = false;
        for (EquipmentSlot slot : armorSlots) {
            ItemStack equipped = entity.getItemBySlot(slot);
            if (equipped.getItem() instanceof FantasyEndingArmorItem) continue;
            boolean reconstructed = hmjn023.sgex.core.ArcaneArmorCore.findSourceArmor(equipped, slot)
                    .filter(source -> source.getItem() instanceof FantasyEndingArmorItem).isPresent();
            if (!reconstructed) return false;
            hasReconstructedPiece = true;
        }
        return hasReconstructedPiece;
    }

    static void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        neoForgeEventBus.addListener(EventPriority.NORMAL, FantasyEndingApiBridge::onItemAttributeModifiers);
        neoForgeEventBus.addListener(EventPriority.NORMAL, FantasyEndingApiBridge::onLivingDamagePost);
        neoForgeEventBus.addListener(EventPriority.HIGH, FantasyEndingApiBridge::onLivingIncomingDamage);
        neoForgeEventBus.addListener(EventPriority.HIGHEST, FantasyEndingApiBridge::onLivingDeath);
        neoForgeEventBus.addListener(EventPriority.NORMAL, FantasyEndingApiBridge::onPlayerTickPost);
        neoForgeEventBus.addListener(EventPriority.NORMAL, FantasyEndingApiBridge::onPlayerLoggedOut);
    }

    private static void onItemAttributeModifiers(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!CoreHelper.isSilentGearItem(stack)) {
            return;
        }

        if (isArmor(stack)) {
            EquipmentSlotGroup slotGroup = armorSlotGroup(stack);
            String slotSuffix = slotGroup.getSerializedName();

            int dsLevel = CoreEffectHandlers.effectiveTraitLevel(stack, "dream_shadow");
            if (dsLevel > 0) {
                event.addModifier(
                        ModAttributes.getDsDamageResistance(),
                        new AttributeModifier(id("ds_res_" + slotSuffix), 0.03D * dsLevel, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        slotGroup
                );
                event.addModifier(
                        ModAttributes.getMagicDamageResistance(),
                        new AttributeModifier(id("ds_magic_res_" + slotSuffix), 0.04D * dsLevel, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        slotGroup
                );
                event.addModifier(
                        ModAttributes.getVoidDamageResistance(),
                        new AttributeModifier(id("ds_void_res_" + slotSuffix), 0.04D * dsLevel, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        slotGroup
                );
            }

            int starLevel = CoreEffectHandlers.effectiveTraitLevel(stack, "starlight_resonance");
            if (starLevel > 0) {
                event.addModifier(
                        ModAttributes.EVASION,
                        new AttributeModifier(id("star_evasion_" + slotSuffix), 0.05D * starLevel, AttributeModifier.Operation.ADD_VALUE),
                        slotGroup
                );
                event.addModifier(
                        ModAttributes.FANTASY_SPELL_POWER,
                        new AttributeModifier(id("star_spell_" + slotSuffix), 0.12D * starLevel, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        slotGroup
                );
                event.addModifier(
                        ModAttributes.getMagicDamageResistance(),
                        new AttributeModifier(id("star_magic_res_" + slotSuffix), 0.06D * starLevel, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        slotGroup
                );
            }

            int feArmorLevel = CoreEffectHandlers.effectiveTraitLevel(stack, "fantasy_ending_armor");
            if (feArmorLevel > 0) {
                event.addModifier(
                        ModAttributes.getFeDamageResistance(),
                        new AttributeModifier(id("fe_res_" + slotSuffix), 0.12D * feArmorLevel, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        slotGroup
                );
                event.addModifier(
                        ModAttributes.getFeDamage(),
                        new AttributeModifier(id("fe_armor_dmg_" + slotSuffix), 3.0D * feArmorLevel, AttributeModifier.Operation.ADD_VALUE),
                        slotGroup
                );
                event.addModifier(
                        ModAttributes.getDsDamage(),
                        new AttributeModifier(id("fe_armor_ds_dmg_" + slotSuffix), 4.0D * feArmorLevel, AttributeModifier.Operation.ADD_VALUE),
                        slotGroup
                );
                event.addModifier(
                        Attributes.MAX_HEALTH,
                        new AttributeModifier(id("fe_armor_hp_" + slotSuffix), 16.0D * feArmorLevel, AttributeModifier.Operation.ADD_VALUE),
                        slotGroup
                );
                event.addModifier(
                        Attributes.ENTITY_INTERACTION_RANGE,
                        new AttributeModifier(id("fe_armor_reach_" + slotSuffix), 1.5D * feArmorLevel, AttributeModifier.Operation.ADD_VALUE),
                        slotGroup
                );
                event.addModifier(
                        ModAttributes.EVASION,
                        new AttributeModifier(id("fe_armor_evasion_" + slotSuffix), 0.06D * feArmorLevel, AttributeModifier.Operation.ADD_VALUE),
                        slotGroup
                );
            }
            return;
        }

        int feLevel = FantasyEndingModule.effectiveFantasyEndingDamageLevel(stack);
        if (feLevel > 0) {
            event.addModifier(
                    ModAttributes.getFeDamage(),
                    new AttributeModifier(id("fe_weapon_dmg"), 4.0D * feLevel, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND
            );
        }

        int dsLevel = CoreEffectHandlers.effectiveTraitLevel(stack, "dream_shadow");
        if (dsLevel > 0) {
            event.addModifier(
                    ModAttributes.getDsDamage(),
                    new AttributeModifier(id("ds_weapon_dmg"), 4.0D * dsLevel, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND
            );
        }

        int starLevel = CoreEffectHandlers.effectiveTraitLevel(stack, "starlight_resonance");
        if (starLevel > 0) {
            event.addModifier(
                    ModAttributes.FANTASY_SPELL_POWER,
                    new AttributeModifier(id("star_weapon_spell"), 0.15D * starLevel, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.MAINHAND
            );
            event.addModifier(
                    ModAttributes.EVASION,
                    new AttributeModifier(id("star_weapon_evasion"), 0.04D * starLevel, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND
            );
        }
    }

    private static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (ATTACK_GUARD.get()) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) {
            return;
        }
        Entity sourceEntity = event.getSource().getEntity();
        if (!(sourceEntity instanceof LivingEntity attacker) || attacker == target) {
            return;
        }

        ItemStack weapon = resolveAttackingGear(attacker);
        if (weapon.isEmpty()) {
            return;
        }

        int feLevel = FantasyEndingModule.effectiveFantasyEndingDamageLevel(weapon);
        int fadeLevel = FantasyEndingModule.effectiveFadePowerLevel(weapon);
        int dsLevel = CoreEffectHandlers.effectiveTraitLevel(weapon, "dream_shadow");
        if (feLevel <= 0 && fadeLevel <= 0 && dsLevel <= 0) {
            return;
        }

        boolean isDummy = target.getType().getDescriptionId().startsWith("entity.dummmmmmy");
        float attackScale = attacker instanceof Player player ? player.getAttackStrengthScale(0.5F) : 1.0F;
        float feAttr = attributeValue(attacker, ModAttributes.getFeDamage());
        float dsAttr = attributeValue(attacker, ModAttributes.getDsDamage());

        ATTACK_GUARD.set(true);
        try {
            if (fadeLevel > 0 && !isDummy) {
                float fadeDelta = FantasyEndingModule.computeFadePowerDelta(
                        fadeLevel,
                        feAttr,
                        target.getMaxHealth(),
                        attackScale,
                        SGEXConfig.FADE_POWER_MULTIPLIER.get()
                );
                if (fadeDelta > 0.0F) {
                    EntityASMUtil.addDelta(target, -fadeDelta);
                }
            }

            if (feLevel > 0 && !isDummy && !target.isDeadOrDying()) {
                float feDamage = FantasyEndingModule.computeFantasyEndingDamage(
                        feLevel,
                        feAttr,
                        target.getMaxHealth(),
                        attackScale,
                        SGEXConfig.FANTASY_ENDING_DAMAGE_MULTIPLIER.get()
                );
                if (feDamage > 0.0F) {
                    DamageSource feSource = ModDamageSources.causeDeathFeDamage(attacker);
                    new EntityActuallyHurt(target).actuallyHurt(feSource, feDamage, true);
                }
            }

            if (dsLevel > 0 && !target.isDeadOrDying()) {
                float dsDamage = (4.0F * dsLevel + dsAttr * 0.25F) * Math.max(0.2F, Math.min(1.0F, attackScale));
                if (dsDamage > 0.0F) {
                    target.hurt(ModDamageSources.causeDeathDsDamage(attacker), dsDamage);
                }
            }

            if ((dsLevel > 0 || feLevel > 0) && attacker instanceof Player player) {
                tickShockwave(player, target, feLevel > 0);
            }
        } finally {
            ATTACK_GUARD.set(false);
        }
    }

    private static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }

        int dsPieces = FantasyEndingModule.countArmorTraitPieces(entity, "dream_shadow");
        if (dsPieces > 0) {
            DamageSource source = event.getSource();
            if (source.is(DamageTypes.WITHER)
                    || source.is(DamageTypeTags.IS_FREEZING)
                    || source.is(DamageTypeTags.IS_FALL)) {
                if (dsPieces >= 4) {
                    event.setCanceled(true);
                    return;
                }
                event.setAmount(event.getAmount() * (1.0F - 0.25F * dsPieces));
            }
        }

        int runicPieces = FantasyEndingModule.countRunicShieldPieces(entity);
        if (runicPieces >= 4
                && entity.getHealth() <= entity.getMaxHealth() * 0.5F
                && event.getSource().getDirectEntity() instanceof Projectile) {
            event.setCanceled(true);
        }
    }

    private static void onLivingDeath(LivingDeathEvent event) {
        if (!SGEXConfig.LAST_STAND_ENABLED.get()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) {
            return;
        }
        int pieces = FantasyEndingModule.countLastStandPieces(player);
        if (pieces > 0 && tryTriggerLastStand(player, pieces)) {
            event.setCanceled(true);
        }
    }

    private static void onPlayerTickPost(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }

        int runicPieces = FantasyEndingModule.countRunicShieldPieces(player);
        if (runicPieces > 0) {
            FantasyEndingModule.RunicShieldProfile profile = FantasyEndingModule.runicShieldProfile(
                    runicPieces,
                    SGEXConfig.RUNIC_SHIELD_MAX_RESISTANCE.get()
            );
            if (profile.active()) {
                if (player.tickCount % 10 == 0) {
                    IRunicShieldCapability shield = ModCapabilities.getCapability(player, ModCapabilities.FE_SHIELD_EC);
                    if (shield != null) {
                        shield.setMaxLifeTime(1 + 1024 * 20);
                        shield.setPerCooldowns(profile.cooldownTicks());
                        shield.setDamageResistance(profile.damageResistance());
                        shield.setOutResistance(profile.outResistance());
                        shield.setSpawnRunic(false);
                        shield.setLevel((short) Math.max(shield.getLevel(), 1000 * profile.pieces()));
                    }
                }
                if (profile.restoresHealthDelta()) {
                    recoverHealthDelta(player);
                }
            }
        }

        int dsPieces = FantasyEndingModule.countArmorTraitPieces(player, "dream_shadow");
        if (dsPieces > 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(0.015F * dsPieces);
        }

        int feArmorPieces = FantasyEndingModule.countArmorTraitPieces(player, "fantasy_ending_armor");
        if (feArmorPieces > 0) {
            int interval = feArmorPieces >= 4 ? 1 : (5 - feArmorPieces) * 20;
            if (player.tickCount % interval == 0) {
                cleanseHarmfulEffects(player);
            }
        }

        if (SGEXConfig.LAST_STAND_ENABLED.get() && player instanceof ServerPlayer serverPlayer) {
            int lastStandPieces = FantasyEndingModule.countLastStandPieces(serverPlayer);
            if (lastStandPieces > 0 && (serverPlayer.isDeadOrDying() || serverPlayer.deathTime > 0)) {
                tryTriggerLastStand(serverPlayer, lastStandPieces);
            }
        }
    }

    private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        SHOCKWAVE_HITS.remove(id);
        LAST_STAND_COOLDOWN_UNTIL.remove(id);
    }

    private static boolean tryTriggerLastStand(ServerPlayer player, int pieces) {
        FantasyEndingModule.LastStandProfile profile = FantasyEndingModule.lastStandProfile(pieces);
        if (!profile.active()) {
            return false;
        }
        if (player.experienceLevel <= 0 && player.experienceProgress <= 0.0F) {
            return false;
        }

        long now = player.level().getGameTime();
        if (profile.cooldownTicks() > 0) {
            long cooldownUntil = LAST_STAND_COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
            if (now < cooldownUntil) {
                return false;
            }
            LAST_STAND_COOLDOWN_UNTIL.put(player.getUUID(), now + profile.cooldownTicks());
        }

        float baseRespawnXp = FantasyEndingArmorItem.getRespawnXP(player);
        int xpCost = Math.max(1, Math.round(baseRespawnXp * 10.0F * profile.xpCostMultiplier()));
        player.giveExperiencePoints(-xpCost);
        if (player.connection != null) {
            player.connection.send(new ClientboundSetExperiencePacket(
                    player.experienceProgress,
                    player.totalExperience,
                    player.experienceLevel
            ));
        }

        float targetHealth = Math.max(
                profile.minimumReviveHealth(),
                Math.min(player.getMaxHealth(), Math.max(baseRespawnXp, player.getMaxHealth() * profile.reviveHealthRatio()))
        );
        EntityASMUtil.setHealthDelta(player, 0.0F);
        player.setHealth(targetHealth);
        player.deathTime = 0;
        if (profile.cleanseDebuffs()) {
            cleanseHarmfulEffects(player);
        }
        player.level().playSound(
                null,
                player.blockPosition(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                1.5F,
                0.8F
        );
        return true;
    }

    private static void tickShockwave(Player player, LivingEntity primaryTarget, boolean enhanced) {
        int hits = SHOCKWAVE_HITS.merge(player.getUUID(), 1, Integer::sum);
        if (hits < 7) {
            return;
        }
        SHOCKWAVE_HITS.put(player.getUUID(), 0);

        double radius = enhanced ? 16.0D : 12.0D;
        float damage = enhanced ? 42.0F : 18.0F;
        List<Entity> nearby = player.level().getEntities(
                player,
                primaryTarget.getBoundingBox().inflate(radius, radius * 0.5D, radius),
                entity -> entity instanceof LivingEntity living && living.isAlive() && living != player
        );
        for (Entity entity : nearby) {
            LivingEntity living = (LivingEntity) entity;
            Vec3 push = living.position().subtract(player.position()).normalize().scale(0.35D);
            living.setDeltaMovement(living.getDeltaMovement().add(push.x, 0.15D, push.z));
            living.invulnerableTime = 0;
            living.hurt(player.damageSources().indirectMagic(player, player), damage);
        }
        player.level().playSound(
                null,
                primaryTarget.blockPosition(),
                SoundEvents.TRIDENT_HIT,
                SoundSource.PLAYERS,
                1.0F,
                1.1F
        );
    }

    private static void recoverHealthDelta(LivingEntity living) {
        float delta = EntityASMUtil.getHealthDelta(living);
        if (delta <= -1.0F) {
            EntityASMUtil.addDelta(living, 0.1F);
        } else if (delta >= 1.0F) {
            EntityASMUtil.addDelta(living, -0.1F);
        } else if (Math.abs(delta) > 0.0F) {
            EntityASMUtil.setHealthDelta(living, 0.0F);
        }
    }

    private static void cleanseHarmfulEffects(LivingEntity living) {
        List<MobEffectInstance> effects = new ArrayList<>(living.getActiveEffects());
        for (MobEffectInstance effect : effects) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                living.removeEffect(effect.getEffect());
            }
        }
    }

    private static ItemStack resolveAttackingGear(LivingEntity attacker) {
        ItemStack main = attacker.getMainHandItem();
        if (hasFantasyAttackEffect(main)) {
            return main;
        }
        ItemStack off = attacker.getOffhandItem();
        if (hasFantasyAttackEffect(off)) {
            return off;
        }
        return ItemStack.EMPTY;
    }

    private static boolean hasFantasyAttackEffect(ItemStack stack) {
        if (!CoreHelper.isSilentGearItem(stack) || isArmor(stack)) {
            return false;
        }
        return FantasyEndingModule.effectiveFantasyEndingDamageLevel(stack) > 0
                || FantasyEndingModule.effectiveFadePowerLevel(stack) > 0
                || CoreEffectHandlers.effectiveTraitLevel(stack, "dream_shadow") > 0;
    }

    private static float attributeValue(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute) {
        return entity.getAttributes().hasAttribute(attribute) ? (float) entity.getAttributeValue(attribute) : 0.0F;
    }

    private static boolean isArmor(ItemStack stack) {
        return stack.getItem() instanceof GearItem gearItem && gearItem.getGearType().matches(GearTypes.ARMOR.get());
    }

    private static EquipmentSlotGroup armorSlotGroup(ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem armorItem) {
            return EquipmentSlotGroup.bySlot(armorItem.getEquipmentSlot());
        }
        if (stack.getItem() instanceof GearItem gearItem) {
            if (gearItem.getGearType().matches(GearTypes.HELMET.get())) {
                return EquipmentSlotGroup.HEAD;
            }
            if (gearItem.getGearType().matches(GearTypes.CHESTPLATE.get())) {
                return EquipmentSlotGroup.CHEST;
            }
            if (gearItem.getGearType().matches(GearTypes.LEGGINGS.get())) {
                return EquipmentSlotGroup.LEGS;
            }
            if (gearItem.getGearType().matches(GearTypes.BOOTS.get())) {
                return EquipmentSlotGroup.FEET;
            }
        }
        return EquipmentSlotGroup.ARMOR;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
    }
}
