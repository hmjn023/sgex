package hmjn023.sgex.module.compat.curios;

import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.compat.cctweaked.CCTweakedModule;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.TreeMap;

public final class ResonanceGauntletItem extends Item implements GearItem {
    private static final int DEFAULT_INVENTORY_SIZE = 6;
    private static final int PAGE_SIZE = 45;
    private static final int NAVIGATION_START = 45;
    private static final int NAVIGATION_END = 54;
    private static final int SHOT_COOLDOWN_TICKS = 15;
    // Cooldowns are transient, just as they were on the original item capability.
    private static final Map<Player, Map<ItemStack, Map<Integer, Long>>> SHOT_COOLDOWNS = new WeakHashMap<>();

    public ResonanceGauntletItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public GearType getGearType() {
        return GearTypes.BRACELET.get();
    }

    public static int capacity(ItemStack gauntlet) {
        int incomparable = CoreEffectHandlers.effectiveTraitLevel(gauntlet, "incomparable");
        return Math.max(DEFAULT_INVENTORY_SIZE, incomparable);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gauntlet = player.getItemInHand(hand);
        TreeMap<Integer, ItemStack> inventory = indexedContents(gauntlet);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack held = player.getItemInHand(otherHand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                openInventory(player, gauntlet);
            }
            return InteractionResultHolder.sidedSuccess(gauntlet, level.isClientSide);
        }

        int freeSlot = firstFreeSlot(inventory, capacity(gauntlet));
        if (isStorableGear(held) && freeSlot >= 0) {
            if (!level.isClientSide) {
                ItemStack stored = held.copyWithCount(1);
                inventory.put(freeSlot, stored);
                held.shrink(1);
                writeIndexedContents(gauntlet, inventory);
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
        return launchNextProjectile(player, gauntlet, true);
    }

    /** Computer-triggered shots can skip starting the cooldown, as in TiCEX. */
    public static boolean launchNextProjectile(Player player, ItemStack gauntlet, boolean useCooldown) {
        if (player == null || gauntlet.isEmpty() || !(gauntlet.getItem() instanceof ResonanceGauntletItem)) {
            return false;
        }
        if (ModList.get().isLoaded("computercraft") && !CCTweakedModule.isFeatureEnabled(player, "incomparable")) {
            return false;
        }
        TreeMap<Integer, ItemStack> inventory = indexedContents(gauntlet);
        if (inventory.isEmpty()) {
            return false;
        }
        Map<Integer, Long> cooldowns = SHOT_COOLDOWNS
                .computeIfAbsent(player, ignored -> new WeakHashMap<>())
                .computeIfAbsent(gauntlet, ignored -> new HashMap<>());
        long now = player.level().getGameTime();
        cooldowns.values().removeIf(until -> until <= now);
        List<Integer> available = new ArrayList<>();
        for (Map.Entry<Integer, ItemStack> entry : inventory.entrySet()) {
            int slot = entry.getKey();
            if (slot < capacity(gauntlet) && !entry.getValue().isEmpty()
                    && now >= cooldowns.getOrDefault(slot, 0L)) {
                available.add(slot);
            }
        }
        if (available.isEmpty()) {
            return false;
        }
        int slot = available.get(player.getRandom().nextInt(available.size()));
        // The projectile is a copy; firing must never consume the stored gear.
        ItemStack thrown = inventory.get(slot);
        HomingGearProjectile projectile = new HomingGearProjectile(player.level(), player, thrown);
        double angle = 2.0D * Math.PI / available.size() * slot - player.tickCount * 0.07D
                + Math.toRadians(player.getYRot());
        double radius = 1.2D + Math.ceil(capacity(gauntlet) / 6.0D) * 0.2D;
        Vec3 origin = player.position().add(new Vec3(Math.cos(angle), 1.25D, Math.sin(angle)).scale(radius));
        projectile.setPos(origin.x, origin.y, origin.z);
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 3.0F, 0.0F);
        if (!player.level().addFreshEntity(projectile)) {
            return false;
        }
        if (useCooldown) {
            cooldowns.put(slot, now + SHOT_COOLDOWN_TICKS);
        }
        return true;
    }

    public static void openInventory(Player player, ItemStack gauntlet) {
        int maxCapacity = capacity(gauntlet);
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new GauntletMenu(containerId, playerInventory, gauntlet, maxCapacity),
                gauntlet.has(DataComponents.CUSTOM_NAME)
                        ? gauntlet.getHoverName()
                        : Component.translatable("item.sgex.resonance_gauntlet")
        ));
    }

    private static boolean isStorableGear(ItemStack stack) {
        // A gauntlet may not contain itself (or another inventory-bearing gauntlet).
        return !(stack.getItem() instanceof ResonanceGauntletItem) && CoreHelper.isSilentGearItem(stack);
    }

    /** Server-side paginated storage using the vanilla six-row chest screen. */
    static final class GauntletMenu extends ChestMenu {
        private final ItemStack gauntlet;
        private final int maxCapacity;
        private final boolean paged;
        private final PageContainer pageContainer;
        private int page;
        private Map<Integer, ItemStack> baseline;

        GauntletMenu(int id, net.minecraft.world.entity.player.Inventory inventory, ItemStack gauntlet, int capacity) {
            this(id, inventory, gauntlet, Math.max(1, capacity), new PageContainer(Math.max(1, capacity)));
        }

        private GauntletMenu(int id, net.minecraft.world.entity.player.Inventory inventory, ItemStack gauntlet,
                int capacity, PageContainer container) {
            super(menuType(capacity), id, inventory, container, menuRows(capacity));
            this.gauntlet = gauntlet;
            this.maxCapacity = capacity;
            this.paged = capacity > PAGE_SIZE;
            this.pageContainer = container;
            loadPage();
        }

        private static int menuRows(int capacity) {
            return capacity > PAGE_SIZE ? 6 : Math.max(1, (capacity + 8) / 9);
        }

        private static MenuType<ChestMenu> menuType(int capacity) {
            return switch (menuRows(capacity)) {
                case 1 -> MenuType.GENERIC_9x1;
                case 2 -> MenuType.GENERIC_9x2;
                case 3 -> MenuType.GENERIC_9x3;
                case 4 -> MenuType.GENERIC_9x4;
                case 5 -> MenuType.GENERIC_9x5;
                default -> MenuType.GENERIC_9x6;
            };
        }

        private int maxPage() {
            return (maxCapacity - 1) / PAGE_SIZE;
        }

        private void loadPage() {
            pageContainer.page = page;
            pageContainer.clearContent();
            TreeMap<Integer, ItemStack> stored = indexedContents(gauntlet);
            int start = page * PAGE_SIZE;
            int pageLimit = Math.min(PAGE_SIZE, maxCapacity - page * PAGE_SIZE);
            for (int slot = 0; slot < pageLimit; slot++) {
                ItemStack stack = stored.get(start + slot);
                if (stack != null) {
                    pageContainer.setItem(slot, stack.copy());
                }
            }
            if (paged) {
                if (page > 0) {
                    pageContainer.setItem(NAVIGATION_START, button(Items.ARROW,
                            Component.translatable("gui.sgex.gauntlet.previous_page")));
                }
                pageContainer.setItem(49, button(Items.PAPER,
                        Component.translatable("gui.sgex.gauntlet.page", page + 1, maxPage() + 1)));
                if (page < maxPage()) {
                    pageContainer.setItem(NAVIGATION_END - 1, button(Items.ARROW,
                            Component.translatable("gui.sgex.gauntlet.next_page")));
                }
            }
            baseline = copyContents(stored);
        }

        private static ItemStack button(Item item, Component label) {
            ItemStack icon = new ItemStack(item);
            icon.set(DataComponents.CUSTOM_NAME, label);
            return icon;
        }

        private static Map<Integer, ItemStack> copyContents(Map<Integer, ItemStack> contents) {
            Map<Integer, ItemStack> copy = new TreeMap<>();
            contents.forEach((slot, stack) -> copy.put(slot, stack.copy()));
            return copy;
        }

        private static boolean matches(Map<Integer, ItemStack> first, Map<Integer, ItemStack> second) {
            if (!first.keySet().equals(second.keySet())) {
                return false;
            }
            for (int slot : first.keySet()) {
                if (!ItemStack.matches(first.get(slot), second.get(slot))) {
                    return false;
                }
            }
            return true;
        }

        private void savePage() {
            TreeMap<Integer, ItemStack> merged = indexedContents(gauntlet);
            int start = page * PAGE_SIZE;
            int pageLimit = Math.min(PAGE_SIZE, maxCapacity - page * PAGE_SIZE);
            merged.subMap(start, true, start + pageLimit - 1, true).clear();
            for (int slot = 0; slot < pageLimit; slot++) {
                ItemStack stack = pageContainer.getItem(slot);
                if (!stack.isEmpty()) {
                    merged.put(start + slot, stack.copy());
                }
            }
            writeIndexedContents(gauntlet, merged);
            loadPage();
        }

        @Override
        public void clicked(int slot, int button, ClickType clickType, Player player) {
            // A second inventory source must never be overwritten by a stale view.
            if (!matches(baseline, indexedContents(gauntlet))) {
                loadPage();
                broadcastFullState();
                return;
            }
            if (paged && slot >= NAVIGATION_START && slot < NAVIGATION_END) {
                if (slot == NAVIGATION_START && page > 0) {
                    page--;
                } else if (slot == NAVIGATION_END - 1 && page < maxPage()) {
                    page++;
                }
                loadPage();
                broadcastFullState();
                return;
            }
            // Keep the storage item in place while its menu is open.
            if (slot >= 0 && slot < slots.size() && slots.get(slot).getItem() == gauntlet) {
                broadcastFullState();
                return;
            }
            if (clickType == ClickType.SWAP && button >= 0 && button < 9
                    && player.getInventory().getItem(button) == gauntlet) {
                broadcastFullState();
                return;
            }
            super.clicked(slot, button, clickType, player);
            savePage();
        }

        @Override
        public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
            return !(paged && slot.container == pageContainer && slot.getSlotIndex() >= NAVIGATION_START)
                    && super.canTakeItemForPickAll(stack, slot);
        }

        @Override
        public ItemStack quickMoveStack(Player player, int slot) {
            if (paged && slot >= NAVIGATION_START && slot < NAVIGATION_END) {
                return ItemStack.EMPTY;
            }
            return super.quickMoveStack(player, slot);
        }
    }

    private static final class PageContainer extends SimpleContainer {
        private final int capacity;
        private int page;

        PageContainer(int capacity) {
            super(GauntletMenu.menuRows(capacity) * 9);
            this.capacity = capacity;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            long absoluteSlot = (long) page * PAGE_SIZE + slot;
            return slot < PAGE_SIZE && absoluteSlot < capacity && isStorableGear(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    public static List<ItemStack> contents(ItemStack stack) {
        return List.copyOf(indexedContents(stack).values());
    }

    static TreeMap<Integer, ItemStack> indexedContents(ItemStack stack) {
        TreeMap<Integer, ItemStack> result = new TreeMap<>();
        Map<String, ItemStack> indexed = stack.get(GauntletDataComponents.SLOTS.get());
        if (indexed != null) {
            indexed.forEach((key, value) -> {
                try {
                    int slot = Integer.parseInt(key);
                    if (slot >= 0 && !value.isEmpty()) {
                        result.put(slot, value);
                    }
                } catch (NumberFormatException ignored) {
                    // Ignore malformed slot keys from externally edited data.
                }
            });
            return result;
        }
        // Existing SGEX worlds store a packed list. Migrate only when it is edited.
        List<ItemStack> legacy = stack.getOrDefault(GroupACompatDataComponents.GAUNTLET_INVENTORY.get(), List.of());
        for (int i = 0; i < legacy.size(); i++) {
            if (!legacy.get(i).isEmpty()) {
                result.put(i, legacy.get(i));
            }
        }
        return result;
    }

    static void writeIndexedContents(ItemStack stack, Map<Integer, ItemStack> contents) {
        if (contents.isEmpty()) {
            stack.remove(GauntletDataComponents.SLOTS.get());
            stack.remove(GroupACompatDataComponents.GAUNTLET_INVENTORY.get());
        } else {
            Map<String, ItemStack> serialized = new HashMap<>();
            contents.forEach((slot, item) -> {
                if (slot >= 0 && !item.isEmpty()) {
                    serialized.put(Integer.toString(slot), item.copy());
                }
            });
            stack.set(GauntletDataComponents.SLOTS.get(), Map.copyOf(serialized));
            stack.remove(GroupACompatDataComponents.GAUNTLET_INVENTORY.get());
        }
    }

    private static int firstFreeSlot(TreeMap<Integer, ItemStack> contents, int capacity) {
        int slot = 0;
        for (int occupied : contents.keySet()) {
            if (occupied > slot) {
                break;
            }
            if (occupied == slot) {
                if (slot == Integer.MAX_VALUE) {
                    return -1;
                }
                slot++;
            }
        }
        return slot < capacity ? slot : -1;
    }
}
