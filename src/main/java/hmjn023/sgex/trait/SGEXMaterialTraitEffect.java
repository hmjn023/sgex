package hmjn023.sgex.trait;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.registry.SGEXRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.state.BlockState;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.api.traits.TraitActionContext;
import net.silentchaos512.gear.api.traits.TraitEffect;
import net.silentchaos512.gear.api.traits.TraitEffectType;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.material.modifier.StarchargedMaterialModifier;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.gear.GearTypes;
import net.silentchaos512.gear.setup.gear.MaterialModifiers;
import net.silentchaos512.gear.util.GearData;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public final class SGEXMaterialTraitEffect extends TraitEffect {
    public static final MapCodec<SGEXMaterialTraitEffect> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(ResourceLocation.CODEC.fieldOf("effect").forGetter(SGEXMaterialTraitEffect::effect))
                    .apply(instance, SGEXMaterialTraitEffect::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, SGEXMaterialTraitEffect> STREAM_CODEC =
            StreamCodec.composite(
                    ResourceLocation.STREAM_CODEC,
                    SGEXMaterialTraitEffect::effect,
                    SGEXMaterialTraitEffect::new
            );

    private static final ResourceLocation NEUTRON_PILE = ResourceLocation.fromNamespaceAndPath(
            "avaritia",
            "neutron_pile"
    );
    private static final ResourceLocation MOB_SOUL = ResourceLocation.fromNamespaceAndPath(
            "draconicevolution",
            "mob_soul"
    );
    private static final ThreadLocal<Boolean> AFTERSHOCK_GUARD = ThreadLocal.withInitial(() -> false);

    private final ResourceLocation effect;

    public SGEXMaterialTraitEffect(ResourceLocation effect) {
        this.effect = effect;
    }

    @Override
    public TraitEffectType<?> type() {
        return SGEXTraits.MATERIAL_EFFECT.get();
    }

    @Override
    public Collection<String> getExtraWikiLines() {
        return List.of();
    }

    @Override
    public float onAttackEntity(TraitActionContext context, LivingEntity target, float damage) {
        Player attacker = context.player();
        if (attacker == null || attacker.level().isClientSide) {
            return damage;
        }

        int level = context.traitLevel();
        ItemStack gear = context.gear();
        int starcharged = getStarchargedLevel(gear);

        return switch (effect.getPath()) {
            case "deflection" -> deflect(attacker, target, damage);
            case "sassy" -> Math.max(damage, damage * 1.5F);
            case "afloat" -> (attacker.isPassenger() || attacker.getVehicle() != null)
                    ? damage + 5.0F * level
                    : damage;
            case "dungeon_master" -> attacker.level().canSeeSky(attacker.blockPosition())
                    ? damage
                    : damage + 5.0F * level;
            case "unravel" -> {
                if (attacker.getAttackStrengthScale(0.5F) >= 0.9F) {
                    unravel(target, attacker);
                }
                yield damage;
            }
            case "telescope" -> canSeeStars(attacker, starcharged)
                    ? damage * (1.0F + 0.1F * (level + starcharged))
                    : damage;
            case "planetarium" -> planetariumCritical(attacker, damage, level + starcharged);
            case "aftershock" -> {
                if (attacker.getAttackStrengthScale(0.5F) >= 0.9F && !AFTERSHOCK_GUARD.get()) {
                    float magicBonus = damage * 0.1F * level;
                    if (magicBonus > 0.0F) {
                        AFTERSHOCK_GUARD.set(true);
                        try {
                            target.hurt(attacker.damageSources().indirectMagic(attacker, attacker), magicBonus);
                        } finally {
                            AFTERSHOCK_GUARD.set(false);
                        }
                    }
                }
                yield damage;
            }
            case "dragon_force" -> damage * (1.0F + 0.2F * level);
            case "lacerating" -> {
                target.addEffect(new MobEffectInstance(
                        MobEffects.POISON,
                        40 * level,
                        Math.max(0, level - 1)
                ));
                yield damage;
            }
            case "blazing_flame" -> {
                target.igniteForSeconds(10.0F);
                yield damage;
            }
            case "blazing_fortune" -> {
                target.igniteForSeconds(40.0F);
                yield damage;
            }
            case "skullfire" -> {
                if (target.getType().is(net.minecraft.tags.EntityTypeTags.SKELETONS)
                        && target.getHealth() <= damage) {
                    target.spawnAtLocation(Items.WITHER_SKELETON_SKULL);
                }
                yield damage;
            }
            case "soul_rending" -> {
                if (target.getHealth() <= damage) {
                    dropOptionalItem(target, MOB_SOUL, Math.min(1.0F, 0.05F * level));
                }
                yield damage;
            }
            case "omnipotence" -> omnipotentHit(attacker, target, damage);
            case "rebirth" -> damage * (1.0F + 0.05F * level);
            case "overcasting" -> damage + 2.0F * level;
            case "incomparable" -> damage * (1.0F + 0.05F * level);
            default -> damage;
        };
    }

    @Override
    public float onEntityIncomingDamage(
            ItemStack gear,
            int level,
            LivingEntity wearer,
            DamageSource source,
            float amount,
            float newAmount
    ) {
        return switch (effect.getPath()) {
            case "transcendental" -> {
                if (SGEXTraitEventHandlers.hasFullTranscendental(wearer)
                        && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                    yield 0.0F;
                }
                yield newAmount * Math.max(0.0F, 1.0F - 0.25F * level);
            }
            case "condensing" -> {
                if (!wearer.level().isClientSide
                        && wearer.getRandom().nextFloat() < SGEXConfig.CONDENSING_DROP_PROBABILITY.get()) {
                    dropOptionalItem(wearer, NEUTRON_PILE, 1.0F);
                }
                yield newAmount;
            }
            case "telescope" -> {
                int starcharged = getStarchargedLevel(gear);
                yield canSeeStars(wearer, starcharged)
                        ? newAmount * Math.max(0.4F, 1.0F - 0.1F * (level + starcharged))
                        : newAmount;
            }
            case "afloat" -> (wearer.isPassenger() || wearer.getVehicle() != null)
                    ? newAmount * Math.max(0.4F, 1.0F - 0.15F * level)
                    : newAmount;
            case "dungeon_master" -> !wearer.level().canSeeSky(wearer.blockPosition())
                    ? newAmount * Math.max(0.4F, 1.0F - 0.15F * level)
                    : newAmount;
            case "sassy" -> newAmount * Math.max(0.5F, 1.0F - 0.1F * level);
            case "lacerating" -> {
                if (!wearer.level().isClientSide
                        && source.getEntity() instanceof LivingEntity attacker
                        && attacker != wearer) {
                    attacker.addEffect(new MobEffectInstance(
                            MobEffects.POISON,
                            40 * level,
                            Math.max(0, level - 1)
                    ));
                }
                yield newAmount;
            }
            case "blazing_flame" -> {
                if (!wearer.level().isClientSide
                        && source.getEntity() instanceof LivingEntity attacker
                        && attacker != wearer) {
                    attacker.igniteForSeconds(5.0F * level);
                }
                if (source.is(DamageTypeTags.IS_FIRE)) {
                    wearer.clearFire();
                    yield 0.0F;
                }
                yield newAmount;
            }
            case "aftershock" -> {
                if (!wearer.level().isClientSide
                        && !source.is(Tags.DamageTypes.IS_MAGIC)
                        && !AFTERSHOCK_GUARD.get()
                        && source.getEntity() instanceof LivingEntity attacker
                        && attacker != wearer) {
                    float magicRetaliation = Math.max(1.0F, amount * 0.1F * level);
                    AFTERSHOCK_GUARD.set(true);
                    try {
                        attacker.hurt(wearer.damageSources().indirectMagic(wearer, wearer), magicRetaliation);
                    } finally {
                        AFTERSHOCK_GUARD.set(false);
                    }
                }
                yield newAmount;
            }
            case "rebirth" -> newAmount * Math.max(0.8F, 1.0F - 0.05F * level);
            default -> newAmount;
        };
    }

    @Override
    public void onGetAttributeModifiers(TraitActionContext context, ItemAttributeModifiers.Builder builder) {
        ItemStack gear = context.gear();
        int level = context.traitLevel();
        if (effect.getPath().equals("transcendental") && gear.getItem() instanceof GearItem gearItem) {
            EquipmentSlotGroup slotGroup = armorSlotGroup(gearItem.getGearType());
            if (slotGroup != null) {
                ResourceLocation modifierId = ResourceLocation.fromNamespaceAndPath(
                        SGEX.MODID,
                        "transcendental_damage_taken_" + slotGroup.getSerializedName()
                );
                builder.add(
                        SGEXRegistries.DAMAGE_TAKEN,
                        new AttributeModifier(modifierId, -0.25D * level, AttributeModifier.Operation.ADD_VALUE),
                        slotGroup
                );
            }
        }
    }

    @Override
    public int onDurabilityDamage(TraitActionContext context, int damage) {
        return switch (effect.getPath()) {
            case "cosmic_unbreakable", "mekanic" -> 0;
            case "rebirth" -> context.player() != null && context.player().getRandom().nextFloat() < 0.2F
                    ? 0
                    : damage;
            default -> damage;
        };
    }

    @Override
    public float getMiningSpeedModifier(int level, BlockState state) {
        return effect.getPath().equals("omnipotence") ? Float.MAX_VALUE : 1.0F;
    }

    public ResourceLocation effect() {
        return effect;
    }

    public static int getStarchargedLevel(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof GearItem)) {
            return 0;
        }
        int maxLevel = 0;
        for (PartInstance part : GearData.getConstruction(stack).parts()) {
            for (MaterialInstance material : part.getMaterials()) {
                StarchargedMaterialModifier modifier = material.getModifier(MaterialModifiers.STARCHARGED.get());
                if (modifier != null) {
                    int chargeLevel = modifier.getChargedProperties(material).chargeLevel();
                    if (chargeLevel > maxLevel) {
                        maxLevel = chargeLevel;
                    }
                }
            }
        }
        return maxLevel;
    }

    public static boolean canSeeStars(LivingEntity entity, int starchargedLevel) {
        if (starchargedLevel >= 3) {
            return true;
        }
        if (starchargedLevel >= 2) {
            return entity.level().isNight();
        }
        if (starchargedLevel >= 1) {
            return entity.level().isNight() && entity.level().canSeeSky(entity.blockPosition());
        }
        return entity.level().isNight()
                && !entity.level().isRaining()
                && entity.level().canSeeSky(entity.blockPosition());
    }

    private static EquipmentSlotGroup armorSlotGroup(GearType gearType) {
        if (gearType.matches(GearTypes.HELMET.get())) {
            return EquipmentSlotGroup.HEAD;
        }
        if (gearType.matches(GearTypes.CHESTPLATE.get())) {
            return EquipmentSlotGroup.CHEST;
        }
        if (gearType.matches(GearTypes.LEGGINGS.get())) {
            return EquipmentSlotGroup.LEGS;
        }
        if (gearType.matches(GearTypes.BOOTS.get())) {
            return EquipmentSlotGroup.FEET;
        }
        return null;
    }

    private static float deflect(Player attacker, LivingEntity target, float damage) {
        if (target instanceof Player playerTarget
                && playerTarget.getServer() != null
                && !playerTarget.getServer().isPvpAllowed()) {
            return damage;
        }
        target.setHealth(Math.max(0.0F, target.getHealth() - damage));
        if (target.getHealth() <= 0.0F) {
            target.die(attacker.damageSources().playerAttack(attacker));
        }
        return 0.0F;
    }

    private static float omnipotentHit(Player attacker, LivingEntity target, float damage) {
        if (target instanceof Player playerTarget
                && playerTarget.getServer() != null
                && !playerTarget.getServer().isPvpAllowed()) {
            return damage;
        }
        target.setHealth(0.0F);
        target.die(attacker.damageSources().playerAttack(attacker));
        return 0.0F;
    }

    private static float planetariumCritical(Player attacker, float damage, int level) {
        int rollCount = Math.abs(4 - attacker.level().getMoonPhase()) + 1;
        return attacker.getRandom().nextInt(rollCount) < level ? Math.max(damage, damage * 1.5F) : damage;
    }

    private static void unravel(LivingEntity target, Player attacker) {
        for (EquipmentSlot slot : List.of(
                EquipmentSlot.HEAD,
                EquipmentSlot.CHEST,
                EquipmentSlot.LEGS,
                EquipmentSlot.FEET
        )) {
            ItemStack armor = target.getItemBySlot(slot);
            if (!armor.isEmpty() && attacker.getRandom().nextFloat() < 0.3F) {
                ItemEntity drop = new ItemEntity(
                        target.level(),
                        target.getX(),
                        target.getY(),
                        target.getZ(),
                        armor.copy()
                );
                if (target.level().addFreshEntity(drop)) {
                    target.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
        }
    }

    private static void dropOptionalItem(LivingEntity target, ResourceLocation itemId, float chance) {
        Optional<Item> item = BuiltInRegistries.ITEM.getOptional(itemId);
        if (item.isEmpty() || target.getRandom().nextFloat() >= chance) {
            return;
        }
        ItemStack stack = new ItemStack(item.orElseThrow());
        ItemEntity drop = new ItemEntity(target.level(), target.getX(), target.getY() + 1.0D, target.getZ(), stack);
        target.level().addFreshEntity(drop);
    }
}
