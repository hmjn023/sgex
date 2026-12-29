package hmjn023.sgex.recipe;

import com.mojang.serialization.MapCodec;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.item.SGEXItems;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

public final class CoreSmithingRecipe implements SmithingRecipe {
    public static final RecipeSerializer<CoreSmithingRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<CoreSmithingRecipe> codec = MapCodec.unit(CoreSmithingRecipe::new);
        private final StreamCodec<RegistryFriendlyByteBuf, CoreSmithingRecipe> streamCodec =
                StreamCodec.of((buf, recipe) -> {}, buf -> new CoreSmithingRecipe());

        @Override
        public MapCodec<CoreSmithingRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CoreSmithingRecipe> streamCodec() {
            return streamCodec;
        }
    };

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return isTemplateIngredient(input.template())
                && isBaseIngredient(input.base())
                && isAdditionIngredient(input.addition())
                && CoreHelper.installCore(input.base(), input.addition(), CoreInstallMode.PROGRESSION).isPresent();
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        if (!isTemplateIngredient(input.template())
                || !isBaseIngredient(input.base())
                || !isAdditionIngredient(input.addition())) {
            return ItemStack.EMPTY;
        }
        ItemStack result = CoreHelper.installCore(input.base(), input.addition(), CoreInstallMode.PROGRESSION)
                .orElse(ItemStack.EMPTY);
        ReconstructionPayload.inheritMekanicCore(input.addition(), result);
        return result;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return stack.is(SGEXItems.RECONSTRUCTION_TEMPLATE.get());
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return CoreHelper.isSilentGearItem(stack);
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return CoreHelper.attachmentFor(stack).isPresent();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
