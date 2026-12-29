package hmjn023.sgex.core;

import com.mojang.serialization.MapCodec;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.silentchaos512.gear.gear.part.PartInstance;

import java.util.List;
import java.util.Optional;

public final class SGEXEmbossmentInstallationRecipe extends CustomRecipe {
    public static final RecipeSerializer<SGEXEmbossmentInstallationRecipe> SERIALIZER = unit(
            () -> new SGEXEmbossmentInstallationRecipe(CraftingBookCategory.MISC)
    );

    private static final TagKey<net.minecraft.world.item.Item> GEMS = TagKey.create(
            Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "gems")
    );

    public SGEXEmbossmentInstallationRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return findInputs(input).flatMap(SGEXEmbossmentInstallationRecipe::install).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return findInputs(input).flatMap(SGEXEmbossmentInstallationRecipe::install).orElse(ItemStack.EMPTY);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    private static Optional<Inputs> findInputs(CraftingInput input) {
        ItemStack gear = ItemStack.EMPTY;
        ItemStack partStack = ItemStack.EMPTY;
        ItemStack catalyst = ItemStack.EMPTY;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getCount() != 1) {
                return Optional.empty();
            }
            if (CoreHelper.isSilentGearItem(stack)) {
                if (!gear.isEmpty()) {
                    return Optional.empty();
                }
                gear = stack;
            } else if (SGEXCoreDefinitions.EMBOSSMENT_CORE_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
                // Optional embossment_core catalyst in grid
                continue;
            } else {
                PartInstance partInstance = PartInstance.from(stack);
                if (partInstance != null && partInstance.isValid()) {
                    if (!partStack.isEmpty()) {
                        return Optional.empty();
                    }
                    partStack = stack;
                } else if (isCatalyst(stack)) {
                    if (!catalyst.isEmpty()) {
                        return Optional.empty();
                    }
                    catalyst = stack;
                } else {
                    return Optional.empty();
                }
            }
        }

        List<EmbossmentTraitData> data = EmbossmentTraitData.extractAll(partStack);
        return gear.isEmpty() || partStack.isEmpty() || catalyst.isEmpty() || data.isEmpty()
                ? Optional.empty()
                : Optional.of(new Inputs(gear, data));
    }

    private static Optional<ItemStack> install(Inputs inputs) {
        if (!SGEXCoreDefinitions.isGear(inputs.gear())) {
            return Optional.empty();
        }
        List<EmbossmentTraitData> data = inputs.traits();
        Optional<Item> embossmentCoreItem = BuiltInRegistries.ITEM.getOptional(SGEXCoreDefinitions.EMBOSSMENT_CORE_ID);
        if (embossmentCoreItem.isEmpty()) {
            return Optional.empty();
        }
        ItemStack embossmentCore = new ItemStack(embossmentCoreItem.orElseThrow());
        EmbossmentTraitData.writeAllTo(embossmentCore, data);
        Optional<CoreAttachment> attachment = SGEXCoreDefinitions.attachmentFor(embossmentCore);
        if (attachment.isEmpty()) {
            return Optional.empty();
        }

        InstalledCores installed = CoreHelper.getInstalledCores(inputs.gear());
        Optional<InstalledCores> updated = installed.with(attachment.orElseThrow(), CoreInstallMode.PROGRESSION);
        if (updated.isEmpty()) {
            updated = installed.with(attachment.orElseThrow(), CoreInstallMode.ALLOW_SAME_LEVEL_OVERWRITE);
        }
        if (updated.isEmpty()) {
            return Optional.empty();
        }

        ItemStack result = inputs.gear().copy();
        result.setCount(1);
        result.set(SGEXDataComponents.CORES.get(), updated.orElseThrow());
        return Optional.of(result);
    }

    private static boolean isCatalyst(ItemStack stack) {
        return stack.is(GEMS)
                || stack.is(Items.AMETHYST_SHARD)
                || stack.is(Items.DIAMOND)
                || stack.is(Items.EMERALD)
                || stack.is(Items.PRISMARINE_SHARD);
    }

    private static <T extends CustomRecipe> RecipeSerializer<T> unit(java.util.function.Supplier<T> factory) {
        return new RecipeSerializer<>() {
            private final MapCodec<T> codec = MapCodec.unit(factory);
            private final StreamCodec<RegistryFriendlyByteBuf, T> streamCodec = StreamCodec.of(
                    (buf, recipe) -> {},
                    buf -> factory.get()
            );

            @Override
            public MapCodec<T> codec() {
                return codec;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
                return streamCodec;
            }
        };
    }

    private record Inputs(ItemStack gear, List<EmbossmentTraitData> traits) {
    }
}
