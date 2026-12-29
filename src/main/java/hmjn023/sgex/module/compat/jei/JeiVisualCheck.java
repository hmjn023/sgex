package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.registry.SGEXCreativeTabs;
import hmjn023.sgex.registry.SGEXDataComponents;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.silentchaos512.gear.util.GearData;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Start at visible JEI entries, then follow the ingredients JEI indexed for each recipe. */
public final class JeiVisualCheck {
    private static final Map<String, ItemStack> inputs = new HashMap<>();
    public static final List<String> STEPS = List.of("reforged_slashblade", "slashblade_blade", "slashblade_saya",
            "rod", "reforged_slashblade_blueprint", "koshirae", "catalyst_slashblade", "blitz_gun", "blitz_gun_blueprint",
            "catalyst_kinetic_gun", "reconstruction_core", "reconstruction_template");

    private JeiVisualCheck() {}

    public static void show(String path) {
        var runtime = (IJeiRuntime) JEIModule.runtime();
        var filter = runtime.getIngredientFilter();
        if (path.equals("rod")) {
            var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(
                    RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, inputs.get("rod"));
            var categories = runtime.getRecipeManager().createRecipeCategoryLookup().limitFocus(List.of(focus))
                    .get().map(category -> category.getRecipeType().getUid()).toList();
            LoggerFactory.getLogger("sgex").info("JEI route rod -> {}", categories);
            runtime.getRecipesGui().show(focus);
            return;
        }
        if (path.equals("koshirae")) {
            var blade = inputs.get("reforged_slashblade");
            var factory = runtime.getJeiHelpers().getFocusFactory();
            var manager = runtime.getRecipeManager();
            var category = manager.getRecipeCategory(RecipeTypes.ANVIL);
            for (var role : List.of(RecipeIngredientRole.OUTPUT, RecipeIngredientRole.INPUT)) {
                var focus = factory.createFocus(role, VanillaTypes.ITEM_STACK, blade);
                var recipe = manager.createRecipeLookup(RecipeTypes.ANVIL).limitFocus(List.of(focus)).get()
                        .filter(r -> r.getRightInputs().stream().anyMatch(item -> BuiltInRegistries.ITEM
                                .getKey(item.getItem()).getPath().equals("catalyst_slashblade")))
                        .findFirst().orElseThrow(() -> new IllegalStateException("Missing Koshirae " + role));
                inputs.put("catalyst_slashblade", recipe.getRightInputs().getFirst());
                LoggerFactory.getLogger("sgex").info("JEI route {} -> {}", role, recipe.getUid());
                if (role == RecipeIngredientRole.INPUT) {
                    runtime.getRecipesGui().showRecipes(category, List.of(recipe), List.of(focus));
                }
            }
            return;
        }
        var stack = inputs.get(path);
        if (stack == null) {
            if (!path.equals("reforged_slashblade") && !path.equals("blitz_gun")) {
                throw new IllegalStateException("JEI input missing: " + path);
            }
            String name = Component.translatable("item.sgex." + path).getString();
            filter.setFilterText(name);
            var creative = SGEXCreativeTabs.SGEX_TAB.get().getDisplayItems().stream()
                    .filter(item -> BuiltInRegistries.ITEM.getKey(item.getItem()).toString().equals("sgex:" + path))
                    .findFirst().orElseThrow(() -> new IllegalStateException("Creative entry missing: " + path));
            if (GearData.getConstruction(creative).parts().isEmpty()
                    || creative.has(SGEXDataComponents.RECONSTRUCTION_CATALYST.get()) != path.equals("blitz_gun")
                    || hasExampleLabel(creative)) {
                throw new IllegalStateException("Invalid creative example: " + path + " parts="
                        + GearData.getConstruction(creative).parts().size() + " catalyst="
                        + creative.has(SGEXDataComponents.RECONSTRUCTION_CATALYST.get()) + " label="
                        + hasExampleLabel(creative));
            }
            stack = filter.getFilteredItemStacks().stream()
                    .filter(item -> BuiltInRegistries.ITEM.getKey(item.getItem()).toString().equals("sgex:" + path))
                    .findFirst().orElseThrow(() -> new IllegalStateException("JEI entry missing: " + path));
            inputs.put(path, stack);
            if (!hasExampleLabel(stack)) throw new IllegalStateException("Missing JEI tooltip: " + path);
            LoggerFactory.getLogger("sgex").info("JEI entry {} found by name {}", path, name);
        }
        if (path.startsWith("catalyst_")) show(runtime, stack, RecipeTypes.SMITHING);
        else show(runtime, stack, RecipeTypes.CRAFTING);
    }

    private static boolean hasExampleLabel(ItemStack stack) {
        return stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines()
                .contains(Component.translatable("tooltip.sgex.example"));
    }

    private static <T extends RecipeHolder<?>> void show(IJeiRuntime runtime, ItemStack stack, RecipeType<T> type) {
        var focus = runtime.getJeiHelpers().getFocusFactory()
                .createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
        var manager = runtime.getRecipeManager();
        var recipes = manager.createRecipeLookup(type).limitFocus(List.of(focus)).get().toList();
        var category = manager.getRecipeCategory(type);
        if (recipes.isEmpty()) throw new IllegalStateException("JEI recipe missing: " + stack);
        LoggerFactory.getLogger("sgex").info("JEI route {} -> {}", stack, recipes.stream().map(T::id).toList());
        for (var recipe : recipes) {
            manager.getRecipeIngredients(category, recipe).getIngredients(RecipeIngredientRole.INPUT)
                    .forEach(ingredient -> ingredient.getItemStack().ifPresent(item -> {
                        var id = BuiltInRegistries.ITEM.getKey(item.getItem());
                        if (id.getNamespace().equals("sgex") || id.toString().equals("silentgear:rod")) {
                            inputs.put(id.getPath(), item);
                        }
                    }));
        }
        runtime.getRecipesGui().show(focus);
    }
}
