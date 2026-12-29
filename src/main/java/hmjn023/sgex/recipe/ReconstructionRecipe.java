package hmjn023.sgex.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.module.compat.slashblade.SlashBladeModule;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.gear.PartTypes;

import java.util.ArrayList;
import java.util.List;

/** A normal shaped or shapeless recipe whose output inherits the reconstruction catalyst. */
public final class ReconstructionRecipe implements CraftingRecipe {
    public static final RecipeSerializer<ReconstructionRecipe> SHAPELESS_SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<ReconstructionRecipe> codec = RecipeSerializer.SHAPELESS_RECIPE.codec()
                .xmap(ReconstructionRecipe::new, recipe -> (ShapelessRecipe) recipe.delegate);
        private final StreamCodec<RegistryFriendlyByteBuf, ReconstructionRecipe> stream =
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec()
                        .map(ReconstructionRecipe::new, recipe -> (ShapelessRecipe) recipe.delegate);

        @Override public MapCodec<ReconstructionRecipe> codec() { return codec; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, ReconstructionRecipe> streamCodec() { return stream; }
    };
    public static final RecipeSerializer<ReconstructionRecipe> SHAPED_SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<ReconstructionRecipe> codec = RecipeSerializer.SHAPED_RECIPE.codec()
                .xmap(ReconstructionRecipe::new, recipe -> (ShapedRecipe) recipe.delegate);
        private final StreamCodec<RegistryFriendlyByteBuf, ReconstructionRecipe> stream =
                RecipeSerializer.SHAPED_RECIPE.streamCodec()
                        .map(ReconstructionRecipe::new, recipe -> (ShapedRecipe) recipe.delegate);

        @Override public MapCodec<ReconstructionRecipe> codec() { return codec; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, ReconstructionRecipe> streamCodec() { return stream; }
    };

    private final CraftingRecipe delegate;

    private ReconstructionRecipe(ShapelessRecipe delegate) { this.delegate = delegate; }
    private ReconstructionRecipe(ShapedRecipe delegate) { this.delegate = delegate; }

    public int width() { return delegate instanceof ShapedRecipe shaped ? shaped.getWidth() : 0; }
    public int height() { return delegate instanceof ShapedRecipe shaped ? shaped.getHeight() : 0; }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (!delegate.matches(input, level)) return false;
        ItemStack result = delegate.getResultItem(level.registryAccess());
        if (isBlade(result)) return isKonpaku(result)
                ? !SlashBladeModule.applyKonpaku(input).isEmpty() : bladeParts(input).size() == 3;
        if (isGauntlet(result)) return metals(input).size() == 8;
        return equipment(input) != null;
    }

    // Konpaku upgrades an existing blade, while new blades use three parts.
    public boolean isKonpaku(ItemStack result) {
        return isBlade(result) && getIngredients().stream().anyMatch(ingredient -> ingredient.test(result));
    }

    private static boolean isBlade(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals("reforged_slashblade");
    }

    private static List<PartInstance> bladeParts(CraftingInput input) {
        // Both the sheath and handle use rod materials. Keep the actual handle first for GearData.
        PartInstance edge = null;
        PartInstance handle = null;
        PartInstance sheath = null;
        for (var stack : input.items()) {
            if (stack.isEmpty()) continue;
            var part = PartInstance.from(stack, false);
            if (part == null || !part.isValid() || part.getMaterials().isEmpty()) return List.of();
            switch (BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()) {
                case "sgex:slashblade_blade" -> edge = part;
                case "sgex:slashblade_saya" -> sheath = part;
                case "silentgear:rod" -> handle = part;
                default -> { return List.of(); }
            }
        }
        return edge == null || handle == null || sheath == null ? List.of() : List.of(edge, handle, sheath);
    }
    @Override public boolean canCraftInDimensions(int width, int height) { return delegate.canCraftInDimensions(width, height); }
    @Override public CraftingBookCategory category() { return delegate.category(); }
    @Override public String getGroup() { return delegate.getGroup(); }
    @Override public NonNullList<Ingredient> getIngredients() { return delegate.getIngredients(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return delegate.getResultItem(registries); }
    @Override public RecipeSerializer<?> getSerializer() {
        return delegate instanceof ShapedRecipe ? SHAPED_SERIALIZER : SHAPELESS_SERIALIZER;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = delegate.getRemainingItems(input);
        ReconstructionPayload.preserveBlueprints(input, remaining);
        return remaining;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack result = delegate.assemble(input, registries);
        if (result.isEmpty()) return result;

        if (isBlade(result)) {
            if (isKonpaku(result)) return SlashBladeModule.applyKonpaku(input);
            var blade = bladeParts(input);
            return !blade.isEmpty() && result.getItem() instanceof GearItem gear
                    ? gear.construct(blade) : ItemStack.EMPTY;
        }

        if (isGauntlet(result)) {
            var materials = metals(input);
            return materials.size() == 8 ? gauntlet(result, materials) : ItemStack.EMPTY;
        }
        var assembly = equipment(input);
        if (assembly == null || !(result.getItem() instanceof GearItem gear)) return ItemStack.EMPTY;
        ItemStack built = gear.construct(List.of(assembly.main(), assembly.secondary()));
        if (!built.isEmpty()) ReconstructionPayload.inheritCatalyst(assembly.catalyst(), built);
        return built;
    }

    // The JSON fixes the exact part IDs. Validate the actual materials and retain
    // both parts in canonical order, even when the grid is reversed.
    private static Assembly equipment(CraftingInput input) {
        PartInstance main = null;
        PartInstance secondary = null;
        ItemStack catalyst = ItemStack.EMPTY;
        for (var stack : input.items()) {
            if (stack.isEmpty()) continue;
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id.getNamespace().equals("sgex") && id.getPath().endsWith("_blueprint")) continue;
            if (id.getNamespace().equals("sgex") && id.getPath().startsWith("catalyst_")) {
                if (stack.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                        net.minecraft.world.item.component.ItemContainerContents.EMPTY).copyOne().isEmpty()) return null;
                catalyst = stack;
                continue;
            }
            var part = PartInstance.from(stack, false);
            if (part == null || !part.isValid() || part.getMaterials().isEmpty()) return null;
            if (part.getType() == PartTypes.MAIN.get()) main = part;
            else secondary = part;
        }
        return main == null || secondary == null || catalyst.isEmpty() ? null : new Assembly(main, secondary, catalyst);
    }

    private record Assembly(PartInstance main, PartInstance secondary, ItemStack catalyst) {}

    public static boolean isGauntlet(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals("resonance_gauntlet");
    }

    public static boolean isGauntletMaterial(ItemStack stack) {
        var material = MaterialInstance.from(stack);
        return material != null && material.allowedInPart(PartTypes.MAIN.get());
    }

    private static List<MaterialInstance> metals(CraftingInput input) {
        var materials = new ArrayList<MaterialInstance>();
        for (int i = 0; i < input.size(); i++) {
            if (i == 4) continue;
            var stack = input.getItem(i);
            if (!isGauntletMaterial(stack)) return List.of();
            materials.add(MaterialInstance.from(stack));
        }
        return materials;
    }

    public static ItemStack gauntlet(ItemStack blank, List<MaterialInstance> metals) {
        var band = PartInstance.from(GearItemSets.BRACELET.mainPart().create(metals), false);
        if (band == null || !band.isValid() || !(blank.getItem() instanceof GearItem gear)) return ItemStack.EMPTY;
        return gear.construct(List.of(band));
    }
}
