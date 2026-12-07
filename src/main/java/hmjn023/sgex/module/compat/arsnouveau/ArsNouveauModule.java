package hmjn023.sgex.module.compat.arsnouveau;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ArsNouveauModule implements SGEXModule {
    static final ResourceLocation REACTIVE_FAMILY = id("reactive");
    static final ResourceLocation ALTERATIVE_FAMILY = id("alterative");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> REACTIVE_CORE =
            core("reactive_core", "reactive", GroupACompatCoreItem.Target.ANY);
    public static final DeferredHolder<Item, Item> ALTERATIVE_CORE =
            core("alterative_core", "alterative", GroupACompatCoreItem.Target.ARMOR);

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        GroupACompatDataComponents.register(modEventBus);
        ITEMS.register(modEventBus);
        if (ModList.get().isLoaded("ars_nouveau")) {
            ArsNouveauApiBridge.initialize(modEventBus, neoForgeEventBus);
        }
    }

    private static DeferredHolder<Item, Item> core(String id, String family, GroupACompatCoreItem.Target target) {
        return ITEMS.register(id, () -> new GroupACompatCoreItem(new Item.Properties(), family, 1, target));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
    }
}
