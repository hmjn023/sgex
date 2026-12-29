package hmjn023.sgex.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.part.PartType;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Builds reconstructed equipment from real Silent Gear parts, retaining their material data. */
public final class ReconstructionPartRecipe extends CustomRecipe {
    public static final RecipeSerializer<ReconstructionPartRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<ReconstructionPartRecipe> codec = MapCodec.unit(
                () -> new ReconstructionPartRecipe(CraftingBookCategory.EQUIPMENT));
        private final StreamCodec<RegistryFriendlyByteBuf, ReconstructionPartRecipe> stream = StreamCodec.of(
                (buf, recipe) -> {}, buf -> new ReconstructionPartRecipe(CraftingBookCategory.EQUIPMENT));
        @Override public MapCodec<ReconstructionPartRecipe> codec() { return codec; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, ReconstructionPartRecipe> streamCodec() { return stream; }
    };

    private static final Map<String, Target> TARGETS = Map.of(
            "catalyst_slashblade", new Target("reforged_slashblade", "reforged_slashblade_blueprint"),
            "catalyst_irons_spellbook", new Target("revival_spellbook", "revival_spellbook_blueprint"),
            "catalyst_kinetic_gun", new Target("blitz_gun", "blitz_gun_blueprint"),
            "catalyst_meka_edge", new Target("meka_edge", ""),
            "catalyst_meka_tool", new Target("meka_tool", "")
    );

    public ReconstructionPartRecipe(CraftingBookCategory category) { super(category); }

    @Override public boolean matches(CraftingInput input, Level level) { return select(input) != null; }
    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        ReconstructionPayload.preserveBlueprints(input, remaining);
        return remaining;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Selection selected = select(input);
        if (selected == null) return ItemStack.EMPTY;
        ItemStack result = selected.gear().construct(selected.parts());
        ReconstructionPayload.inheritCatalyst(selected.catalyst(), result);
        return result;
    }

    private static Selection select(CraftingInput input) {
        ItemStack catalyst = ItemStack.EMPTY;
        String blueprint = "";
        List<PartInstance> parts = new ArrayList<>();
        Set<PartType> types = new HashSet<>();
        Target target = null;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) continue;
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id.getNamespace().equals("sgex") && TARGETS.containsKey(id.getPath())) {
                if (!catalyst.isEmpty()) return null;
                catalyst = stack;
                target = TARGETS.get(id.getPath());
                continue;
            }
            if (id.getNamespace().equals("sgex") && id.getPath().endsWith("_blueprint")) {
                if (!blueprint.isEmpty()) return null;
                blueprint = id.getPath();
                continue;
            }
            PartInstance part = PartInstance.from(stack, false);
            if (part == null || !part.isValid() || !types.add(part.getType())) return null;
            parts.add(part);
        }
        if (target == null || parts.isEmpty() || !target.blueprint().equals(blueprint)) return null;
        // MekaTool is the source for both a rebuilt sword and a paxel; the selected main part chooses the result.
        if (target.item().equals("meka_tool") && parts.stream().anyMatch(part ->
                part.getGearType().matches(GearTypes.SWORD.get()))) {
            target = new Target("meka_edge", "");
        }
        Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("sgex", target.item())).orElse(null);
        if (!(item instanceof GearItem gear)) return null;
        ItemStack blank = new ItemStack(item);
        if (!types.containsAll(gear.getRequiredParts())) return null;
        for (PartInstance part : parts) {
            if (!gear.supportsPart(blank, part)) return null;
        }
        return new Selection(catalyst, gear, List.copyOf(parts));
    }

    private record Target(String item, String blueprint) {}
    private record Selection(ItemStack catalyst, GearItem gear, List<PartInstance> parts) {}
}
