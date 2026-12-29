package hmjn023.sgex.menu;

import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.util.CoreHelper;
import hmjn023.sgex.util.GearExtraction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Player-local slots like a crafting table. There is no shared buffer or hopper access. */
public final class GearWorkbenchMenu extends AbstractContainerMenu {
    public static final int ROWS = 4;
    public static final int PREVIOUS = ROWS;
    public static final int NEXT = ROWS + 1;
    public static final int EXTRACT = ROWS + 2;
    private final ContainerLevelAccess access;
    private final Player owner;
    private final SimpleContainer input = new SimpleContainer(1);
    private final SimpleContainer output = new SimpleContainer(1);
    private final DataSlot page = addDataSlot(DataSlot.standalone());
    private final DataSlot selected = addDataSlot(DataSlot.standalone());
    private final DataSlot failed = addDataSlot(DataSlot.standalone());
    private List<GearExtraction.Entry> entries = List.of();

    public GearWorkbenchMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public GearWorkbenchMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(SGEXMenuTypes.GEAR_WORKBENCH.get(), id);
        owner = inventory.player;
        this.access = access;
        input.addListener(container -> {
            entries = GearExtraction.entries(container.getItem(0));
            if (!owner.level().isClientSide) {
                selected.set(0);
                page.set(0);
                failed.set(0);
            }
        });
        addSlot(new Slot(input, 0, 18, 31) {
            @Override public boolean mayPlace(ItemStack stack) { return CoreHelper.isSilentGearItem(stack); }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(output, 0, 18, 75) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 31 + col * 18, 138 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 31 + col * 18, 196));
    }

    public List<GearExtraction.Entry> entries() { return entries; }
    public int selected() { return selected.get() - 1; }
    public int page() { return page.get(); }
    public int pages() { return Math.max(1, (entries.size() + ROWS - 1) / ROWS); }
    public boolean failed() { return failed.get() != 0; }

    public boolean canExtract() {
        return output.isEmpty() && selected() >= 0 && selected() < entries.size()
                && entries.get(selected()).available();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (player != owner || player.level().isClientSide || !stillValid(player)) return false;
        if (button >= 0 && button < ROWS) {
            int index = page() * ROWS + button;
            if (index >= entries.size()) return false;
            selected.set(index + 1);
        } else if (button == PREVIOUS || button == NEXT) {
            int next = page() + (button == NEXT ? 1 : -1);
            if (next < 0 || next >= pages()) return false;
            page.set(next);
            selected.set(0);
        } else if (button == EXTRACT && canExtract()) {
            var result = GearExtraction.extract(input.getItem(0), entries.get(selected()), player);
            if (result.isEmpty()) {
                failed.set(1);
                return false;
            }
            int current = page();
            input.setItem(0, result.get().gear());
            output.setItem(0, result.get().output());
            page.set(Math.min(current, pages() - 1));
        } else {
            return false;
        }
        failed.set(0);
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        var source = slot.getItem();
        if (source.isEmpty()) return ItemStack.EMPTY;
        var copy = source.copy();
        if (index < 2 ? !moveItemStackTo(source, 2, slots.size(), true)
                : !moveItemStackTo(source, 0, 1, false)) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, source);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner && stillValid(access, player, SGEXBlocks.GEAR_WORKBENCH.get());
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            clearContainer(player, input);
            clearContainer(player, output);
        }
    }
}
