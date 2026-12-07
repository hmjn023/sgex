package hmjn023.sgex.module.compat.draconicevolution;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class DraconicEvolutionModule implements SGEXModule {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> DRACONIUM_CRYSTAL = item("draconium_crystal");
    public static final DeferredHolder<Item, Item> WYVERN_CRYSTAL = item("wyvern_crystal");
    public static final DeferredHolder<Item, Item> DRACONIC_CRYSTAL = item("draconic_crystal");
    public static final DeferredHolder<Item, Item> CHAOTIC_CRYSTAL = item("chaotic_crystal");
    public static final DeferredHolder<Item, Item> DRACONIUM_EVOLVED_CORE = core("draconium_evolved_core", 1);
    public static final DeferredHolder<Item, Item> WYVERN_EVOLVED_CORE = core("wyvern_evolved_core", 2);
    public static final DeferredHolder<Item, Item> DRACONIC_EVOLVED_CORE = core("draconic_evolved_core", 3);
    public static final DeferredHolder<Item, Item> CHAOTIC_EVOLVED_CORE = core("chaotic_evolved_core", 4);
    public static final DeferredHolder<Item, Item> INJECT_CORE = ITEMS.register(
            "inject_core",
            () -> new GroupACompatCoreItem(new Item.Properties(), "inject", 1, GroupACompatCoreItem.Target.ANY)
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        GroupACompatDataComponents.register(modEventBus);
        ITEMS.register(modEventBus);
        if (ModList.get().isLoaded("draconicevolution")) {
            DraconicEvolutionApiBridge.initialize(modEventBus, neoForgeEventBus);
        }
    }

    private static DeferredHolder<Item, Item> item(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    private static DeferredHolder<Item, Item> core(String id, int tier) {
        return ITEMS.register(id, () -> new GroupACompatCoreItem(
                new Item.Properties(),
                "evolved",
                tier,
                GroupACompatCoreItem.Target.ANY
        ));
    }
}
