package hmjn023.sgex.item;

import hmjn023.sgex.core.ArcaneArmorCore;
import hmjn023.sgex.registry.SGEXRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class SGEXItems {
    public static final DeferredHolder<Item, Item> RECONSTRUCTION_CORE = item("reconstruction_core");
    public static final DeferredHolder<Item, Item> RECONSTRUCTION_TEMPLATE = item("reconstruction_template");
    public static final DeferredHolder<Item, Item> EMBOSSMENT_CORE = item("embossment_core");
    public static final DeferredHolder<Item, Item> CELESTIAL_CORE = item("celestial_core");
    public static final DeferredHolder<Item, Item> ARCANE_ARMOR_CORE = SGEXRegistries.ITEMS.register(
            ArcaneArmorCore.ITEM_PATH, () -> new Item(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, Item> ETHERIC_INGOT = item("etheric_ingot");
    public static final DeferredHolder<Item, Item> ETHERIC_NUGGET = item("etheric_nugget");
    public static final DeferredHolder<Item, BlockItem> ETHERIC_BLOCK = blockItem("etheric_block", "etheric");

    public static final DeferredHolder<Item, Item> OD_INGOT = item("od_ingot");
    public static final DeferredHolder<Item, Item> OD_NUGGET = item("od_nugget");
    public static final DeferredHolder<Item, BlockItem> OD_BLOCK = blockItem("od_block", "od");

    public static final DeferredHolder<Item, Item> ASTRAL_INGOT = item("astral_ingot");
    public static final DeferredHolder<Item, Item> ASTRAL_NUGGET = item("astral_nugget");
    public static final DeferredHolder<Item, BlockItem> ASTRAL_BLOCK = blockItem("astral_block", "astral");

    public static final DeferredHolder<Item, BlockItem> GEAR_WORKBENCH =
            SGEXRegistries.ITEMS.register("gear_workbench", () -> new BlockItem(
                    hmjn023.sgex.block.SGEXBlocks.GEAR_WORKBENCH.get(), new Item.Properties()
            ));
    public static final DeferredHolder<Item, BlockItem> FLUID_TRANSMUTER =
            SGEXRegistries.ITEMS.register("fluid_transmuter", () -> new BlockItem(
                    hmjn023.sgex.block.SGEXBlocks.FLUID_TRANSMUTER.get(), new Item.Properties()
            ));

    private SGEXItems() {
    }

    private static DeferredHolder<Item, Item> item(String id) {
        return SGEXRegistries.ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    private static DeferredHolder<Item, BlockItem> blockItem(String id, String blockPath) {
        return SGEXRegistries.ITEMS.register(id, () -> new BlockItem(
                hmjn023.sgex.block.SGEXBlocks.materialBlock(blockPath).get(), new Item.Properties()
        ));
    }

    public static void register() {
        // Loads this class so all item entries are registered before registry events fire.
    }
}
