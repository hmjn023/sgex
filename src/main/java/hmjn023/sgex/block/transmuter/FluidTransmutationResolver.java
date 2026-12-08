package hmjn023.sgex.block.transmuter;

import hmjn023.sgex.config.SGEXConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared cached resolver mapping source fluids to their next tag-compatible transmutation target.
 */
public final class FluidTransmutationResolver {
    private static final Map<Fluid, Optional<Fluid>> CACHE = new ConcurrentHashMap<>();
    private static volatile List<String> cachedPatterns = List.of();
    private static volatile List<String> cachedExcludes = List.of();

    private FluidTransmutationResolver() {
    }

    public static void invalidate() {
        CACHE.clear();
    }

    public static Optional<Fluid> nextCompatibleFluid(Fluid source) {
        if (source == null || source == Fluids.EMPTY) {
            return Optional.empty();
        }
        List<String> patterns = List.copyOf(SGEXConfig.FLUID_TRANSMUTER_PATTERNS.get());
        List<String> excludes = List.copyOf(SGEXConfig.FLUID_TRANSMUTER_EXCLUDE_PATTERNS.get());
        if (!patterns.equals(cachedPatterns) || !excludes.equals(cachedExcludes)) {
            CACHE.clear();
            cachedPatterns = patterns;
            cachedExcludes = excludes;
        }
        return CACHE.computeIfAbsent(source, fluid -> computeNext(fluid, patterns, excludes));
    }

    private static Optional<Fluid> computeNext(Fluid source, List<String> patterns, List<String> excludes) {
        if (isExcludedFluid(source)) {
            return Optional.empty();
        }
        List<TagKey<Fluid>> tags = BuiltInRegistries.FLUID.wrapAsHolder(source).tags()
                .filter(tag -> matchesAny(patterns, tag.location()))
                .filter(tag -> !matchesAny(excludes, tag.location()))
                .sorted(Comparator.comparing(TagKey::location))
                .toList();
        for (TagKey<Fluid> tag : tags) {
            List<Fluid> fluids = BuiltInRegistries.FLUID.getTag(tag)
                    .map(holders -> holders.stream()
                            .map(Holder::value)
                            .filter(fluid -> !isExcludedFluid(fluid))
                            .distinct()
                            .sorted(Comparator.comparing(BuiltInRegistries.FLUID::getKey))
                            .toList())
                    .orElse(List.of());
            if (fluids.size() < 2) {
                continue;
            }
            int index = fluids.indexOf(source);
            if (index >= 0) {
                return Optional.of(fluids.get((index + 1) % fluids.size()));
            }
        }
        return Optional.empty();
    }

    public static boolean isExcludedFluid(Fluid fluid) {
        return !fluid.isSource(fluid.defaultFluidState())
                || fluid == Fluids.WATER
                || fluid == Fluids.FLOWING_WATER
                || fluid == Fluids.LAVA
                || fluid == Fluids.FLOWING_LAVA
                || BuiltInRegistries.FLUID.wrapAsHolder(fluid).is(FluidTags.WATER)
                || BuiltInRegistries.FLUID.wrapAsHolder(fluid).is(FluidTags.LAVA);
    }

    private static boolean matchesAny(List<String> prefixes, ResourceLocation tagId) {
        String value = tagId.toString();
        return prefixes.stream().anyMatch(value::startsWith);
    }
}
