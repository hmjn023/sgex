package hmjn023.sgex.recipe;

import com.mojang.serialization.MapCodec;
import hmjn023.sgex.item.SGEXItems;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public final class CoreRemovalRecipe extends CustomRecipe {
    public static final RecipeSerializer<CoreRemovalRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<CoreRemovalRecipe> codec = MapCodec.unit(
                () -> new CoreRemovalRecipe(CraftingBookCategory.MISC)
        );
        private final StreamCodec<RegistryFriendlyByteBuf, CoreRemovalRecipe> streamCodec = StreamCodec.of(
                (buf, recipe) -> {},
                buf -> new CoreRemovalRecipe(CraftingBookCategory.MISC)
        );

        @Override
        public MapCodec<CoreRemovalRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CoreRemovalRecipe> streamCodec() {
            return streamCodec;
        }
    };

    public CoreRemovalRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        Inputs ingredients = findInputs(input);
        return ingredients != null && CoreHelper.prepareCoreRemoval(ingredients.gear()).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Inputs ingredients = findInputs(input);
        return ingredients == null
                ? ItemStack.EMPTY
                : CoreHelper.prepareCoreRemoval(ingredients.gear())
                        .map(CoreHelper.CoreRemoval::updatedGear)
                        .orElse(ItemStack.EMPTY);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        Inputs ingredients = findInputs(input);
        if (ingredients == null) {
            return remaining;
        }
        CoreHelper.prepareCoreRemoval(ingredients.gear()).ifPresent(
                removal -> remaining.set(ingredients.templateIndex(), removal.removedCore())
        );
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    private static Inputs findInputs(CraftingInput input) {
        ItemStack gear = ItemStack.EMPTY;
        int templateIndex = -1;
        for (int index = 0; index < input.size(); index++) {
            ItemStack stack = input.getItem(index);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getCount() != 1) {
                return null;
            }
            if (CoreHelper.isSilentGearItem(stack)) {
                if (!gear.isEmpty()) {
                    return null;
                }
                gear = stack;
            } else if (stack.is(SGEXItems.RECONSTRUCTION_TEMPLATE.get())) {
                if (templateIndex >= 0) {
                    return null;
                }
                templateIndex = index;
            } else {
                return null;
            }
        }
        return gear.isEmpty() || templateIndex < 0 ? null : new Inputs(gear, templateIndex);
    }

    private record Inputs(ItemStack gear, int templateIndex) {
    }
}
