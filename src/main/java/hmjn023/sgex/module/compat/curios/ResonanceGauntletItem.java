package hmjn023.sgex.module.compat.curios;

import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.ArrayList;
import java.util.List;

public final class ResonanceGauntletItem extends Item implements GearItem {
    private static final int DEFAULT_INVENTORY_SIZE = 6;
    private static final int MENU_SLOTS = 9;

    public ResonanceGauntletItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public GearType getGearType() {
        return GearTypes.BRACELET.get();
    }

    public static int capacity(ItemStack gauntlet) {
        int incomparable = CoreEffectHandlers.effectiveTraitLevel(gauntlet, "incomparable");
        return Math.min(MENU_SLOTS, Math.max(DEFAULT_INVENTORY_SIZE, incomparable));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gauntlet = player.getItemInHand(hand);
        List<ItemStack> inventory = mutableContents(gauntlet);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack held = player.getItemInHand(otherHand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                openInventory(player, gauntlet);
            }
            return InteractionResultHolder.sidedSuccess(gauntlet, level.isClientSide);
        }

        if (CoreHelper.isSilentGearItem(held) && inventory.size() < capacity(gauntlet)) {
            if (!level.isClientSide) {
                ItemStack stored = held.copyWithCount(1);
                inventory.add(stored);
                held.shrink(1);
                writeContents(gauntlet, inventory);
            }
            return InteractionResultHolder.sidedSuccess(gauntlet, level.isClientSide);
        }

        if (!inventory.isEmpty()) {
            if (!level.isClientSide) {
                launchNextProjectile(player, gauntlet);
            }
            return InteractionResultHolder.sidedSuccess(gauntlet, level.isClientSide);
        }
        return InteractionResultHolder.pass(gauntlet);
    }

    public static boolean launchNextProjectile(Player player, ItemStack gauntlet) {
        if (player == null || gauntlet.isEmpty() || !(gauntlet.getItem() instanceof ResonanceGauntletItem)) {
            return false;
        }
        List<ItemStack> inventory = mutableContents(gauntlet);
        if (inventory.isEmpty()) {
            return false;
        }
        ItemStack thrown = inventory.remove(0);
        HomingGearProjectile projectile = new HomingGearProjectile(player.level(), player, thrown);
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 0.8F, 0.5F);
        player.level().addFreshEntity(projectile);
        writeContents(gauntlet, inventory);
        return true;
    }

    public static void openInventory(Player player, ItemStack gauntlet) {
        int maxCapacity = capacity(gauntlet);
        SimpleContainer container = new SimpleContainer(MENU_SLOTS) {
            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return slot < maxCapacity && CoreHelper.isSilentGearItem(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public void stopOpen(Player opener) {
                super.stopOpen(opener);
                List<ItemStack> valid = new ArrayList<>();
                for (int slot = 0; slot < getContainerSize(); slot++) {
                    ItemStack stack = getItem(slot);
                    if (stack.isEmpty()) {
                        continue;
                    }
                    if (slot < maxCapacity && CoreHelper.isSilentGearItem(stack) && valid.size() < maxCapacity) {
                        valid.add(stack.copyWithCount(1));
                        if (stack.getCount() > 1) {
                            ItemStack overflow = stack.copyWithCount(stack.getCount() - 1);
                            if (!opener.getInventory().add(overflow)) {
                                opener.drop(overflow, false);
                            }
                        }
                    } else {
                        if (!opener.getInventory().add(stack)) {
                            opener.drop(stack, false);
                        }
                    }
                }
                writeContents(gauntlet, valid);
            }
        };
        List<ItemStack> current = contents(gauntlet);
        for (int i = 0; i < Math.min(current.size(), maxCapacity); i++) {
            container.setItem(i, current.get(i).copy());
        }
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new ChestMenu(
                        MenuType.GENERIC_9x1, containerId, playerInventory, container, 1
                ),
                gauntlet.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)
                        ? gauntlet.getHoverName()
                        : Component.translatable("item.sgex.resonance_gauntlet")
        ));
    }

    public static List<ItemStack> contents(ItemStack stack) {
        return List.copyOf(stack.getOrDefault(GroupACompatDataComponents.GAUNTLET_INVENTORY.get(), List.of()));
    }

    private static List<ItemStack> mutableContents(ItemStack stack) {
        return new ArrayList<>(contents(stack));
    }

    private static void writeContents(ItemStack stack, List<ItemStack> contents) {
        if (contents.isEmpty()) {
            stack.remove(GroupACompatDataComponents.GAUNTLET_INVENTORY.get());
        } else {
            stack.set(GroupACompatDataComponents.GAUNTLET_INVENTORY.get(), List.copyOf(contents));
        }
    }
}
