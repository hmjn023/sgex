package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.module.compat.slashblade.SlashBladeModule;
import hmjn023.sgex.recipe.CatalystSmithingRecipe;
import hmjn023.sgex.recipe.ReconstructionRecipe;
import hmjn023.sgex.recipe.WeaponExamples;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.List;

final class ReconstructionExtension implements ICraftingCategoryExtension<ReconstructionRecipe> {
    private final List<ItemStack> examples;

    ReconstructionExtension(List<ItemStack> examples) {
        this.examples = examples;
    }

    static List<ItemStack> examples() {
        var access = Minecraft.getInstance().level.registryAccess();
        return List.of("reforged_slashblade", "blitz_gun").stream()
                .map(path -> ResourceLocation.fromNamespaceAndPath("sgex", path))
                .flatMap(id -> BuiltInRegistries.ITEM.getOptional(id).stream())
                .map(item -> WeaponExamples.create(item, access))
                .filter(stack -> !stack.isEmpty())
                .map(stack -> {
                    String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                    stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.sgex." + path));
                    stack.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("tooltip.sgex.example"),
                            Component.translatable("tooltip.sgex.example." + path))));
                    return stack;
                }).toList();
    }

    static void registerKoshirae(IRecipeRegistration registration, List<ItemStack> examples) {
        var access = Minecraft.getInstance().level.registryAccess();
        for (var stack : examples) {
            if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals("reforged_slashblade")) continue;
            var soul = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("slashblade:proudsoul")));
            var refined = SlashBladeModule.refine(stack, soul, net.minecraft.util.RandomSource.create());
            if (!refined.isEmpty()) {
                var refine = registration.getVanillaRecipeFactory().createAnvilRecipe(stack, List.of(soul),
                        List.of(refined), ResourceLocation.parse("sgex:compat/slashblade/hidden_proud"));
                registration.addRecipes(RecipeTypes.ANVIL, List.of(refine));
            }
            var source = SlashBladeModule.exampleSource(access);
            if (source.isEmpty()) return;
            var catalyst = CatalystSmithingRecipe.buildCatalyst(source,
                    new ItemStack(SlashBladeModule.CATALYST_SLASHBLADE.get()), true);
            var blade = SlashBladeModule.bewitchedExample(stack, access);
            var result = SlashBladeModule.applyKoshirae(blade, catalyst);
            if (result.isEmpty()) return;
            result.set(DataComponents.CUSTOM_NAME, Component.translatable("tooltip.sgex.koshirae.output"));
            var recipe = registration.getVanillaRecipeFactory().createAnvilRecipe(blade, List.of(catalyst),
                    List.of(result), ResourceLocation.parse("sgex:compat/slashblade/koshirae"));
            registration.addRecipes(RecipeTypes.ANVIL, List.of(recipe));
        }
    }

    // Silent Gear's dynamic compound parts have no fixed output for JEI to index.
    static void registerParts(IRecipeRegistration registration) {
        registerPart(registration, "slashblade_blade", "silentgear:sword_blueprint", "sgex:etheric_ingot");
        registerPart(registration, "slashblade_saya", "silentgear:rod_blueprint", "sgex:od_ingot");
    }

    private static void registerPart(IRecipeRegistration registration, String path, String blueprint, String material) {
        var level = Minecraft.getInstance().level;
        var id = ResourceLocation.fromNamespaceAndPath("sgex", "compat/slashblade/" + path);
        var holder = level.getRecipeManager().byKey(id).orElse(null);
        if (holder == null || !(holder.value() instanceof CraftingRecipe recipe)) return;

        var stacks = List.of("sgex:reforged_slashblade_blueprint", blueprint, material, material).stream()
                .map(key -> BuiltInRegistries.ITEM.get(ResourceLocation.parse(key)).getDefaultInstance()).toList();
        var input = CraftingInput.of(2, 2, stacks);
        if (!recipe.matches(input, level)) return;
        var part = recipe.assemble(input, level.registryAccess());
        if (part.isEmpty()) return;
        var ingredients = NonNullList.<Ingredient>create();
        stacks.forEach(stack -> ingredients.add(Ingredient.of(stack)));
        CraftingRecipe display = new ShapelessRecipe(recipe.getGroup(), recipe.category(), part, ingredients);
        registration.addRecipes(RecipeTypes.CRAFTING, List.of(new RecipeHolder<>(id, display)));
    }

    @Override
    public void setRecipe(RecipeHolder<ReconstructionRecipe> holder, IRecipeLayoutBuilder builder,
                          ICraftingGridHelper grid, IFocusGroup focuses) {
        var recipe = holder.value();
        var result = recipe.getResultItem(Minecraft.getInstance().level.registryAccess());
        var output = examples.stream().filter(stack -> stack.is(result.getItem())).findFirst().orElse(result);
        if (recipe.isKonpaku(result) && output != result) {
            var access = Minecraft.getInstance().level.registryAccess();
            var book = new ItemStack(Items.ENCHANTED_BOOK);
            book.enchant(access.registryOrThrow(Registries.ENCHANTMENT)
                    .getHolderOrThrow(Enchantments.SWEEPING_EDGE), 1);
            var core = new ItemStack(SlashBladeModule.KONPAKU_CORE.get());
            var input = CraftingInput.of(3, 1, List.of(output, core, book));
            var ingredients = List.of(Ingredient.of(output), Ingredient.of(core), Ingredient.of(book));
            grid.createAndSetIngredients(builder, ingredients, 0, 0);
            output = recipe.assemble(input, access);
        } else if (ReconstructionRecipe.isGauntlet(result)) {
            var ingredients = new java.util.ArrayList<>(recipe.getIngredients());
            for (int i = 0; i < ingredients.size(); i++) {
                if (i == 4) continue;
                ingredients.set(i, Ingredient.of(java.util.Arrays.stream(ingredients.get(i).getItems())
                        .filter(ReconstructionRecipe::isGauntletMaterial)));
            }
            grid.createAndSetIngredients(builder, ingredients, recipe.width(), recipe.height());
        } else {
            grid.createAndSetIngredients(builder, recipe.getIngredients(), recipe.width(), recipe.height());
        }
        grid.createAndSetOutputs(builder, List.of(output));
        if (recipe.width() == 0) builder.setShapeless();
    }
}
