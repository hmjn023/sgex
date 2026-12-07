package hmjn023.sgex.core;

import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.traits.TraitInstance;
import net.silentchaos512.gear.util.TraitHelper;

import java.util.Optional;

/** Shared queries consumed by Core effects and the optional-mod adapters. */
public final class CoreEffectHandlers {
    private CoreEffectHandlers() {
    }

    public static int level(ItemStack gear, ResourceLocation familyId) {
        return installed(gear).entries().stream()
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
        int materialLevel = TraitHelper.getTraits(gear).stream()
                .filter(trait -> trait.getTraitId().equals(traitId))
                .mapToInt(TraitInstance::getLevel)
                .sum();
        int coreTraitLevel = traitPath.equals("mekanic") ? level(gear, traitId) : 0;
        int baseLevel = Math.max(materialLevel, coreTraitLevel);
        return embossedTrait(gear)
                .filter(trait -> trait.traitId().equals(traitId))
                .map(EmbossmentTraitData::level)
                .map(coreLevel -> Math.max(coreLevel, baseLevel))
                .orElse(baseLevel);
    }

    public static Optional<EmbossmentTraitData> embossedTrait(ItemStack gear) {
        return installed(gear).entries().stream()
                .filter(core -> core.familyId().equals(SGEXCoreDefinitions.EMBOSSMENT_FAMILY))
                .map(CoreAttachment::recoveryPayload)
                .map(EmbossmentTraitData::read)
                .flatMap(Optional::stream)
                .findFirst();
    }

    public static EvolvedProfile evolvedProfile(ItemStack gear) {
        int tier = level(gear, SGEXCoreDefinitions.EVOLVED_FAMILY);
        if (tier == 0) {
            return EvolvedProfile.NONE;
        }
        int multiplier = 1 << (2 * (tier - 1));
        int inject = level(gear, ResourceLocation.fromNamespaceAndPath("sgex", "inject"));
        return new EvolvedProfile(tier, tier * 4 + inject, tier * 3 + inject * 3, 16_000_000L * multiplier);
    }

    private static InstalledCores installed(ItemStack gear) {
        return CoreHelper.getInstalledCores(gear);
    }

    public record EvolvedProfile(int tier, int moduleSlots, int upgradeSlots, long energyCapacity) {
        public static final EvolvedProfile NONE = new EvolvedProfile(0, 0, 0, 0L);
    }
}
