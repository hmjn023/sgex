package hmjn023.sgex.module.compat.draconicevolution;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.compat.cctweaked.CCTweakedModule;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.silentchaos512.gear.api.item.GearItem;

/** Damage-source conversion shared by melee and integrations with their own attack events. */
public final class DraconicDamageSources {
    private static final ResourceLocation EVOLVED = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "evolved");

    private DraconicDamageSources() {
    }

    public static DamageSource forGear(Player player, ItemStack weapon, DamageSource original) {
        if (!ModList.get().isLoaded("draconicevolution") || !(weapon.getItem() instanceof GearItem)) {
            return original;
        }
        int evolved = CCTweakedModule.isFeatureEnabled(player, "evolved") ? CoreEffectHandlers.level(weapon, EVOLVED) : 0;
        int dragonForce = CoreEffectHandlers.effectiveTraitLevel(weapon, "dragon_force");
        if (!SGEXConfig.EASIER_DRAGON_FORCE.get()) {
            dragonForce = Math.min(dragonForce, 3);
        }
        int tier = Math.min(4, Math.max(evolved, dragonForce));
        if (tier <= 0) {
            return original;
        }
        String name = switch (tier) {
            case 1 -> "tool_draconium";
            case 2 -> "tool_wyvern";
            case 3 -> "tool_draconic";
            default -> "tool_chaotic";
        };
        ResourceKey<DamageType> key = ResourceKey.create(
                Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(SGEX.MODID, name));
        return player.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(key)
                .map(type -> new DamageSource(type, original.getDirectEntity(), original.getEntity(),
                        original.sourcePositionRaw()))
                .orElse(original);
    }

    /** Mark a TaCZ bullet's non-armor-piercing part, even when it pretends to be melee damage. */
    public static DamageSource forExternalGear(Player player, ItemStack weapon, DamageSource original) {
        return new ExternalAttackDamageSource(forGear(player, weapon, original), weapon);
    }

    public static DamageSource markExternal(DamageSource source) {
        return markExternal(source, ItemStack.EMPTY);
    }

    public static DamageSource markExternal(DamageSource source, ItemStack weapon) {
        return new ExternalAttackDamageSource(source, weapon);
    }

    public static ItemStack externalWeapon(DamageSource source) {
        return source instanceof ExternalAttackDamageSource attack ? attack.weapon : ItemStack.EMPTY;
    }

    public static void recordHit(DamageSource source) {
        if (source instanceof ExternalAttackDamageSource external) external.hit = true;
    }

    public static boolean dealtDamage(DamageSource source) {
        return source instanceof ExternalAttackDamageSource external && external.hit;
    }

    public static boolean isExternalAttack(DamageSource source) {
        return source instanceof ExternalAttackDamageSource;
    }

    private static final class ExternalAttackDamageSource extends DamageSource {
        private final ItemStack weapon;
        private boolean hit;

        private ExternalAttackDamageSource(DamageSource source, ItemStack weapon) {
            super(source.typeHolder(), source.getDirectEntity(), source.getEntity(), source.sourcePositionRaw());
            this.weapon = weapon;
        }
    }
}
