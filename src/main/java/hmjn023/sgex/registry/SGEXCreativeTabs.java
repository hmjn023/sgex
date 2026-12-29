package hmjn023.sgex.registry;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.recipe.WeaponExamples;
import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.item.SGEXItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.LinkedHashSet;
import java.util.Set;

public final class SGEXCreativeTabs {
    // Keep old registry entries loadable without advertising retired recipes.
    public static final Set<String> RETIRED = Set.of(
            "mekanic_core", "catalyst_meka_edge", "resonance_gauntlet_blueprint", "koshirae_core", "hidden_proud_core");

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SGEX_TAB =
            SGEXRegistries.CREATIVE_TABS.register(SGEX.MODID, () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.sgex.main"))
                    .icon(() -> new ItemStack(SGEXItems.RECONSTRUCTION_CORE.get()))
                    .displayItems((parameters, output) -> {
                        Set<Item> added = new LinkedHashSet<>();
                        add(output, added, SGEXItems.RECONSTRUCTION_CORE.get());
                        add(output, added, SGEXItems.RECONSTRUCTION_TEMPLATE.get());
                        add(output, added, SGEXItems.EMBOSSMENT_CORE.get());
                        add(output, added, SGEXItems.CELESTIAL_CORE.get());
                        add(output, added, SGEXItems.ETHERIC_INGOT.get());
                        add(output, added, SGEXItems.ETHERIC_NUGGET.get());
                        add(output, added, SGEXBlocks.ETHERIC_BLOCK.asItem());
                        add(output, added, SGEXItems.OD_INGOT.get());
                        add(output, added, SGEXItems.OD_NUGGET.get());
                        add(output, added, SGEXBlocks.OD_BLOCK.asItem());
                        add(output, added, SGEXItems.ASTRAL_INGOT.get());
                        add(output, added, SGEXItems.ASTRAL_NUGGET.get());
                        add(output, added, SGEXBlocks.ASTRAL_BLOCK.asItem());
                        add(output, added, SGEXBlocks.FLUID_TRANSMUTER.asItem());
                        add(output, added, SGEXBlocks.GEAR_WORKBENCH.asItem());

                        BuiltInRegistries.ITEM.entrySet().stream()
                                .filter(entry -> entry.getKey().location().getNamespace().equals(SGEX.MODID))
                                .filter(entry -> !entry.getKey().location().getPath().equals("mekanic_arrow"))
                                .filter(entry -> !RETIRED.contains(entry.getKey().location().getPath()))
                                .sorted(java.util.Comparator.comparing(entry -> entry.getKey().location().getPath()))
                                .map(java.util.Map.Entry::getValue)
                                .forEach(item -> {
                                    if (added.add(item)) {
                                        ItemStack stack = WeaponExamples.create(item, parameters.holders());
                                        if (!stack.isEmpty()) output.accept(stack);
                                    }
                                });
                    })
                    .build());

    private SGEXCreativeTabs() {
    }

    private static void add(CreativeModeTab.Output output, Set<Item> added, Item item) {
        if (added.add(item)) {
            output.accept(item);
        }
    }

    public static void register() {
        // Loads this class so the creative tab is registered before registry events fire.
    }
}
