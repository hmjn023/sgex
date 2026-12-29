package hmjn023.sgex.gametest;

import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.menu.GearWorkbenchMenu;
import hmjn023.sgex.util.GearExtraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.silentchaos512.gear.block.salvager.SalvagerBlockEntity;
import net.silentchaos512.gear.setup.SgBlocks;

import java.util.ArrayList;
import java.util.List;

public final class SalvagerChecks {
    private SalvagerChecks() {}

    /** No workbench step. Built-in traits and the source catalyst must not block normal salvage. */
    public static List<ItemStack> direct(GameTestHelper helper, ItemStack gear) {
        var parts = net.silentchaos512.gear.util.GearData.getConstruction(gear).parts();
        var outputs = run(helper, gear, false);
        for (var part : parts) one(helper, outputs, part.getItem().getItem());
        var stored = gear.getOrDefault(hmjn023.sgex.registry.SGEXDataComponents.RECONSTRUCTION_CATALYST.get(),
                net.minecraft.world.item.component.ItemContainerContents.EMPTY).copyOne();
        if (!stored.isEmpty()) one(helper, outputs, stored.getItem());
        helper.assertTrue(outputs.size() == parts.size() + (stored.isEmpty() ? 0 : 1),
                "Extra salvage output on " + gear);
        return outputs;
    }

    public static List<ItemStack> extractThenSalvage(GameTestHelper helper, ItemStack gear) {
        var results = new ArrayList<ItemStack>();
        if (GearExtraction.blocksSalvage(gear)) blocked(helper, gear);
        while (GearExtraction.blocksSalvage(gear)) {
            var next = GearExtraction.entries(gear).stream().filter(GearExtraction.Entry::available)
                    .findFirst().orElseThrow(() -> new AssertionError("All upgrades locked"));
            var extracted = extract(helper, gear, next.icon().getItem());
            gear = extracted.gear();
            results.add(extracted.output());
            helper.assertTrue(results.size() < 150, "Extraction did not terminate");
        }
        results.addAll(run(helper, gear, false));
        return results;
    }

    public static GearExtraction.Result extract(GameTestHelper helper, ItemStack gear, Item wanted) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 1, 1);
        var world = helper.getLevel();
        var absolute = helper.absolutePos(pos);
        player.setPos(absolute.getCenter());
        helper.setBlock(pos, SGEXBlocks.GEAR_WORKBENCH.get());
        var provider = world.getBlockState(absolute).getMenuProvider(world, absolute);
        var menu = (GearWorkbenchMenu) provider.createMenu(1, player.getInventory(), player);
        var access = world.registryAccess();
        try {
            var snapshot = gear.save(access);
            menu.getSlot(0).set(ItemStack.parse(access, snapshot).orElseThrow());
            var stranger = helper.makeMockPlayer(GameType.SURVIVAL);
            stranger.setPos(absolute.getCenter());
            helper.assertTrue(!menu.clickMenuButton(stranger, 0), "Another player controlled the menu");
            player.setPos(absolute.getCenter().add(20, 0, 0));
            helper.assertTrue(!menu.clickMenuButton(player, 0), "Out-of-range menu use");
            player.setPos(absolute.getCenter());
            int index = -1;
            for (int i = 0; i < menu.entries().size(); i++) {
                if (menu.entries().get(i).icon().is(wanted)) index = i;
            }
            helper.assertTrue(index >= 0, "Missing workbench option " + wanted);
            for (int i = 0; i < index / GearWorkbenchMenu.ROWS; i++) {
                helper.assertTrue(menu.clickMenuButton(player, GearWorkbenchMenu.NEXT), "Next page failed");
            }
            helper.assertTrue(!menu.clickMenuButton(player, GearWorkbenchMenu.EXTRACT), "Blind removal");
            helper.assertTrue(menu.clickMenuButton(player, index % GearWorkbenchMenu.ROWS), "Selection failed");
            helper.assertTrue(snapshot.equals(menu.getSlot(0).getItem().save(access)), "Selection changed the input");
            helper.assertTrue(menu.clickMenuButton(player, GearWorkbenchMenu.EXTRACT), "Extraction failed " + wanted);
            var after = menu.getSlot(0).getItem().save(access);
            var out = menu.getSlot(1).getItem();
            helper.assertTrue(out.is(wanted) && out.getCount() == 1, "Wrong output " + out);
            menu.clickMenuButton(player, 0);
            helper.assertTrue(!menu.clickMenuButton(player, GearWorkbenchMenu.EXTRACT)
                    && after.equals(menu.getSlot(0).getItem().save(access))
                    && menu.getSlot(1).getItem() == out, "Occupied output allowed another extraction");
            org.slf4j.LoggerFactory.getLogger("sgex").info("Workbench {} selected={} output={} remaining={}",
                    gear, index, out, menu.entries().size());
            return new GearExtraction.Result(ItemStack.parse(access, after).orElseThrow(),
                    ItemStack.parse(access, out.save(access)).orElseThrow());
        } finally {
            menu.removed(player);
            helper.setBlock(pos, Blocks.AIR);
        }
    }

    public static void blocked(GameTestHelper helper, ItemStack gear) {
        run(helper, gear, true);
    }

    private static List<ItemStack> run(GameTestHelper helper, ItemStack gear, boolean blocked) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, SgBlocks.SALVAGER.get());
        var machine = (SalvagerBlockEntity) helper.getBlockEntity(pos);
        var access = helper.getLevel().registryAccess();
        var snapshot = gear.save(access);
        try {
            helper.assertTrue(machine.canPlaceItem(0, gear) != blocked, "Incorrect salvager input check " + gear);
            // Bypass insertion rules to simulate an old world with an item already inside.
            machine.setItem(0, ItemStack.parse(access, snapshot).orElseThrow());
            // Leave one free slot: the vanilla machine would begin processing.
            int first = !blocked && net.silentchaos512.gear.util.GearData.getConstruction(gear).parts().size() < 2
                    ? 1 : 2;
            for (int slot = first; slot < machine.getContainerSize(); slot++) {
                machine.setItem(slot, new ItemStack(Items.STONE));
            }
            tick(helper, pos, machine);
            helper.assertTrue(!machine.getInputItem().isEmpty() && snapshot.equals(machine.getInputItem().save(access))
                    && (first == 1 || machine.getItem(1).isEmpty()), "Partial output changed input or lost parts " + gear);
            for (int slot = first; slot < machine.getContainerSize(); slot++) {
                helper.assertTrue(machine.getItem(slot).is(Items.STONE), "Occupied output overwritten");
                machine.setItem(slot, ItemStack.EMPTY);
            }
            tick(helper, pos, machine);
            var outputs = new ArrayList<ItemStack>();
            for (int slot = 1; slot < machine.getContainerSize(); slot++) {
                var item = machine.getItem(slot);
                if (!item.isEmpty()) outputs.add(ItemStack.parse(access, item.save(access)).orElseThrow());
            }
            org.slf4j.LoggerFactory.getLogger("sgex").info("Salvager {} remaining={} output={}",
                    gear, machine.getInputItem(), outputs);
            if (blocked) {
                helper.assertTrue(outputs.isEmpty() && !machine.getInputItem().isEmpty()
                                && snapshot.equals(machine.getInputItem().save(access)),
                        "Protected input changed in the salvager");
            } else {
                helper.assertTrue(machine.getInputItem().isEmpty(), "Unprocessed gear " + gear);
            }
            return outputs;
        } finally {
            machine.clearContent();
            helper.setBlock(pos, Blocks.AIR);
        }
    }

    private static void tick(GameTestHelper helper, BlockPos pos, SalvagerBlockEntity machine) {
        var world = helper.getLevel();
        var absolute = helper.absolutePos(pos);
        var state = helper.getBlockState(pos);
        for (int i = 0; i < 400; i++) SalvagerBlockEntity.tick(world, absolute, state, machine);
    }

    public static ItemStack one(GameTestHelper helper, List<ItemStack> outputs, Item item) {
        var found = outputs.stream().filter(stack -> stack.is(item)).toList();
        helper.assertTrue(found.size() == 1 && found.getFirst().getCount() == 1, "Expected exactly one " + item);
        return found.getFirst();
    }
}
