package hmjn023.sgex.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.registry.SGEXDataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.item.component.ItemContainerContents;

public final class CatalystSmithingRecipe implements SmithingRecipe {
    public static final RecipeSerializer<CatalystSmithingRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<CatalystSmithingRecipe> codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC.fieldOf("template").forGetter(r -> r.template),
                Ingredient.CODEC.fieldOf("base").forGetter(r -> r.base),
                Ingredient.CODEC.fieldOf("addition").forGetter(r -> r.addition),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result),
                Codec.BOOL.optionalFieldOf("slashblade_rule", false).forGetter(r -> r.slashbladeRule)
        ).apply(instance, CatalystSmithingRecipe::new));

        private final StreamCodec<RegistryFriendlyByteBuf, CatalystSmithingRecipe> streamCodec = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.template,
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.base,
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.addition,
                ItemStack.STREAM_CODEC, r -> r.result,
                ByteBufCodecs.BOOL, r -> r.slashbladeRule,
                CatalystSmithingRecipe::new
        );

        @Override
        public MapCodec<CatalystSmithingRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CatalystSmithingRecipe> streamCodec() {
            return streamCodec;
        }
    };

    private final Ingredient template;
    private final Ingredient base;
    private final Ingredient addition;
    private final ItemStack result;
    private final boolean slashbladeRule;

    public CatalystSmithingRecipe(
            Ingredient template,
            Ingredient base,
            Ingredient addition,
            ItemStack result,
            boolean slashbladeRule
    ) {
        this.template = template;
        this.base = base;
        this.addition = addition;
        this.result = result;
        this.slashbladeRule = slashbladeRule;
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return template.test(input.template())
                && base.test(input.base())
                && addition.test(input.addition());
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        return buildCatalyst(input.base(), result, slashbladeRule);
    }

    /** Captures a source item consistently for smithing and optional casting integrations. */
    public static ItemStack buildCatalyst(ItemStack baseStack, ItemStack result, boolean slashbladeRule) {
        return buildCatalyst(baseStack, result, slashbladeRule,
                !slashbladeRule || SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get());
    }

    /** Rebuild a catalyst without changing its original inheritance policy. */
    public static ItemStack buildCatalyst(
            ItemStack baseStack, ItemStack result, boolean slashbladeRule, boolean fullInherit
    ) {
        ItemStack out = result.copy();
        if (slashbladeRule) out.set(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get(), fullInherit);
        if (!baseStack.isEmpty()) {
            boolean copyAll = !slashbladeRule || fullInherit;
            if (copyAll) {
                DataComponentPatch patch = baseStack.getComponentsPatch().forget(type ->
                        type == SGEXDataComponents.CATALYST_SOURCE.get()
                                || type == SGEXDataComponents.RECONSTRUCTION_CATALYST.get()
                                || type == SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get());
                if (!patch.isEmpty()) {
                    out.applyComponents(patch);
                }
                // Avoid nesting a recovered catalyst in itself during later reconstruction.
                ItemStack source = baseStack.copyWithCount(1);
                source.remove(SGEXDataComponents.CATALYST_SOURCE.get());
                source.remove(SGEXDataComponents.RECONSTRUCTION_CATALYST.get());
                source.remove(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get());
                out.set(SGEXDataComponents.CATALYST_SOURCE.get(), ItemContainerContents.fromItems(List.of(source)));
            }
            if (slashbladeRule && ModList.get().isLoaded("slashblade")) {
                hmjn023.sgex.module.compat.slashblade.SlashBladeModule.copyBladeData(baseStack, out, fullInherit);
            }
            if (slashbladeRule && !copyAll) {
                out.remove(DataComponents.ENCHANTMENTS);
                out.remove(DataComponents.STORED_ENCHANTMENTS);
            }
        }
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(SmithingRecipeInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        if (slashbladeRule && !SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get()) {
            ItemStack baseStack = input.base();
            if (!baseStack.isEmpty()) {
                remaining.set(1, baseStack.copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return template.test(stack);
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return base.test(stack);
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return addition.test(stack);
    }

    @Override
    public boolean isIncomplete() {
        return Stream.of(template, base, addition).anyMatch(Ingredient::hasNoItems);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
