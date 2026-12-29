package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.module.compat.psi.PsiModule;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.util.CoreHelper;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import vazkii.psi.api.exosuit.PsiArmorEvent;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class PsiParityGameTests {
    private PsiParityGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(PsiParityGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void sensorSelectionAndAutoCasting(GameTestHelper helper) {
        if (!ModList.get().isLoaded("psi")) {
            helper.succeed();
            return;
        }
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        MaterialInstance material = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "iron")));
        ItemStack helmet = GearItemSets.HELMET.gearItem().construct(List.of(
                PartInstance.from(GearItemSets.HELMET.mainPart().create(material))));
        helmet = CoreHelper.installCore(helmet, new ItemStack(PsiModule.PSIONIZING_RADIATION_CORE.get()),
                CoreInstallMode.PROGRESSION).orElseThrow();
        var sensor = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("psi", "exosuit_sensor_water"));
        helper.assertTrue(sensor != net.minecraft.world.item.Items.AIR, "Psi water sensor must be registered");
        AnvilUpdateEvent event = new AnvilUpdateEvent(helmet, new ItemStack(sensor), "", 0, player);
        NeoForge.EVENT_BUS.post(event);
        ItemStack output = event.getOutput();
        helper.assertTrue(!output.isEmpty(), "Helmet and Psi sensor should produce an anvil output");
        helper.assertTrue(PsiModule.hasSensor(output), "Sensor should be installed");
        helper.assertTrue("psi.event.underwater".equals(PsiModule.sensorEvent(output)),
                "Installed sensor must retain its own event type");
        player.setItemSlot(EquipmentSlot.HEAD, output);
        PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.ON_FIRE));
        helper.assertTrue(CompatReflection.getCustomInt(output, "psi", "times_cast", 0) == 0,
                "Unmatched sensor event must not start a cast");
        PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.UNDERWATER));
        helper.assertTrue(CompatReflection.getCustomInt(output, "psi", "times_cast", 0) == 1,
                "Matching sensor event must advance the cast sequence");
        helper.assertTrue(PsiModule.isAutoCastingEnabled(player, output), "Auto-casting defaults on");
        PsiModule.setAutoCastingEnabled(output, false);
        helper.assertTrue(!PsiModule.isAutoCastingEnabled(player, output), "Auto-casting toggle must be respected");
        PsiModule.setAutoCastingEnabled(output, true);
        helper.assertTrue(PsiModule.isAutoCastingEnabled(player, output), "Auto-casting can be re-enabled");
        helper.succeed();
    }
}
