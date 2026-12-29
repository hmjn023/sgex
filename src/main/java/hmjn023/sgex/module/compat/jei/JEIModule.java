package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.block.transmuter.FluidTransmutationResolver;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Client-only recipe index and runtime bridge for JEI integration. */
public final class JEIModule implements SGEXModule {
    public static final ResourceLocation FLUID_TRANSMUTATION_CATEGORY =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "fluid_transmutation");
    public static final SGEXModuleRegistry.ModuleSpec SPEC = new SGEXModuleRegistry.ModuleSpec(
            "jei", Set.of("jei"), Dist.CLIENT, JEIModule.class.getName()
    );
    private static final List<ResourceLocation> SGEX_RECIPE_IDS = List.of(
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "fluid_transmutation"),
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "core_installation"),
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "core_removal"),
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "core/embossment_installation")
    );
    private static volatile Object jeiRuntime;
    static Object runtime() { return jeiRuntime; }

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        // JEI discovers SGEXJeiPlugin via @JeiPlugin when JEI is present.
    }

    public static void bindRuntime(Object runtime) {
        jeiRuntime = runtime;
    }

    public static List<ResourceLocation> indexedRecipeIds() {
        return SGEX_RECIPE_IDS;
    }

    public static List<FluidTransmutationRecipe> fluidTransmutationRecipes() {
        List<? extends String> includePrefixes = SGEXConfig.FLUID_TRANSMUTER_PATTERNS.get();
        List<? extends String> excludePrefixes = SGEXConfig.FLUID_TRANSMUTER_EXCLUDE_PATTERNS.get();
        List<FluidTransmutationRecipe> recipes = new ArrayList<>();
        // Each source fluid has one actual target: the resolver picks the first
        // matching tag in sorted order, rather than one result for every tag.
        Set<Fluid> indexedSources = new HashSet<>();
        int amount = 20;
        int energyCost = SGEXConfig.TRANSMUTER_ENERGY_COST.get();

        BuiltInRegistries.FLUID.getTags().forEach(pair -> {
            ResourceLocation tagId = pair.getFirst().location();
            String tagName = tagId.toString();
            boolean included = includePrefixes.stream().anyMatch(tagName::startsWith);
            boolean excluded = excludePrefixes.stream().anyMatch(tagName::startsWith);
            if (!included || excluded) {
                return;
            }
            List<Fluid> fluids = pair.getSecond().stream()
                    .map(holder -> holder.value())
                    .filter(fluid -> fluid != Fluids.EMPTY && !FluidTransmutationResolver.isExcludedFluid(fluid))
                    .distinct()
                    .sorted(Comparator.comparing(fluid -> BuiltInRegistries.FLUID.getKey(fluid).toString()))
                    .toList();
            if (fluids.size() < 2) {
                return;
            }
            for (int i = 0; i < fluids.size(); i++) {
                Fluid input = fluids.get(i);
                Fluid output = fluids.get((i + 1) % fluids.size());
                ResourceLocation inputId = BuiltInRegistries.FLUID.getKey(input);
                ResourceLocation outputId = BuiltInRegistries.FLUID.getKey(output);
                if (inputId != null && outputId != null
                        && FluidTransmutationResolver.nextCompatibleFluid(input).filter(output::equals).isPresent()
                        && indexedSources.add(input)) {
                    recipes.add(new FluidTransmutationRecipe(tagId, inputId, outputId, amount, energyCost));
                }
            }
        });
        return List.copyOf(recipes);
    }

    public static boolean showFluidTransmutationCategory() {
        Object runtime = jeiRuntime;
        if (runtime == null || !ModList.get().isLoaded("jei")) {
            return false;
        }
        return JeiRuntimeBridge.showFluidTransmutationCategory(runtime);
    }

    public record FluidTransmutationRecipe(
            ResourceLocation tagId,
            ResourceLocation inputFluid,
            ResourceLocation outputFluid,
            int amount,
            int energyCost
    ) {
    }
}
