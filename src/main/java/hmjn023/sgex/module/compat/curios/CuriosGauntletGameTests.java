package hmjn023.sgex.module.compat.curios;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import java.util.List;
import java.util.ArrayList;
import java.util.TreeMap;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.resources.ResourceLocation;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class CuriosGauntletGameTests {
    private CuriosGauntletGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(CuriosGauntletGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void firingRetainsGearAndRespectsSlotCooldown(GameTestHelper helper) {
        if (!ModList.get().isLoaded("curios")) {
            helper.succeed();
            return;
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack gauntlet = new ItemStack(CuriosModule.RESONANCE_GAUNTLET.get());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        gauntlet.set(GroupACompatDataComponents.GAUNTLET_INVENTORY.get(), List.of(sword));

        helper.assertTrue(ResonanceGauntletItem.launchNextProjectile(player, gauntlet), "First shot must launch");
        helper.assertTrue(ResonanceGauntletItem.contents(gauntlet).size() == 1,
                "A shot must retain the stored gear");
        helper.assertTrue(ItemStack.isSameItemSameComponents(sword, ResonanceGauntletItem.contents(gauntlet).get(0)),
                "Stored item and its components must survive a shot");
        helper.assertTrue(!ResonanceGauntletItem.launchNextProjectile(player, gauntlet),
                "A slot must not be fired again during its cooldown");
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(ResonanceGauntletItem.launchNextProjectile(player, gauntlet),
                    "The slot must be reusable after 15 ticks");
            helper.assertTrue(ResonanceGauntletItem.contents(gauntlet).size() == 1,
                    "Repeated shots must not consume the stored gear");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void pagedStorageMigratesAndPreservesConcurrentChanges(GameTestHelper helper) {
        if (!ModList.get().isLoaded("curios")) {
            helper.succeed();
            return;
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack gauntlet = new ItemStack(CuriosModule.RESONANCE_GAUNTLET.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, gauntlet);
        List<ItemStack> legacy = new ArrayList<>();
        for (int i = 0; i < 55; i++) {
            legacy.add(new ItemStack(Items.DIAMOND_SWORD));
        }
        gauntlet.set(GroupACompatDataComponents.GAUNTLET_INVENTORY.get(), List.copyOf(legacy));
        ResonanceGauntletItem.GauntletMenu menu = new ResonanceGauntletItem.GauntletMenu(
                1, player.getInventory(), gauntlet, 120
        );
        menu.clicked(53, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getSlot(0).getItem().is(Items.DIAMOND_SWORD),
                "The second page must show old packed slot 45");
        helper.assertTrue(ResonanceGauntletItem.launchNextProjectile(player, gauntlet, false),
                "A stored gear copy should launch while the inventory is open");

        MaterialInstance material = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("sgex", "etheric")));
        MaterialInstance wood = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "wood")));
        ItemStack sword = GearItemSets.SWORD.gearItem().construct(List.of(
                PartInstance.from(GearItemSets.SWORD.mainPart().create(material)),
                PartInstance.from(SgItems.ROD.get().create(wood))
        ));
        menu.setCarried(sword);
        menu.clicked(15, 0, ClickType.PICKUP, player);
        var stored = ResonanceGauntletItem.indexedContents(gauntlet);
        helper.assertTrue(stored.size() == 56 && stored.containsKey(60)
                        && !gauntlet.has(GroupACompatDataComponents.GAUNTLET_INVENTORY.get())
                        && gauntlet.has(GauntletDataComponents.SLOTS.get()),
                "An edit beyond slot 54 must migrate legacy storage and preserve all existing items");

        TreeMap<Integer, ItemStack> external = new TreeMap<>(stored);
        external.put(119, new ItemStack(Items.GOLDEN_SWORD));
        ResonanceGauntletItem.writeIndexedContents(gauntlet, external);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(ResonanceGauntletItem.indexedContents(gauntlet).size() == 57,
                "A stale menu must not overwrite an external storage edit");
        menu.clicked(53, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getSlot(29).getItem().is(Items.GOLDEN_SWORD),
                "The third page must display the sparse high-numbered slot");
        ResonanceGauntletItem.GauntletMenu highLevel = new ResonanceGauntletItem.GauntletMenu(
                2, player.getInventory(), gauntlet, Integer.MAX_VALUE
        );
        helper.assertTrue(highLevel.getSlot(53).getItem().is(Items.ARROW),
                "A very high trait level must not allocate a list proportional to capacity");
        helper.succeed();
    }
}
