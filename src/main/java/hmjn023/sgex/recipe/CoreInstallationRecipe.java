package hmjn023.sgex.recipe;

import com.mojang.serialization.MapCodec;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public final class CoreInstallationRecipe extends CustomRecipe {
    public static final RecipeSerializer<CoreInstallationRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<CoreInstallationRecipe> codec = MapCodec.unit(
                () -> new CoreInstallationRecipe(CraftingBookCategory.MISC)
        );
        private final StreamCodec<RegistryFriendlyByteBuf, CoreInstallationRecipe> streamCodec = StreamCodec.of(
                (buf, recipe) -> {},
                buf -> new CoreInstallationRecipe(CraftingBookCategory.MISC)
        );

        @Override
        public MapCodec<CoreInstallationRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CoreInstallationRecipe> streamCodec() {
            return streamCodec;
        }
    };

    public CoreInstallationRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        Inputs ingredients = findInputs(input);
        return ingredients != null && CoreHelper.installCore(
                ingredients.gear(),
                ingredients.core(),
                CoreInstallMode.PROGRESSION
        ).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Inputs ingredients = findInputs(input);
        if (ingredients == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = CoreHelper.installCore(
                ingredients.gear(),
                ingredients.core(),
                CoreInstallMode.PROGRESSION
        ).orElse(ItemStack.EMPTY);
        ReconstructionPayload.inheritMekanicCore(ingredients.core(), result);
        return result;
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
        ItemStack core = ItemStack.EMPTY;
        for (ItemStack stack : input.items()) {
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
            } else if (CoreHelper.attachmentFor(stack).isPresent()) {
                if (!core.isEmpty()) {
                    return null;
                }
                core = stack;
            } else {
                return null;
            }
        }
        return gear.isEmpty() || core.isEmpty() ? null : new Inputs(gear, core);
    }

    private record Inputs(ItemStack gear, ItemStack core) {
    }
}
