package hmjn023.sgex.module.compat.draconicevolution;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;
import hmjn023.sgex.util.GearExtraction;
import net.minecraft.resources.ResourceLocation;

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

    public static boolean canRemove(ItemStack gear, ResourceLocation family) {
        if (!ModList.get().isLoaded("draconicevolution")) return true;
        if (family.equals(ResourceLocation.parse("sgex:evolved"))) {
            return !DraconicEvolutionApiBridge.hasModules(gear);
        }
        return !family.equals(ResourceLocation.parse("sgex:inject"))
                || DraconicEvolutionApiBridge.canShrinkGrid(gear);
    }

    public static void clearEmptyHost(ItemStack gear) {
        if (ModList.get().isLoaded("draconicevolution")) DraconicEvolutionApiBridge.clearEmptyHost(gear);
    }

    public static boolean hasModules(ItemStack gear) {
        return ModList.get().isLoaded("draconicevolution") && DraconicEvolutionApiBridge.hasModules(gear);
    }

    public static void listModules(ItemStack gear, List<GearExtraction.Entry> entries) {
        if (hasModules(gear)) DraconicEvolutionApiBridge.listModules(gear, entries);
    }

    public static ItemStack extractModule(ItemStack gear, int index, Player player) {
        return hasModules(gear) ? DraconicEvolutionApiBridge.extractModule(gear, index, player) : ItemStack.EMPTY;
    }

    public static float projectileDamage(Player player, ItemStack weapon, float damage) {
        return ModList.get().isLoaded("draconicevolution")
                ? DraconicEvolutionApiBridge.projectileDamage(player, weapon, damage) : damage;
    }

    /** Dispatch an integration's completed attack without loading DE classes when DE is absent. */
    public static void afterExternalHit(Player player, ItemStack weapon, LivingEntity target, DamageSource source) {
        if (ModList.get().isLoaded("draconicevolution")) {
            DraconicEvolutionApiBridge.applyEvolvedHit(player, weapon, target, source);
        }
    }

    /** Returns current and maximum OP, or an empty array if the stack has no DE storage. */
    public static long[] getOPAmount(ItemStack stack) {
        return ModList.get().isLoaded("draconicevolution")
                ? DraconicEvolutionApiBridge.getOPAmount(stack) : new long[0];
    }

    public static Map<String, Object> getDraconicModuleData(ItemStack stack) {
        return ModList.get().isLoaded("draconicevolution")
                ? DraconicEvolutionApiBridge.getModuleProperties(stack) : Map.of();
    }

    public static boolean canSetDraconicModuleData(ItemStack stack, String name, Object value) {
        return ModList.get().isLoaded("draconicevolution")
                && DraconicEvolutionApiBridge.canSetModuleProperty(stack, name, value);
    }

    /** Must be called on the server thread, as the item component is mutated. */
    public static boolean setDraconicModuleData(ItemStack stack, String name, Object value) {
        return ModList.get().isLoaded("draconicevolution")
                && DraconicEvolutionApiBridge.setModuleProperty(stack, name, value);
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
