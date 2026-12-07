package hmjn023.sgex.module.compat.botania;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.setup.gear.GearTypes;
import velrondevs.botania.api.item.AncientWillContainer;
import velrondevs.botania.api.item.AncientWillContainer.AncientWillType;
import velrondevs.botania.api.mana.ManaItemHandler;
import velrondevs.botania.common.item.AncientWillItem;

import java.util.Locale;

/**
 * Direct Botania Revived API integration isolated from {@link BotaniaModule}
 * so Botania remains optional at runtime.
 */
final class BotaniaApiBridge {
    private static final ResourceLocation NECTAR_FAMILY =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "nectar");
    private static final int MANA_PER_REPAIR_POINT = 70;
    private static final int MANA_PER_SYNERGY_LEVEL = 20;

    private BotaniaApiBridge() {
    }

    static void register(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        neoForgeEventBus.addListener(BotaniaApiBridge::onPlayerTick);
        neoForgeEventBus.addListener(BotaniaApiBridge::onAnvilUpdate);
    }

    static boolean consumeManaForSynergy(Player player, int totalNectarLevel) {
        if (totalNectarLevel <= 0) {
            return false;
        }
        ItemStack sourceGear = findNectarArmor(player);
        if (sourceGear.isEmpty()) {
            return false;
        }
        int manaCost = MANA_PER_SYNERGY_LEVEL * totalNectarLevel;
        return ManaItemHandler.instance().requestManaExactForTool(sourceGear, player, manaCost, true);
    }

    static boolean hasAncientWill(ItemStack armor, String family) {
        if (armor.isEmpty() || !(armor.getItem() instanceof AncientWillContainer container)) {
            return false;
        }
        AncientWillType willType = toWillType(family);
        return willType != null && container.hasAncientWill(armor, willType);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }
        for (ItemStack armor : player.getArmorSlots()) {
            tryManaRepair(player, armor);
        }
        tryManaRepair(player, player.getMainHandItem());
        tryManaRepair(player, player.getOffhandItem());
    }

    private static void tryManaRepair(Player player, ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamaged() || !CoreHelper.isSilentGearItem(stack)) {
            return;
        }
        int nectarLevel = CoreEffectHandlers.level(stack, NECTAR_FAMILY);
        if (nectarLevel <= 0) {
            return;
        }
        int repairAmount = Math.min(nectarLevel, stack.getDamageValue());
        int manaCost = repairAmount * MANA_PER_REPAIR_POINT;
        if (ManaItemHandler.instance().requestManaExactForTool(stack, player, manaCost, true)) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - repairAmount));
        }
    }

    private static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (left.isEmpty() || right.isEmpty() || !(right.getItem() instanceof AncientWillItem willItem)) {
            return;
        }
        if (!CoreHelper.isSilentGearItem(left)
                || !((GearItem) left.getItem()).getGearType().matches(GearTypes.HELMET.get())) {
            return;
        }
        String key = "will_" + willItem.type.name().toLowerCase(Locale.ROOT);
        if (CompatReflection.getCustomBoolean(left, "botania", key, false)) {
            return;
        }
        ItemStack output = left.copy();
        CompatReflection.setCustomBoolean(output, "botania", key, true);
        event.setOutput(output);
        event.setCost(10);
        event.setMaterialCost(1);
    }

    private static ItemStack findNectarArmor(Player player) {
        for (ItemStack armor : player.getArmorSlots()) {
            if (!armor.isEmpty() && CoreEffectHandlers.level(armor, NECTAR_FAMILY) > 0) {
                return armor;
            }
        }
        return ItemStack.EMPTY;
    }

    private static AncientWillType toWillType(String family) {
        return switch (family) {
            case "ahrim" -> AncientWillType.AHRIM;
            case "dharok" -> AncientWillType.DHAROK;
            case "guthan" -> AncientWillType.GUTHAN;
            case "torag" -> AncientWillType.TORAG;
            case "verac" -> AncientWillType.VERAC;
            case "karil" -> AncientWillType.KARIL;
            default -> null;
        };
    }
}
