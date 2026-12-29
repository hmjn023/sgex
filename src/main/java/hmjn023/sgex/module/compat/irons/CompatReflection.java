package hmjn023.sgex.module.compat.irons;

import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.trait.SGEXTraitEventHandlers;
import hmjn023.sgex.trait.TraitAttackDamageContext;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.silentchaos512.gear.api.traits.TraitActionContext;
import net.silentchaos512.gear.gear.trait.Trait;
import net.silentchaos512.gear.setup.gear.GearProperties;
import net.silentchaos512.gear.util.GearData;
import net.silentchaos512.gear.util.TraitHelper;

import java.util.Optional;

/** Shared, optional-API-safe helpers for Phase B compatibility modules. */
public final class CompatReflection {
    private CompatReflection() {
    }

    public static Optional<ResourceLocation> itemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static boolean isItem(ItemStack stack, String namespace, String path) {
        return itemId(stack).filter(id -> id.getNamespace().equals(namespace) && id.getPath().equals(path))
                .isPresent();
    }

    public static Optional<ResourceLocation> damageTypeId(Object damageSource) {
        if (damageSource == null) {
            return Optional.empty();
        }
        for (String methodName : new String[]{"typeHolder", "type"}) {
            try {
                Object holder = damageSource.getClass().getMethod(methodName).invoke(damageSource);
                Object key = holder.getClass().getMethod("unwrapKey").invoke(holder);
                if (key instanceof Optional<?> optional && optional.isPresent()) {
                    Object resourceKey = optional.orElseThrow();
                    Object location = resourceKey.getClass().getMethod("location").invoke(resourceKey);
                    if (location instanceof ResourceLocation id) {
                        return Optional.of(id);
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Optional mods may expose different damage source wrappers across supported versions.
            }
        }
        return Optional.empty();
    }

    public static int getCustomInt(ItemStack stack, String namespace, String key, int fallback) {
        CompoundTag root = customTag(stack);
        CompoundTag data = root.getCompound("sgex");
        CompoundTag module = data.getCompound(namespace);
        return module.contains(key) ? module.getInt(key) : fallback;
    }

    public static boolean getCustomBoolean(ItemStack stack, String namespace, String key, boolean fallback) {
        CompoundTag root = customTag(stack);
        CompoundTag data = root.getCompound("sgex");
        CompoundTag module = data.getCompound(namespace);
        return module.contains(key) ? module.getBoolean(key) : fallback;
    }

    public static String getCustomString(ItemStack stack, String namespace, String key, String fallback) {
        CompoundTag root = customTag(stack);
        CompoundTag data = root.getCompound("sgex");
        CompoundTag module = data.getCompound(namespace);
        return module.contains(key) ? module.getString(key) : fallback;
    }

    public static void setCustomInt(ItemStack stack, String namespace, String key, int value) {
        updateCustomData(stack, namespace, module -> module.putInt(key, value));
    }

    public static void setCustomBoolean(ItemStack stack, String namespace, String key, boolean value) {
        updateCustomData(stack, namespace, module -> module.putBoolean(key, value));
    }

    public static void setCustomString(ItemStack stack, String namespace, String key, String value) {
        updateCustomData(stack, namespace, module -> module.putString(key, value));
    }

    private static CompoundTag customTag(ItemStack stack) {
        CustomData customData = stack == null ? null : stack.get(DataComponents.CUSTOM_DATA);
        return customData == null ? new CompoundTag() : customData.copyTag();
    }

    private static void updateCustomData(
            ItemStack stack,
            String namespace,
            java.util.function.Consumer<CompoundTag> edit
    ) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        CompoundTag root = customTag(stack);
        CompoundTag data = root.getCompound("sgex");
        CompoundTag module = data.getCompound(namespace);
        edit.accept(module);
        data.put(namespace, module);
        root.put("sgex", data);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    public static boolean matchesModSource(DamageSource source, String modId) {
        if (source == null || modId == null || modId.isEmpty()) {
            return false;
        }
        if (damageTypeId(source).filter(id -> id.getNamespace().equals(modId)).isPresent()) {
            return true;
        }
        var direct = source.getDirectEntity();
        if (direct != null) {
            ResourceLocation entityId = BuiltInRegistries.ENTITY_TYPE.getKey(direct.getType());
            if (entityId != null && entityId.getNamespace().equals(modId)) {
                return true;
            }
        }
        return false;
    }

    public static double gearAttackDamage(ItemStack gear) {
        if (!CoreHelper.isSilentGearItem(gear)) {
            return 0.0D;
        }
        return GearData.getProperties(gear).getNumber(GearProperties.ATTACK_DAMAGE, 0.0F);
    }

    public static double gearMagicDamage(ItemStack gear) {
        if (!CoreHelper.isSilentGearItem(gear)) {
            return 0.0D;
        }
        return GearData.getProperties(gear).getNumber(GearProperties.MAGIC_DAMAGE, 0.0F);
    }

    public static boolean isGearCrit(Player attacker, ItemStack gear, boolean baseCrit) {
        if (baseCrit) {
            return true;
        }
        if (attacker == null || !CoreHelper.isSilentGearItem(gear)) {
            return false;
        }
        if (CoreEffectHandlers.effectiveTraitLevel(gear, "sassy") > 0) {
            return true;
        }
        int planetarium = CoreEffectHandlers.effectiveTraitLevel(gear, "planetarium");
        if (planetarium > 0) {
            int rollCount = Math.abs(4 - attacker.level().getMoonPhase()) + 1;
            return attacker.getRandom().nextInt(rollCount) < planetarium;
        }
        return false;
    }

    public static float applyGearAttackTraits(Player attacker, ItemStack gear, LivingEntity target, float damage) {
        return applyGearAttackTraits(attacker, gear, target, damage, false);
    }

    private static float applyGearAttackTraits(Player attacker, ItemStack gear, LivingEntity target,
                                                float damage, boolean critical) {
        if (attacker == null || target == null || !CoreHelper.isSilentGearItem(gear)) {
            return damage;
        }
        float updated = TraitAttackDamageContext.withAttack(damage, true,
                () -> TraitHelper.activateTraits(gear, damage, (trait, value) -> {
                    Trait resolved = trait.getTrait();
                    return resolved == null ? value : resolved.onAttackEntity(
                            new TraitActionContext(attacker, trait, gear), target, value
                    );
                }));
        return SGEXTraitEventHandlers.applyCompatDeflection(attacker, gear, target, updated, critical);
    }

    public static float applyGearAttack(
            Player attacker,
            ItemStack gear,
            LivingEntity target,
            float baseDamage,
            boolean baseCrit
    ) {
        boolean critical = isGearCrit(attacker, gear, baseCrit);
        float damage = critical ? baseDamage * 1.5F : baseDamage;
        return applyGearAttackTraits(attacker, gear, target, damage, critical);
    }
}
