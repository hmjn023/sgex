package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.core.SGEXCoreDefinitions;
import hmjn023.sgex.item.SGEXItems;
import hmjn023.sgex.recipe.CatalystSmithingRecipe;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.item.GearItemSet;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;

import java.util.List;

/** Index concrete examples of dynamic recipes, using the synchronized recipe manager as the authority. */
final class CoreRecipeExamples {
    private final ExtractionExamples extractions;

    CoreRecipeExamples(ExtractionExamples extractions) {
        this.extractions = extractions;
    }

    void register(IRecipeRegistration registration) {
        var sword = gear(GearItemSets.SWORD);
        var evolved = sword;
        for (String tier : List.of("draconium", "wyvern", "draconic", "chaotic")) {
            evolved = install(registration, evolved, item("sgex:" + tier + "_evolved_core"));
        }
        var targets = List.of(sword, gear(GearItemSets.HELMET), gear(GearItemSets.CHESTPLATE),
                gear(GearItemSets.LEGGINGS), gear(GearItemSets.BOOTS), gear(GearItemSets.BOW));
        for (var definition : SGEXCoreDefinitions.all().values()) {
            var id = definition.coreId();
            var path = id.getPath();
            if (!BuiltInRegistries.ITEM.containsKey(id) || path.startsWith("catalyst_")
                    || path.equals("arcane_armor_core")
                    || path.endsWith("_evolved_core") || path.endsWith("_cluster_core")
                    || path.equals("psionizing_radiation_core") || path.equals("cad_socket_basic")) continue;
            var core = item(id.toString());
            if (id.equals(SGEXCoreDefinitions.EMBOSSMENT_CORE_ID)) {
                emboss(registration, sword, core);
            } else if (path.equals("inject_core")) {
                install(registration, evolved, core);
            } else {
                targets.stream().filter(definition::accepts).findFirst()
                        .ifPresent(target -> install(registration, target, core));
            }
        }
        var dark = install(registration, sword, item("sgex:dark_cluster_core"));
        install(registration, dark, item("sgex:red_cluster_core"));
        var psi = install(registration, sword, item("sgex:psionizing_radiation_core"));
        var socket = item("psi:cad_socket_basic");
        var expanded = install(registration, psi, socket);
        if (!expanded.isEmpty()) {
            var anvil = registration.getVanillaRecipeFactory().createAnvilRecipe(psi, List.of(socket),
                    List.of(expanded), ResourceLocation.parse("sgex:compat/psi/socket"));
            registration.addRecipes(RecipeTypes.ANVIL, List.of(anvil));
        }
        var level = Minecraft.getInstance().level;
        for (var holder : level.getRecipeManager().getAllRecipesFor(RecipeType.SMITHING)) {
            if (!(holder.value() instanceof CatalystSmithingRecipe recipe)) continue;
            var set = switch (BuiltInRegistries.ITEM.getKey(recipe.getResultItem(level.registryAccess()).getItem())
                    .getPath()) {
                case "arcane_armor_core", "catalyst_mekaplate_helmet" -> GearItemSets.HELMET;
                case "catalyst_mekaplate_chestplate" -> GearItemSets.CHESTPLATE;
                case "catalyst_mekaplate_leggings" -> GearItemSets.LEGGINGS;
                case "catalyst_mekaplate_boots" -> GearItemSets.BOOTS;
                case "catalyst_meka_bow" -> GearItemSets.BOW;
                case "catalyst_meka_tool", "catalyst_meka_tana" -> GearItemSets.SWORD;
                default -> null;
            };
            if (set == null) continue;
            for (var source : recipe.baseIngredient().getItems()) {
                var input = new SmithingRecipeInput(new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()),
                        source, new ItemStack(SGEXItems.RECONSTRUCTION_CORE.get()));
                if (!recipe.matches(input, level)) continue;
                var catalyst = recipe.assemble(input, level.registryAccess());
                if (catalyst.is(item("sgex:arcane_armor_core").getItem())) {
                    if (!(source.getItem() instanceof net.minecraft.world.item.ArmorItem armor)) continue;
                    var target = switch (armor.getEquipmentSlot()) {
                        case HEAD -> GearItemSets.HELMET;
                        case CHEST -> GearItemSets.CHESTPLATE;
                        case LEGS -> GearItemSets.LEGGINGS;
                        case FEET -> GearItemSets.BOOTS;
                        default -> null;
                    };
                    if (target == null || install(registration, gear(target), catalyst).isEmpty()) continue;
                } else {
                    install(registration, gear(set), catalyst);
                }
                break;
            }
        }
    }

    private void emboss(IRecipeRegistration registration, ItemStack sword, ItemStack core) {
        var level = Minecraft.getInstance().level;
        var id = ResourceLocation.parse("sgex:core/embossment_installation");
        var holder = level.getRecipeManager().byKey(id).orElse(null);
        if (holder == null || !(holder.value() instanceof CraftingRecipe recipe)) return;
        var od = MaterialInstance.of(DataResource.material(ResourceLocation.parse("sgex:od")));
        var donor = GearItemSets.SWORD.mainPart().create(od);
        var gem = item("minecraft:diamond");
        for (boolean withCore : List.of(false, true)) {
            var stacks = withCore ? List.of(sword, donor, gem, core) : List.of(sword, donor, gem);
            var input = CraftingInput.of(stacks.size() == 4 ? 2 : 3, withCore ? 2 : 1, stacks);
            if (!recipe.matches(input, level)) continue;
            var result = recipe.assemble(input, level.registryAccess());
            if (result.isEmpty()) continue;
            if (withCore) extractions.installed(result, core);
            var ingredients = NonNullList.<Ingredient>create();
            stacks.forEach(stack -> ingredients.add(Ingredient.of(stack)));
            var display = new ShapelessRecipe("", recipe.category(), result, ingredients);
            var path = withCore ? "sgex:install/embossment_core" : "sgex:install/embossment";
            registration.addRecipes(RecipeTypes.CRAFTING, List.of(new RecipeHolder<>(
                    ResourceLocation.parse(path), display)));
        }
    }

    static ItemStack gear(GearItemSet<?> set) {
        var iron = MaterialInstance.of(DataResource.material(ResourceLocation.parse("silentgear:iron")));
        var part = PartInstance.from(set.mainPart().create(iron));
        if (set != GearItemSets.SWORD && set != GearItemSets.PICKAXE) return set.gearItem().construct(List.of(part));
        var wood = MaterialInstance.of(DataResource.material(ResourceLocation.parse("silentgear:wood")));
        return set.gearItem().construct(List.of(part, PartInstance.from(SgItems.ROD.get().create(wood))));
    }

    private static ItemStack item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)).getDefaultInstance();
    }

    private ItemStack install(IRecipeRegistration registration, ItemStack base, ItemStack core) {
        if (base.isEmpty() || core.isEmpty()) return ItemStack.EMPTY;
        var level = Minecraft.getInstance().level;
        var manager = level.getRecipeManager();
        var input = CraftingInput.of(2, 1, List.of(base, core));
        var holder = manager.byKey(ResourceLocation.parse("sgex:core_installation")).orElse(null);
        if (holder == null || !(holder.value() instanceof CraftingRecipe recipe)
                || !recipe.matches(input, level)) return ItemStack.EMPTY;
        var result = recipe.assemble(input, level.registryAccess());
        if (result.isEmpty()) return result;
        extractions.installed(result, core);
        result.set(DataComponents.CUSTOM_NAME, Component.translatable("tooltip.sgex.install_example",
                base.getItem().getDescription(), core.getHoverName()));
        var path = BuiltInRegistries.ITEM.getKey(core.getItem()).getPath();
        var ingredients = NonNullList.of(Ingredient.EMPTY, Ingredient.of(base), Ingredient.of(core));
        CraftingRecipe display = new ShapelessRecipe("", recipe.category(), result, ingredients);
        registration.addRecipes(RecipeTypes.CRAFTING, List.of(new RecipeHolder<>(
                ResourceLocation.parse("sgex:install/" + path), display)));
        var template = new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get());
        var smithing = manager.byKey(ResourceLocation.parse("sgex:core_smithing")).orElse(null);
        if (smithing != null && smithing.value() instanceof SmithingRecipe smith
                && smith.matches(new SmithingRecipeInput(template, base, core), level)) {
            var output = smith.assemble(new SmithingRecipeInput(template, base, core), level.registryAccess());
            if (output.isEmpty()) return result;
            output.set(DataComponents.CUSTOM_NAME, result.getHoverName());
            SmithingRecipe preview = new SmithingTransformRecipe(Ingredient.of(template), Ingredient.of(base),
                    Ingredient.of(core), output);
            registration.addRecipes(RecipeTypes.SMITHING, List.of(new RecipeHolder<>(
                    ResourceLocation.parse("sgex:smith/" + path), preview)));
        }
        return result;
    }
}
