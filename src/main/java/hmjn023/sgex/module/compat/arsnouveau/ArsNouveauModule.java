// SPDX-License-Identifier: GPL-3.0-only
// Integration based on TicEXArsModule (LGPL-3.0-only), (c) 2025, 2026 Moffy.
// Adapted for Silent Gear by hmjn023, 2026-12-30. See THIRD_PARTY_NOTICES.md.

package hmjn023.sgex.module.compat.arsnouveau;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.core.ArcaneArmorCore;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.GearExtraction;
import java.util.List;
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

    public static boolean hasReactive(ItemStack stack) {
        return CoreHelper.hasCore(stack, REACTIVE_FAMILY);
    }

    public static boolean castReactiveSpell(Player player, ItemStack stack) {
        return ModList.get().isLoaded("ars_nouveau") && ArsNouveauApiBridge.tryReactiveCast(player, stack);
    }

    public static boolean hasAlterative(ItemStack gear) {
        return CoreHelper.hasCore(gear, ALTERATIVE_FAMILY);
    }

    public static boolean isAlterative(ResourceLocation family) {
        return ALTERATIVE_FAMILY.equals(family);
    }

    public static boolean canRemove(ItemStack gear, ResourceLocation family) {
        return !isAlterative(family) || !ModList.get().isLoaded("ars_nouveau")
                || !ArsNouveauApiBridge.hasThreads(gear);
    }

    public static boolean hasThreads(ItemStack gear) {
        return ModList.get().isLoaded("ars_nouveau") && ArsNouveauApiBridge.hasThreads(gear);
    }

    public static void listThreads(ItemStack gear, List<GearExtraction.Entry> entries) {
        if (hasThreads(gear)) ArsNouveauApiBridge.listThreads(gear, entries);
    }

    public static ItemStack extractThread(ItemStack gear, int index) {
        return hasThreads(gear) ? ArsNouveauApiBridge.extractThread(gear, index) : ItemStack.EMPTY;
    }

    public static void copyArmorThreads(ItemStack source, ItemStack target) {
        if (ModList.get().isLoaded("ars_nouveau")) {
            ArsNouveauApiBridge.copyArmorThreads(source, target);
        }
    }

    public static void stripArmorThreads(ItemStack source) {
        if (ModList.get().isLoaded("ars_nouveau")) {
            ArsNouveauApiBridge.stripArmorThreads(source);
        }
    }

    public static void recoverArmorThreads(ItemStack gear, ItemStack core) {
        if (!ModList.get().isLoaded("ars_nouveau")) return;
        ItemStack source = core.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(), ItemContainerContents.EMPTY)
                .copyOne();
        if (!ArcaneArmorCore.isArsArmor(source)) return;
        ArsNouveauApiBridge.copyArmorThreads(gear, source);
        core.set(SGEXDataComponents.CATALYST_SOURCE.get(), ItemContainerContents.fromItems(List.of(source)));
        ArsNouveauApiBridge.clearArmorThreads(gear);
    }

    private static DeferredHolder<Item, Item> core(String id, String family, GroupACompatCoreItem.Target target) {
        return ITEMS.register(id, () -> new GroupACompatCoreItem(new Item.Properties(), family, 1, target));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
    }
}
