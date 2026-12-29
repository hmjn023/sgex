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
import net.silentchaos512.gear.gear.part.PartInstance;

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
        return !isBlade(delegate.getResultItem(level.registryAccess())) || bladeParts(input).size() == 3;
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
            var blade = bladeParts(input);
            return blade.isEmpty() ? ItemStack.EMPTY : ReconstructionDefaults.construct(result, blade);
        }

        List<PartInstance> parts = new ArrayList<>();
        ItemStack catalyst = ItemStack.EMPTY;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) continue;
            PartInstance part = PartInstance.from(stack, false);
            if (part != null && part.isValid()) parts.add(part);
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!id.getNamespace().equals("sgex") || !id.getPath().startsWith("catalyst_")) continue;

            catalyst = stack;
        }
        result = ReconstructionDefaults.construct(result, parts);
        if (result.isEmpty()) return ItemStack.EMPTY;
        if (!catalyst.isEmpty()) ReconstructionPayload.inheritCatalyst(catalyst, result);
        return result;
    }
}
