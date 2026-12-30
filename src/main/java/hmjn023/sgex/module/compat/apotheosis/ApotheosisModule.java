package hmjn023.sgex.module.compat.apotheosis;

import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apothic_enchanting.asm.EnchHooks;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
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
        neoForgeEventBus.addListener(ApotheosisModule::onItemTooltip);
    }

    private static DeferredHolder<Item, Item> core(String id, String family) {
        return ITEMS.register(id, () -> new GroupACompatCoreItem(
                new Item.Properties(), family, 1, GroupACompatCoreItem.Target.ANY
        ));
    }

    private static int resolveMaxLevel(Holder<Enchantment> enchantment) {
        int vanillaMax = enchantment.value().getMaxLevel();
        if (ModList.get().isLoaded("apothic_enchanting")) {
            try {
                return Math.max(vanillaMax, EnchHooks.getMaxLevel(enchantment.value()));
            } catch (LinkageError ignored) {
                return vanillaMax;
            }
        }
        return vanillaMax;
    }

    /** Skip entries vanilla would clamp, leaving other book entries and renames available. */
    public static ItemEnchantments filterAnvilBook(ItemStack gear, ItemStack book, ItemEnchantments incoming) {
        if (!(book.getItem() instanceof EnchantedBookItem) || !CoreHelper.isSilentGearItem(gear)
                || !(CoreHelper.hasCore(gear, id("overload")) || CoreHelper.hasCore(gear, id("override")))) {
            return incoming;
        }
        var existing = gear.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        var filtered = new ItemEnchantments.Mutable(incoming);
        filtered.removeIf(key -> existing.getLevel(key) > key.value().getMaxLevel());
        return filtered.toImmutable();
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
            int vanillaMax = enchantment.value().getMaxLevel();
            if (override && oldLevel >= vanillaMax && bookLevel >= vanillaMax) {
                // TiCEX Override operates on an already-maxed enchantment and raises
                // the input book's level by one, rather than adding both levels.
                newLevel = Math.min(overrideLimit, bookLevel + 1);
            } else if (overload) {
                int maxLevel = resolveMaxLevel(enchantment);
                int combined = oldLevel == bookLevel ? oldLevel + 1 : Math.max(oldLevel, bookLevel);
                // The original Overload installs a new book enchantment at its
                // supplied level; only combining an existing entry uses the cap.
                newLevel = oldLevel == 0 ? bookLevel : Math.min(maxLevel, combined);
            } else {
                continue;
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

    private static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!CoreHelper.isSilentGearItem(stack) || !ModList.get().isLoaded("apotheosis")) {
            return;
        }
        try {
            if (!AffixHelper.hasAffixes(stack)) {
                return;
            }
            ItemEnchantments base = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            for (var entry : base.entrySet()) {
                Holder<Enchantment> ench = entry.getKey();
                int storedLevel = entry.getIntValue();
                int effectiveLevel = stack.getEnchantmentLevel(ench);
                if (effectiveLevel > storedLevel) {
                    int bonus = effectiveLevel - storedLevel;
                    event.getToolTip().add(Component.empty()
                            .append(ench.value().description().copy())
                            .append(Component.literal(" (" + storedLevel + " + " + bonus + ")"))
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            }
        } catch (LinkageError ignored) {
            // Apotheosis runtime absent in unit tests.
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("sgex", path);
    }
}
