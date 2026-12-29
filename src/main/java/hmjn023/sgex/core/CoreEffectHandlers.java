package hmjn023.sgex.core;

import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.traits.TraitInstance;
import net.silentchaos512.gear.setup.gear.GearTypes;
import net.silentchaos512.gear.util.TraitHelper;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/** Shared queries consumed by Core effects and the optional-mod adapters. */
public final class CoreEffectHandlers {
    private CoreEffectHandlers() {
    }

    public static int level(ItemStack gear, ResourceLocation familyId) {
        return installed(gear).activeEntries().stream()
                .filter(core -> core.familyId().equals(familyId))
                .mapToInt(CoreAttachment::level)
                .max()
                .orElse(0);
    }

    public static boolean has(ItemStack gear, ResourceLocation familyId) {
        return level(gear, familyId) > 0;
    }

    public static int effectiveTraitLevel(ItemStack gear, String traitPath) {
        ResourceLocation traitId = ResourceLocation.fromNamespaceAndPath("sgex", traitPath);
        int materialLevel = saturatingTraitLevelSum(TraitHelper.getTraits(gear).stream()
                .filter(trait -> trait.getTraitId().equals(traitId))
                .mapToInt(TraitInstance::getLevel));
        int coreTraitLevel = traitPath.equals("mekanic") ? level(gear, traitId) : 0;
        int baseLevel = Math.max(materialLevel, coreTraitLevel);
        // TraitHelper reads GearData, whose mixin already merges every embossed trait.
        return baseLevel;
    }

    static int saturatingTraitLevelSum(IntStream levels) {
        long sum = levels.asLongStream().sum();
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, sum));
    }

    /** Retained for callers reading cores written by older versions. */
    public static Optional<EmbossmentTraitData> embossedTrait(ItemStack gear) {
        return embossedTraits(gear).stream().findFirst();
    }

    public static List<EmbossmentTraitData> embossedTraits(ItemStack gear) {
        return installed(gear).entries().stream()
                .filter(core -> core.familyId().equals(SGEXCoreDefinitions.EMBOSSMENT_FAMILY))
                .flatMap(core -> EmbossmentTraitData.readAll(core.recoveryPayload()).stream())
                .toList();
    }

    public static EvolvedProfile evolvedProfile(ItemStack gear) {
        int tier = level(gear, SGEXCoreDefinitions.EVOLVED_FAMILY);
        if (tier == 0) {
            return EvolvedProfile.NONE;
        }
        long capacity = 16_000_000L << (2 * (tier - 1));
        int extraColumn = level(gear, ResourceLocation.fromNamespaceAndPath("sgex", "inject")) > 0 ? 1 : 0;
        // Preserve the lower-tier sizes of legacy armor carrying Evolved.
        boolean armor = gear.getItem() instanceof GearItem item && item.getGearType().matches(GearTypes.ARMOR.get());
        return switch (tier) {
            case 1 -> new EvolvedProfile(tier, (armor ? 5 : 4) + extraColumn, armor ? 4 : 3, capacity);
            case 2 -> new EvolvedProfile(tier, (armor ? 6 : 5) + extraColumn, armor ? 5 : 4, capacity);
            case 3 -> new EvolvedProfile(tier, 8 + extraColumn, 6, capacity);
            default -> new EvolvedProfile(tier, 10 + extraColumn, 8, capacity);
        };
    }

    private static InstalledCores installed(ItemStack gear) {
        return CoreHelper.getInstalledCores(gear);
    }

    public record EvolvedProfile(int tier, int gridWidth, int gridHeight, long energyCapacity) {
        public static final EvolvedProfile NONE = new EvolvedProfile(0, 0, 0, 0L);
    }
}
