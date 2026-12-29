package hmjn023.sgex.recipe;

import hmjn023.sgex.registry.SGEXDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.fml.ModList;

import java.util.List;

/** Component transfer shared by equipment construction and optional core installation. */
public final class ReconstructionPayload {
    private ReconstructionPayload() {
    }

    static void preserveBlueprints(CraftingInput input, NonNullList<ItemStack> remaining) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id.getNamespace().equals("sgex") && id.getPath().endsWith("_blueprint")) {
                remaining.set(i, stack.copyWithCount(1));
            }
        }
    }

    /** Refresh stored source data from the consumed gear before returning its catalyst. */
    public static ItemStack recoverCatalyst(ItemStack gear, ItemStack catalyst) {
        if (gear.isEmpty() || catalyst.isEmpty()) return ItemStack.EMPTY;
        ItemStack source = catalyst.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                ItemContainerContents.EMPTY).copyOne();
        String catalystId = BuiltInRegistries.ITEM.getKey(catalyst.getItem()).getPath();
        boolean capturedSource = !source.isEmpty();
        boolean slashblade = catalystId.equals("catalyst_slashblade");
        // Old catalysts with a preserved source were consuming; an unmarked catalyst without
        // a source uses the conservative appearance-only policy rather than duplicating a blade.
        boolean fullInherit = catalyst.getOrDefault(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get(), capturedSource);
        if (!capturedSource && slashblade && ModList.get().isLoaded("slashblade")) {
            return CatalystSmithingRecipe.buildCatalyst(gear, new ItemStack(catalyst.getItem()), true, fullInherit);
        }
        if (!capturedSource) source = catalyst.copyWithCount(1);

        // Refresh every transferable type present on either stack. This also removes source
        // values that were removed while using the reconstructed equipment.
        java.util.Set<DataComponentType<?>> types = new java.util.HashSet<>();
        source.getComponentsPatch().entrySet().forEach(entry -> types.add(entry.getKey()));
        gear.getComponentsPatch().entrySet().forEach(entry -> types.add(entry.getKey()));
        for (DataComponentType<?> type : types) {
            if (isTransferable(type)) copyCurrentComponent(gear, source, type);
        }
        ItemStack recovered = capturedSource
                ? CatalystSmithingRecipe.buildCatalyst(source, new ItemStack(catalyst.getItem()),
                        slashblade, fullInherit)
                : source;
        if (ModList.get().isLoaded("mekanism")
                && recovered.getItem() instanceof hmjn023.sgex.module.compat.mekanism.MekanicCoreItem) {
            hmjn023.sgex.module.compat.mekanism.MekanicCoreItem.updateRecoveredCatalyst(gear, recovered);
        }
        return recovered;
    }

    private static boolean isTransferable(DataComponentType<?> type) {
        if (type == DataComponents.CUSTOM_DATA || type == DataComponents.CUSTOM_NAME
                || type == DataComponents.LORE || type == DataComponents.ENCHANTMENTS
                || type == DataComponents.STORED_ENCHANTMENTS || type == DataComponents.REPAIR_COST) return true;
        var id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
        if (id == null) return false;
        if (id.getNamespace().equals("minecraft")) {
            // Mutable vanilla storage must be synchronized as well: otherwise recovering
            // the catalyst would resurrect items or projectiles removed from the gear.
            return switch (id.getPath()) {
                case "container", "bundle_contents", "charged_projectiles", "container_loot",
                        "block_entity_data", "entity_data", "bucket_entity_data", "potion_contents",
                        "fireworks", "firework_explosion", "map_id" -> true;
                default -> false;
            };
        }
        return !id.getNamespace().equals("silentgear") && !id.getNamespace().equals("sgex");
    }

    private static <T> void copyCurrentComponent(ItemStack source, ItemStack target, DataComponentType<T> type) {
        T value = source.get(type);
        if (value == null) target.remove(type);
        else target.set(type, value);
    }

    static void inheritMekanicCore(ItemStack catalyst, ItemStack result) {
        if (!result.isEmpty() && ModList.get().isLoaded("mekanism")
                && catalyst.getItem() instanceof hmjn023.sgex.module.compat.mekanism.MekanicCoreItem) {
            hmjn023.sgex.module.compat.mekanism.MekanicCoreItem.inheritPayload(catalyst, result);
        }
    }

    static void inheritCatalyst(ItemStack catalyst, ItemStack result) {
        ItemStack source = catalyst.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                ItemContainerContents.EMPTY).copyOne();
        if (source.isEmpty()) source = catalyst;
        var targetPatch = result.getComponentsPatch();
        result.applyComponents(source.getComponentsPatch().forget(type ->
                type == SGEXDataComponents.CATALYST_SOURCE.get()
                        || type == SGEXDataComponents.RECONSTRUCTION_CATALYST.get()
                        || type == SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get()
                        || type == DataComponents.ATTRIBUTE_MODIFIERS
                        || type == DataComponents.MAX_STACK_SIZE
                        || type == DataComponents.MAX_DAMAGE
                        || type == DataComponents.DAMAGE
                        || type == DataComponents.CUSTOM_DATA
                        || targetPatch.get(type) != null));
        CustomData nativeData = source.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (!nativeData.isEmpty()) {
            CustomData.update(DataComponents.CUSTOM_DATA, result, data -> data.merge(nativeData.copyTag()));
        }
        // Preserve attributes not already supplied by the target gear, without replacing its statistics.
        ItemAttributeModifiers attributes = result.getAttributeModifiers();
        for (ItemAttributeModifiers.Entry entry : source.getAttributeModifiers().modifiers()) {
            boolean supplied = attributes.modifiers().stream().anyMatch(existing ->
                    existing.attribute().equals(entry.attribute()) && existing.slot().equals(entry.slot()));
            if (!supplied) attributes = attributes.withModifierAdded(entry.attribute(), entry.modifier(), entry.slot());
        }
        if (!attributes.modifiers().isEmpty()) result.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes);

        String catalystId = BuiltInRegistries.ITEM.getKey(catalyst.getItem()).getPath();
        if (catalystId.equals("catalyst_irons_spellbook") && ModList.get().isLoaded("irons_spellbooks")) {
            hmjn023.sgex.module.compat.irons.RevivalSpellbookItem.copySpellData(source, result);
        }
        if (catalystId.equals("catalyst_slashblade") && ModList.get().isLoaded("slashblade")) {
            hmjn023.sgex.module.compat.slashblade.SlashBladeModule.applyCatalystStateToBlade(catalyst, result);
        }
        inheritMekanicCore(catalyst, result);
        // Salvaging the reconstructed item must return the original catalyst and its payload.
        result.set(SGEXDataComponents.RECONSTRUCTION_CATALYST.get(),
                ItemContainerContents.fromItems(List.of(catalyst.copyWithCount(1))));
    }
}
