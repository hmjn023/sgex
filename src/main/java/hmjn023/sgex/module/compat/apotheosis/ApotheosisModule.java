package hmjn023.sgex.module.compat.apotheosis;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ApotheosisModule implements SGEXModule {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> OVERLOAD_CORE = core("overload_core", "overload");
    public static final DeferredHolder<Item, Item> OVERRIDE_CORE = core("override_core", "override");

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        GroupACompatDataComponents.register(modEventBus);
        ITEMS.register(modEventBus);
        neoForgeEventBus.addListener(ApotheosisModule::onAnvilUpdate);
    }

    private static DeferredHolder<Item, Item> core(String id, String family) {
        return ITEMS.register(id, () -> new GroupACompatCoreItem(
                new Item.Properties(), family, 1, GroupACompatCoreItem.Target.ANY
        ));
    }

    private static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack gear = event.getLeft();
        ItemStack book = event.getRight();
        if (!CoreHelper.isSilentGearItem(gear) || !(book.getItem() instanceof EnchantedBookItem)) {
            return;
        }
        boolean overload = CoreHelper.hasCore(gear, id("overload"));
        boolean override = CoreHelper.hasCore(gear, id("override"));
        if (!overload && !override) {
            return;
        }

        ItemEnchantments stored = book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (stored.isEmpty()) {
            return;
        }
        ItemStack output = gear.copy();
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(
                output.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY)
        );
        int overrideLimit = SGEXConfig.OVERRIDE_LEVEL_LIMIT.get();
        boolean changed = false;
        for (var entry : stored.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            int bookLevel = entry.getIntValue();
            if (!overload) {
                boolean compatible = true;
                for (Holder<Enchantment> existing : merged.keySet()) {
                    if (!existing.equals(enchantment) && !Enchantment.areCompatible(existing, enchantment)) {
                        compatible = false;
                        break;
                    }
                }
                if (!compatible) {
                    continue;
                }
            }
            int oldLevel = merged.getLevel(enchantment);
            int newLevel;
            if (override) {
                newLevel = Math.min(overrideLimit, oldLevel + bookLevel);
            } else {
                int vanillaMax = enchantment.value().getMaxLevel();
                int combined = oldLevel == bookLevel ? oldLevel + 1 : Math.max(oldLevel, bookLevel);
                newLevel = Math.min(vanillaMax, combined);
            }
            if (newLevel > oldLevel) {
                merged.set(enchantment, newLevel);
                changed = true;
            }
        }
        if (!changed) {
            return;
        }
        output.set(DataComponents.ENCHANTMENTS, merged.toImmutable());
        event.setOutput(output);
        event.setCost(Math.max(1, event.getCost()));
        event.setMaterialCost(1);
    }

    private static net.minecraft.resources.ResourceLocation id(String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sgex", path);
    }
}
