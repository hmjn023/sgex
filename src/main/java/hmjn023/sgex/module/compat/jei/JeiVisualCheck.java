package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.registry.SGEXCreativeTabs;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.GearExtraction.Kind;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
    private static final List<String> ROUTES = List.of("reforged_slashblade", "slashblade_blade", "slashblade_saya",
            "rod", "reforged_slashblade_blueprint", "koshirae", "catalyst_slashblade", "blitz_gun", "blitz_gun_blueprint",
            "catalyst_kinetic_gun", "reconstruction_core", "reconstruction_template",
            "shield_plate", "revival_spellbook", "binding", "revival_spellbook_blueprint", "catalyst_irons_spellbook",
            "meka_edge", "sword_blade", "meka_tool", "paxel_head", "catalyst_meka_tool",
            "resonance_gauntlet", "exhausted_glove", "konpaku_core", "konpaku", "hidden_proud",
            "catalyst_mekaplate_helmet", "catalyst_mekaplate_chestplate", "catalyst_mekaplate_leggings",
            "catalyst_mekaplate_boots", "draconium_evolved_core", "wyvern_evolved_core", "draconic_evolved_core",
            "chaotic_evolved_core", "dark_cluster_core", "red_cluster_core", "psionizing_radiation_core",
            "install_catalyst_meka_tool",
            "install_catalyst_mekaplate_helmet", "install_catalyst_mekaplate_chestplate",
            "install_catalyst_mekaplate_leggings", "install_catalyst_mekaplate_boots",
            "install_draconium_evolved_core", "install_wyvern_evolved_core", "install_draconic_evolved_core",
            "install_chaotic_evolved_core", "install_dark_cluster_core", "install_red_cluster_core",
            "install_psionizing_radiation_core", "install_cad_socket_basic", "anvil_socket",
            "casting_catalyst_slashblade", "casting_catalyst_kinetic_gun", "casting_catalyst_irons_spellbook",
            "casting_resonance_gauntlet", "casting_catalyst_meka_tool", "casting_catalyst_mekaplate_helmet",
            "casting_catalyst_mekaplate_chestplate", "casting_catalyst_mekaplate_leggings",
            "casting_catalyst_mekaplate_boots");

    private static List<String> coreSteps() {
        var steps = new java.util.ArrayList<String>();
        for (var id : hmjn023.sgex.core.SGEXCoreDefinitions.all().keySet().stream().sorted().toList()) {
            if (!BuiltInRegistries.ITEM.containsKey(id) || !id.getPath().endsWith("_core")) continue;
            steps.add("install_" + id.getPath());
            if (!id.getPath().equals("embossment_core")) steps.add("smithing_" + id.getPath());
        }
        if (BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("sgex:konpaku_core"))) {
            steps.add("konpaku");
        }
        steps.add("use_reconstruction_core");
        return List.copyOf(steps);
    }

    private static List<String> extractionSteps() {
        var steps = new java.util.ArrayList<>(List.of("gear_workbench", "workbench_uses", "workbench_tab"));
        for (int page = 2; page <= Integer.getInteger("sgex.verifyExtractionPages", 3); page++) {
            steps.add("workbench_page_" + page);
        }
        return List.copyOf(steps);
    }

    public static final List<String> STEPS = Boolean.getBoolean("sgex.verifyExtraction")
            ? extractionSteps()
            : Boolean.getBoolean("sgex.verifySpellbook")
            ? List.of("revival_spellbook", "catalyst_irons_spellbook", "gear_workbench")
            : Boolean.getBoolean("sgex.verifyCores") ? coreSteps()
            : java.util.stream.Stream.concat(ROUTES.stream(),
            ROUTES.stream().filter(path -> path.startsWith("install_"))
                    .map(path -> path.replace("install_", "smithing_"))).toList();

    private JeiVisualCheck() {}

    public static void show(String path) {
        var runtime = (IJeiRuntime) JEIModule.runtime();
        if (path.startsWith("workbench_")) {
            showWorkbench(runtime, path);
            return;
        }
        var filter = runtime.getIngredientFilter();
        if (Boolean.getBoolean("sgex.verifyCores")) {
            String core = path.equals("konpaku") ? "konpaku_core" : path.substring(path.indexOf('_') + 1);
            inputs.computeIfAbsent(core, key -> visible(runtime, key));
        }
        if (path.equals("use_reconstruction_core")) {
            var manager = runtime.getRecipeManager();
            var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.INPUT,
                    VanillaTypes.ITEM_STACK, inputs.get("reconstruction_core"));
            var catalysts = manager.createRecipeLookup(RecipeTypes.SMITHING).limitFocus(List.of(focus)).get()
                    .filter(r -> r.value() instanceof hmjn023.sgex.recipe.CatalystSmithingRecipe).toList();
            if (catalysts.isEmpty()) throw new IllegalStateException("Missing reconstruction core usages");
            runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(RecipeTypes.SMITHING),
                    catalysts, List.of(focus));
            LoggerFactory.getLogger("sgex").info("JEI route reconstruction_core -> {}",
                    catalysts.stream().map(r -> r.id().toString()).toList());
            return;
        }
        if (path.startsWith("casting_")) {
            var type = runtime.getRecipeManager().getRecipeType(net.minecraft.resources.ResourceLocation.parse(
                    "productivemetalworks:item_casting")).orElseThrow();
            showCasting(runtime, type, inputs.get(path.substring(8)));
            return;
        }
        if (path.startsWith("smithing_")) {
            String core = path.substring(9);
            var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(
                    RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, inputs.get(core));
            var manager = runtime.getRecipeManager();
            var smith = manager.createRecipeLookup(RecipeTypes.SMITHING).limitFocus(List.of(focus)).get()
                    .filter(r -> r.id().toString().equals("sgex:smith/" + core)).findFirst().orElseThrow();
            runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(RecipeTypes.SMITHING),
                    List.of(smith), List.of(focus));
            LoggerFactory.getLogger("sgex").info("JEI route {} -> {}", path, smith.id());
            return;
        }
        if (path.startsWith("install_") || path.equals("anvil_socket")) {
            String core = path.equals("anvil_socket") ? "cad_socket_basic" : path.substring(8);
            var stack = inputs.get(core);
            if (stack == null) throw new IllegalStateException("No ingredient " + core);
            var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(
                    RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, stack);
            var manager = runtime.getRecipeManager();
            if (path.equals("anvil_socket")) {
                var anvil = manager.createRecipeLookup(RecipeTypes.ANVIL).limitFocus(List.of(focus)).get()
                        .filter(r -> "sgex:compat/psi/socket".equals(String.valueOf(r.getUid())))
                        .findFirst().orElseThrow();
                runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(RecipeTypes.ANVIL),
                        List.of(anvil), List.of(focus));
                LoggerFactory.getLogger("sgex").info("JEI route socket -> {}", anvil.getUid());
                return;
            }
            var craft = manager.createRecipeLookup(RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get()
                    .filter(r -> r.id().toString().equals("sgex:install/" + core)).findFirst().orElseThrow();
            LoggerFactory.getLogger("sgex").info("JEI route {} -> {}", core, craft.id());
            runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(RecipeTypes.CRAFTING),
                    List.of(craft), List.of(focus));
            return;
        }
        if (List.of("rod", "shield_plate", "binding", "sword_blade", "paxel_head").contains(path)
                || path.endsWith("_evolved_core") || path.equals("exhausted_glove")) {
            if (!inputs.containsKey(path)) inputs.put(path, visible(runtime, path));
            var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(
                    RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, inputs.get(path));
            var categories = runtime.getRecipeManager().createRecipeCategoryLookup().limitFocus(List.of(focus))
                    .get().map(category -> category.getRecipeType().getUid()).toList();
            LoggerFactory.getLogger("sgex").info("JEI route {} -> {}", path, categories);
            if (categories.isEmpty()) throw new IllegalStateException("No JEI category " + path);
            runtime.getRecipesGui().show(focus);
            return;
        }
        if (path.equals("konpaku") || path.equals("hidden_proud")) {
            var manager = runtime.getRecipeManager();
            var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.INPUT,
                    VanillaTypes.ITEM_STACK,
                    inputs.get(path.equals("konpaku") ? "konpaku_core" : "reforged_slashblade"));
            String id = "sgex:compat/slashblade/" + path;
            if (path.equals("konpaku")) {
                var recipe = manager.createRecipeLookup(RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get()
                        .filter(r -> r.id().toString().equals(id)).findFirst().orElseThrow();
                runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(RecipeTypes.CRAFTING),
                        List.of(recipe), List.of(focus));
            } else {
                var recipe = manager.createRecipeLookup(RecipeTypes.ANVIL).limitFocus(List.of(focus)).get()
                        .filter(r -> id.equals(String.valueOf(r.getUid()))).findFirst().orElseThrow();
                runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(RecipeTypes.ANVIL),
                        List.of(recipe), List.of(focus));
            }
            LoggerFactory.getLogger("sgex").info("JEI route {} -> {}", path, id);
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
        if (stack == null && !path.equals("reforged_slashblade") && !path.equals("blitz_gun")) {
            stack = visible(runtime, path);
            inputs.put(path, stack);
        }
        if (stack == null) {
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
        if (path.equals("catalyst_irons_spellbook")) {
            var manager = runtime.getRecipeManager();
            var focus = runtime.getJeiHelpers().getFocusFactory()
                    .createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, stack);
            var crafting = manager.createRecipeLookup(RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get()
                    .map(recipe -> recipe.id().toString()).toList();
            var smithing = manager.createRecipeLookup(RecipeTypes.SMITHING).limitFocus(List.of(focus)).get()
                    .map(recipe -> recipe.id().toString()).toList();
            LoggerFactory.getLogger("sgex").info("Spellbook catalyst uses crafting={} smithing={}", crafting, smithing);
            if (!crafting.contains("sgex:compat/irons/revival_spellbook")
                    || crafting.contains("sgex:install/catalyst_irons_spellbook")
                    || smithing.contains("sgex:smith/catalyst_irons_spellbook")) {
                throw new IllegalStateException("Unexpected Overcasting recipe");
            }
        }
        if (path.startsWith("catalyst_")) show(runtime, stack, RecipeTypes.SMITHING);
        else show(runtime, stack, RecipeTypes.CRAFTING);
    }

    private static <T> void showCasting(IJeiRuntime runtime, RecipeType<T> type, ItemStack output) {
        var manager = runtime.getRecipeManager();
        var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(
                RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, output);
        var recipes = manager.createRecipeLookup(type).limitFocus(List.of(focus)).get().toList();
        if (recipes.isEmpty()) throw new IllegalStateException("Missing cast " + output);
        runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(type), recipes, List.of(focus));
        LoggerFactory.getLogger("sgex").info("JEI route {} -> {}", output, type.getUid());
    }

    private static void showWorkbench(IJeiRuntime runtime, String path) {
        var bench = visible(runtime, "gear_workbench");
        var manager = runtime.getRecipeManager();
        var factory = runtime.getJeiHelpers().getFocusFactory();
        var type = ExtractionCategory.TYPE;
        var category = manager.getRecipeCategory(type);
        var uses = List.<mezz.jei.api.recipe.IFocus<?>>of(
                factory.createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, bench),
                factory.createFocus(RecipeIngredientRole.CATALYST, VanillaTypes.ITEM_STACK, bench));
        var recipes = manager.createRecipeLookup(type).limitFocus(uses).get().toList();
        if (path.equals("workbench_uses")) {
            runtime.getRecipesGui().show(uses);
            if (manager.createRecipeCategoryLookup().limitFocus(uses).get()
                    .noneMatch(c -> c.getRecipeType().equals(type)) || recipes.isEmpty()
                    || recipes.size() != manager.createRecipeLookup(type).get().count()) {
                throw new IllegalStateException("Incomplete Gear Workbench uses");
            }
            var kinds = recipes.stream().map(ExtractionCategory.Example::kind).collect(java.util.stream.Collectors
                    .groupingBy(kind -> kind, java.util.stream.Collectors.counting()));
            LoggerFactory.getLogger("sgex").info("JEI workbench removal counts {}", kinds);
            if (kinds.getOrDefault(Kind.PART, 0L) < 5
                    || !kinds.containsKey(Kind.CORE)) {
                throw new IllegalStateException("Missing workbench examples " + kinds);
            }
            var group = factory.createFocusGroup(uses);
            for (var recipe : recipes) {
                var layout = manager.createRecipeLayoutDrawable(category, recipe, group).orElseThrow();
                var slots = layout.getRecipeSlotsView().getSlotViews();
                if (slots.size() != 3) throw new IllegalStateException("Missing slot " + recipe.id());
                for (var slot : slots) {
                    // JEI 19 unions relative background offsets with absolute slot coordinates.
                    // Apply the 18px standard / 26px output frames around the actual 16px item.
                    var area = ((mezz.jei.api.gui.ingredient.IRecipeSlotDrawable) slot).getRect();
                    int margin = slot == slots.getLast() ? 5 : 1;
                    if (area.getX() < margin || area.getY() < margin
                            || area.getX() + area.getWidth() + margin > category.getWidth()
                            || area.getY() + area.getHeight() + margin > category.getHeight()) {
                        throw new IllegalStateException("Slot out of bounds " + recipe.id());
                    }
                }
                var input = factory.createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, recipe.input());
                if (manager.createRecipeLookup(type).limitFocus(List.of(input)).get().noneMatch(recipe::equals)) {
                    throw new IllegalStateException("Missing input " + recipe.id());
                }
                var output = factory.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK,
                        recipe.recovered());
                if (manager.createRecipeLookup(type).limitFocus(List.of(output)).get().noneMatch(recipe::equals)) {
                    throw new IllegalStateException("Missing output " + recipe.id());
                }
                LoggerFactory.getLogger("sgex").info("JEI workbench use {} -> {} + {}",
                        recipe.id(), recipe.kept(), recipe.recovered());
            }
            return;
        }
        var screen = Minecraft.getInstance().screen;
        if (screen != runtime.getRecipesGui()) throw new IllegalStateException("JEI usage screen not open");
        if (path.equals("workbench_tab")) {
            var categories = manager.createRecipeCategoryLookup().limitFocus(uses).get()
                    .map(c -> c.getRecipeType().getUid()).toList();
            var bounds = runtime.getScreenHelper().getGuiProperties(screen).orElseThrow();
            int tab = categories.indexOf(type.getUid());
            // JEI 19 includes the left options strip in guiLeft, before the 24px category tabs.
            int x = bounds.guiLeft() + 24 + 11 + 24 * tab;
            int y = bounds.guiTop() - 10;
            LoggerFactory.getLogger("sgex").info("JEI workbench tabs {} click {},{}", categories, x, y);
            screen.mouseClicked(x, y, 0);
            screen.mouseReleased(x, y, 0);
        } else if (!screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN, 0, 0)) {
            throw new IllegalStateException("JEI page navigation failed " + path);
        }
    }

    private static ItemStack visible(IJeiRuntime runtime, String path) {
        var filter = runtime.getIngredientFilter();
        filter.setFilterText("@sgex");
        for (var entry : filter.getFilteredItemStacks()) {
            var id = BuiltInRegistries.ITEM.getKey(entry.getItem());
            if (id.getNamespace().equals("sgex") && SGEXCreativeTabs.RETIRED.contains(id.getPath())) {
                throw new IllegalStateException("Retired item visible: " + id);
            }
        }
        return filter.getFilteredItemStacks().stream()
                .filter(item -> BuiltInRegistries.ITEM.getKey(item.getItem()).toString().equals("sgex:" + path))
                .findFirst().orElseThrow(() -> new IllegalStateException("JEI entry missing: " + path));
    }

    private static boolean hasExampleLabel(ItemStack stack) {
        return stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines()
                .contains(Component.translatable("tooltip.sgex.example"));
    }

    private static <T extends RecipeHolder<?>> void show(IJeiRuntime runtime, ItemStack stack, RecipeType<T> type) {
        var focus = runtime.getJeiHelpers().getFocusFactory()
                .createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
        var manager = runtime.getRecipeManager();
        var categories = manager.createRecipeCategoryLookup().limitFocus(List.of(focus)).get()
                .map(category -> category.getRecipeType().getUid()).toList();
        LoggerFactory.getLogger("sgex").info("JEI categories {} -> {}", stack, categories);
        var recipes = manager.createRecipeLookup(type).limitFocus(List.of(focus)).get().toList();
        var category = manager.getRecipeCategory(type);
        if (recipes.isEmpty()) throw new IllegalStateException("JEI recipe missing: " + stack);
        LoggerFactory.getLogger("sgex").info("JEI route {} -> {}", stack, recipes.stream().map(T::id).toList());
        for (var recipe : recipes) {
            manager.getRecipeIngredients(category, recipe).getIngredients(RecipeIngredientRole.INPUT)
                    .forEach(ingredient -> ingredient.getItemStack().ifPresent(item -> {
                        var id = BuiltInRegistries.ITEM.getKey(item.getItem());
                        if (id.getNamespace().equals("sgex") || id.getNamespace().equals("silentgear")
                                || id.toString().equals("psi:cad_socket_basic")) {
                            inputs.put(id.getPath(), item);
                        }
                    }));
        }
        runtime.getRecipesGui().show(focus);
    }
}
