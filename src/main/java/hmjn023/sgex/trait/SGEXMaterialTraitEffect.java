package hmjn023.sgex.trait;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.registry.SGEXRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.entity.PartEntity;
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
        return switch (effect.getPath()) {
            case "afloat" -> (attacker.isPassenger() || attacker.getVehicle() != null)
                    ? damage + 5.0F
                    : damage;
            case "dungeon_master" -> attacker.level().canSeeSky(attacker.blockPosition())
                    ? damage
                    : damage + 5.0F;
            case "telescope" -> TraitAttackDamageContext.isMeleeOrUnspecified()
                    ? telescopeMeleeDamage(TraitAttackDamageContext.baseDamageOr(damage), level,
                            canSeeStars(attacker, 0))
                    : damage;
            case "lacerating" -> {
                target.addEffect(new MobEffectInstance(
                        MobEffects.POISON,
                        40 * level,
                        Math.max(0, level - 1)
                ));
                yield damage;
            }
            case "blazing_fortune" -> {
                target.igniteForSeconds(800.0F);
                yield damage;
            }
            default -> damage;
        };
    }

    @Override
    public float onEntityIncomingDamage(
            ItemStack gear,
            int level,
            LivingEntity wearer,
            DamageSource source,
            float currentDamage,
            float originalDamage
    ) {
        return switch (effect.getPath()) {
            case "condensing" -> {
                if (!wearer.level().isClientSide
                        && wearer.getRandom().nextFloat() < SGEXConfig.CONDENSING_DROP_PROBABILITY.get()) {
                    dropOptionalItem(wearer, NEUTRON_PILE, 1.0F);
                }
                yield currentDamage;
            }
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
                yield currentDamage;
            }
            default -> currentDamage;
        };
    }

    @Override
    public void onGetAttributeModifiers(TraitActionContext context, ItemAttributeModifiers.Builder builder) {
        ItemStack gear = context.gear();
        int level = context.traitLevel();
        if (effect.getPath().equals("transcendental") && gear.getItem() instanceof GearItem gearItem) {
            // TiCEX assigns independent UUIDs for each equipment slot, including both hands.
            addTranscendentalAttribute(builder, EquipmentSlotGroup.MAINHAND, level);
            addTranscendentalAttribute(builder, EquipmentSlotGroup.OFFHAND, level);
            EquipmentSlotGroup armorSlot = armorSlotGroup(gearItem.getGearType());
            if (armorSlot != null) {
                addTranscendentalAttribute(builder, armorSlot, level);
            }
        }
    }

    private static void addTranscendentalAttribute(ItemAttributeModifiers.Builder builder,
                                                    EquipmentSlotGroup slot, int level) {
        ResourceLocation modifierId = ResourceLocation.fromNamespaceAndPath(
                SGEX.MODID, "transcendental_damage_taken_" + slot.getSerializedName());
        builder.add(SGEXRegistries.DAMAGE_TAKEN,
                new AttributeModifier(modifierId, -0.25D * level, AttributeModifier.Operation.ADD_VALUE), slot);
    }

    @Override
    public int onDurabilityDamage(TraitActionContext context, int damage) {
        return switch (effect.getPath()) {
            case "cosmic_unbreakable", "mekanic" -> 0;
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

    /** TiCEX's Telescope returns a multiplier of the base, rather than the preceding modifier's value. */
    public static float telescopeMeleeDamage(float baseDamage, int level, boolean canSeeStars) {
        return canSeeStars ? baseDamage * (1.0F + 0.1F * level) : baseDamage;
    }

    public static boolean canSeeStars(LivingEntity entity, int starchargedLevel) {
        return entity.level().isNight()
                && !entity.level().isRaining()
                && entity.level().canSeeSky(entity.getOnPos());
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

    /** Apply the same infinity damage source to normal and multipart targets. */
    public static void inflictInfinityDamage(LivingEntity attacker, Entity target) {
        if (!(attacker.level() instanceof ServerLevel level) || target == null || !target.isAlive()) {
            return;
        }
        Entity resolved = target instanceof PartEntity<?> part ? part.getParent() : target;
        if (resolved instanceof Player player && player.getServer() != null && !player.getServer().isPvpAllowed()) {
            return;
        }
        if (resolved instanceof LivingEntity victim) {
            sweepWithAvaritia(attacker, resolved);
            ResourceKey<net.minecraft.world.damagesource.DamageType> infinity = ResourceKey.create(
                    Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("avaritia", "infinity")
            );
            DamageSource source = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolder(infinity)
                    .map(type -> new DamageSource(type, victim, attacker))
                    .orElseGet(() -> attacker.damageSources().genericKill());
            if (attacker instanceof Player player) {
                // Let the normal death pipeline handle loot and XP exactly once.
                victim.setLastHurtByPlayer(player);
            }
            victim.setInvulnerable(false);
            victim.setHealth(0.0F);
            victim.die(source);
            if (victim.isDeadOrDying()) {
                victim.setPose(Pose.DYING);
            }
        } else {
            resolved.killedEntity(level, attacker);
            resolved.kill();
            level.broadcastEntityEvent(resolved, (byte) 3);
        }
    }

    private static void sweepWithAvaritia(LivingEntity attacker, Entity target) {
        if (!net.neoforged.fml.ModList.get().isLoaded("avaritia")) {
            return;
        }
        try {
            Class<?> toolUtils = Class.forName("committee.nova.mods.avaritia.util.ToolUtils");
            toolUtils.getMethod("sweepAttack", net.minecraft.world.level.Level.class, LivingEntity.class, Entity.class)
                    .invoke(null, attacker.level(), attacker, target);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Re:Avaritia is optional, and some releases omit its sweep helper.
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
