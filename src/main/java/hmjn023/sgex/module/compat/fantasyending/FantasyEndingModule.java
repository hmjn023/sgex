package hmjn023.sgex.module.compat.fantasyending;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

/** Optional Fantasy Ending / Fantasy Construct bridge for Silent Gear equipment. */
public final class FantasyEndingModule implements SGEXModule {
    public static final String MOD_ID = "fantasy_ending";
    public static final int MAX_EFFECTIVE_ATTACK_LEVEL = 7;

    public static final ResourceLocation FANTASY_ENDING_DAMAGE_FAMILY = id("fantasy_ending_damage");
    public static final ResourceLocation FADE_POWER_FAMILY = id("fade_power");
    public static final ResourceLocation RUNIC_SHIELD_FAMILY = id("runic_shield");
    public static final ResourceLocation LAST_STAND_FAMILY = id("last_stand");

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);

    public static final DeferredHolder<Item, Item> FANTASY_ENDING_DAMAGE_CORE = ITEMS.register(
            "fantasy_ending_damage_core",
            () -> new GroupACompatCoreItem(
                    new Item.Properties(),
                    "fantasy_ending_damage",
                    1,
                    GroupACompatCoreItem.Target.ANY
            )
    );
    public static final DeferredHolder<Item, Item> FADE_POWER_CORE = ITEMS.register(
            "fade_power_core",
            () -> new GroupACompatCoreItem(
                    new Item.Properties(),
                    "fade_power",
                    1,
                    GroupACompatCoreItem.Target.ANY
            )
    );
    public static final DeferredHolder<Item, Item> RUNIC_SHIELD_CORE = ITEMS.register(
            "runic_shield_core",
            () -> new GroupACompatCoreItem(
                    new Item.Properties(),
                    "runic_shield",
                    1,
                    GroupACompatCoreItem.Target.ARMOR
            )
    );
    public static final DeferredHolder<Item, Item> LAST_STAND_CORE = ITEMS.register(
            "last_stand_core",
            () -> new GroupACompatCoreItem(
                    new Item.Properties(),
                    "last_stand",
                    1,
                    GroupACompatCoreItem.Target.ARMOR
            )
    );

    public static final SGEXModuleRegistry.ModuleSpec SPEC = new SGEXModuleRegistry.ModuleSpec(
            MOD_ID,
            Set.of(MOD_ID),
            null,
            FantasyEndingModule.class.getName()
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        ITEMS.register(modEventBus);
        if (ModList.get().isLoaded(MOD_ID)) {
            FantasyEndingApiBridge.initialize(modEventBus, neoForgeEventBus);
        }
    }

    public static void afterExternalHit(LivingEntity attacker, ItemStack gear, LivingEntity target) {
        if (ModList.get().isLoaded(MOD_ID)) FantasyEndingApiBridge.applyAttack(attacker, gear, target);
    }

    public static int effectiveFantasyEndingDamageLevel(ItemStack gear) {
        if (!CoreHelper.isSilentGearItem(gear)) {
            return 0;
        }
        int traitLevel = CoreEffectHandlers.effectiveTraitLevel(gear, "fantasy_ending_damage");
        int coreLevel = CoreEffectHandlers.level(gear, FANTASY_ENDING_DAMAGE_FAMILY);
        return Math.min(MAX_EFFECTIVE_ATTACK_LEVEL, traitLevel + coreLevel);
    }

    public static int effectiveFadePowerLevel(ItemStack gear) {
        if (!CoreHelper.isSilentGearItem(gear)) {
            return 0;
        }
        int traitLevel = CoreEffectHandlers.effectiveTraitLevel(gear, "fade_power");
        int coreLevel = CoreEffectHandlers.level(gear, FADE_POWER_FAMILY);
        return Math.min(MAX_EFFECTIVE_ATTACK_LEVEL, traitLevel + coreLevel);
    }

    public static boolean hasRunicShield(ItemStack armor) {
        if (!CoreHelper.isSilentGearItem(armor)) {
            return false;
        }
        return CoreEffectHandlers.has(armor, RUNIC_SHIELD_FAMILY)
                || CoreEffectHandlers.effectiveTraitLevel(armor, "runic_shield") > 0;
    }

    public static boolean hasLastStand(ItemStack armor) {
        if (!CoreHelper.isSilentGearItem(armor)) {
            return false;
        }
        return CoreEffectHandlers.has(armor, LAST_STAND_FAMILY)
                || CoreEffectHandlers.effectiveTraitLevel(armor, "last_stand") > 0;
    }

    public static int countRunicShieldPieces(LivingEntity entity) {
        if (hasReconstructedEndingSet(entity)) return ARMOR_SLOTS.length;
        int count = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (hasRunicShield(entity.getItemBySlot(slot))) {
                count++;
            }
        }
        return count;
    }

    public static int countLastStandPieces(LivingEntity entity) {
        if (hasReconstructedEndingSet(entity)) return ARMOR_SLOTS.length;
        int count = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (hasLastStand(entity.getItemBySlot(slot))) {
                count++;
            }
        }
        return count;
    }

    public static int countArmorTraitPieces(LivingEntity entity, String traitPath) {
        if (traitPath.equals("fantasy_ending_armor") && hasReconstructedEndingSet(entity)) return ARMOR_SLOTS.length;
        int count = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (CoreHelper.isSilentGearItem(stack) && CoreEffectHandlers.effectiveTraitLevel(stack, traitPath) > 0) {
                count++;
            }
        }
        return count;
    }

    private static boolean hasReconstructedEndingSet(LivingEntity entity) {
        return ModList.get().isLoaded(MOD_ID) && FantasyEndingApiBridge.hasReconstructedEndingSet(entity, ARMOR_SLOTS);
    }

    public static RunicShieldProfile runicShieldProfile(int pieces, double maxResistance) {
        int clamped = Math.max(0, Math.min(4, pieces));
        if (clamped == 0 || maxResistance <= 0.0D) {
            return RunicShieldProfile.NONE;
        }
        float resistance = (float) (maxResistance * (clamped / 4.0D));
        float outResistance = 0.05F + 0.05F * clamped;
        int cooldown = switch (clamped) {
            case 1 -> 60;
            case 2 -> 40;
            case 3 -> 30;
            default -> 20;
        };
        return new RunicShieldProfile(clamped, resistance, outResistance, cooldown, clamped >= 4);
    }

    public static LastStandProfile lastStandProfile(int pieces) {
        int clamped = Math.max(0, Math.min(4, pieces));
        return switch (clamped) {
            case 1 -> new LastStandProfile(1, 400, 2.0F, 0.25F, 4.0F, false);
            case 2 -> new LastStandProfile(2, 200, 1.5F, 0.40F, 6.0F, false);
            case 3 -> new LastStandProfile(3, 80, 1.2F, 0.60F, 8.0F, false);
            case 4 -> new LastStandProfile(4, 0, 1.0F, 0.80F, 12.0F, true);
            default -> LastStandProfile.NONE;
        };
    }

    public static float computeFantasyEndingDamage(
            int level,
            float feDamageAttribute,
            float targetMaxHealth,
            float attackScale,
            double configMultiplier
    ) {
        if (level <= 0 || configMultiplier <= 0.0D) {
            return 0.0F;
        }
        float scale = Math.max(0.2F, Math.min(1.0F, attackScale));
        float base = 6.0F + 4.0F * level + Math.max(0.0F, feDamageAttribute) * 0.15F
                + Math.max(0.0F, targetMaxHealth) * (0.004F * level);
        return (float) (base * scale * configMultiplier);
    }

    public static float computeFadePowerDelta(
            int level,
            float feDamageAttribute,
            float targetMaxHealth,
            float attackScale,
            double configMultiplier
    ) {
        if (level <= 0 || configMultiplier <= 0.0D) {
            return 0.0F;
        }
        float scale = Math.max(0.2F, Math.min(1.0F, attackScale));
        float base = 4.0F + 3.0F * level + Math.max(0.0F, feDamageAttribute) * 0.10F
                + Math.max(0.0F, targetMaxHealth) * (0.003F * level);
        return (float) (base * scale * configMultiplier);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
    }

    public record RunicShieldProfile(
            int pieces,
            float damageResistance,
            float outResistance,
            int cooldownTicks,
            boolean restoresHealthDelta
    ) {
        public static final RunicShieldProfile NONE = new RunicShieldProfile(0, 0.0F, 0.0F, 0, false);

        public boolean active() {
            return pieces > 0 && damageResistance > 0.0F;
        }
    }

    public record LastStandProfile(
            int pieces,
            int cooldownTicks,
            float xpCostMultiplier,
            float reviveHealthRatio,
            float minimumReviveHealth,
            boolean cleanseDebuffs
    ) {
        public static final LastStandProfile NONE = new LastStandProfile(0, 0, 0.0F, 0.0F, 0.0F, false);

        public boolean active() {
            return pieces > 0;
        }
    }
}
