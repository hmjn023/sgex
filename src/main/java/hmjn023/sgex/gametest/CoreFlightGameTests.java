package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.event.SGEXEventHandlers;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;

import java.util.List;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class CoreFlightGameTests {
    private static final ResourceLocation OTHER_FLIGHT = ResourceLocation.fromNamespaceAndPath("sgex", "test_other_flight");

    private CoreFlightGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(CoreFlightGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void hurricaneFlightDoesNotRevokeOtherFlight(GameTestHelper helper) {
        if (!ModList.get().isLoaded("projecte")) {
            helper.succeed();
            return;
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MaterialInstance iron = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "iron")));
        ItemStack boots = GearItemSets.BOOTS.gearItem().construct(List.of(
                PartInstance.from(GearItemSets.BOOTS.mainPart().create(iron))));
        ItemStack core = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("sgex", "hurricane_core")));
        boots = CoreHelper.installCore(boots, core, CoreInstallMode.PROGRESSION).orElseThrow();
        player.setItemSlot(EquipmentSlot.FEET, boots);
        tick(player);
        helper.assertTrue(player.mayFly(), "Hurricane alone must grant flight");
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        flight.addTransientModifier(new AttributeModifier(OTHER_FLIGHT, 1.0D, AttributeModifier.Operation.ADD_VALUE));
        player.getAbilities().flying = true;
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        tick(player);
        helper.assertTrue(player.mayFly() && player.getAbilities().flying,
                "Removing Hurricane must preserve another flight source and ongoing flight");
        player.setItemSlot(EquipmentSlot.FEET, boots);
        tick(player);
        flight.removeModifier(OTHER_FLIGHT);
        tick(player);
        helper.assertTrue(player.mayFly() && player.getAbilities().flying,
                "Removing another source must preserve Hurricane flight");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        tick(player);
        helper.assertTrue(!player.mayFly(), "Removing the final flight source must revoke flight permission");
        for (GameType mode : List.of(GameType.CREATIVE, GameType.SPECTATOR)) {
            Player creative = helper.makeMockPlayer(mode);
            creative.getAbilities().mayfly = true;
            creative.getAbilities().flying = true;
            creative.setItemSlot(EquipmentSlot.FEET, boots.copy());
            tick(creative);
            creative.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            tick(creative);
            helper.assertTrue(creative.mayFly() && creative.getAbilities().flying,
                    mode + " flight must survive removal of Hurricane");
        }
        helper.succeed();
    }

    private static void tick(Player player) {
        SGEXEventHandlers.onPlayerTick(new PlayerTickEvent.Post(player));
    }
}
