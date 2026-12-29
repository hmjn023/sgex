package hmjn023.sgex.module.compat.create;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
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
    }

    /** Mirrors Create's stealth hook for a full set of cardboard-enhanced gear. */
    public static boolean hasCardboardStealth(Entity entity) {
        if (!(entity instanceof LivingEntity living) || living.getPose() != Pose.CROUCHING
                || (living instanceof Player player && player.getAbilities().flying)) {
            return false;
        }
        for (var armor : living.getArmorSlots()) {
            if (!CoreHelper.isSilentGearItem(armor) || !CoreHelper.hasCore(armor, CARDBOARD_FAMILY)) {
                return false;
            }
        }
        return true;
    }

}
