package hmjn023.sgex.module.compat.create;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CreateModule implements SGEXModule {
    private static final ResourceLocation CARDBOARD_FAMILY = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "cardboard");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> CARDBOARD_CORE = ITEMS.register(
            "cardboard_core",
            () -> new GroupACompatCoreItem(new Item.Properties(), "cardboard", 1, GroupACompatCoreItem.Target.ARMOR)
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        GroupACompatDataComponents.register(modEventBus);
        ITEMS.register(modEventBus);
        neoForgeEventBus.addListener(CreateModule::onTargetChange);
        neoForgeEventBus.addListener(CreateModule::onLivingVisibility);
    }

    private static void onTargetChange(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player player && isCardboardStealthActive(player)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    private static void onLivingVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player && isCardboardStealthActive(player)) {
            event.modifyVisibility(0.0D);
        }
    }

    private static boolean isCardboardStealthActive(Player player) {
        if (!player.isShiftKeyDown() || player.isFallFlying()) {
            return false;
        }
        for (var armor : player.getArmorSlots()) {
            if (CoreHelper.hasCore(armor, CARDBOARD_FAMILY)) {
                return true;
            }
        }
        return false;
    }
}
