package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.util.MaterialShaderSelector;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class MaterialShaderSelectionGameTests {
    private MaterialShaderSelectionGameTests() {}

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(MaterialShaderSelectionGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void selectsShaderFromEachPartMaterial(GameTestHelper helper) {
        if (!ModList.get().isLoaded("avaritia") || !ModList.get().isLoaded("draconicevolution")) {
            helper.succeed();
            return;
        }
        String[] ids = {"etheric", "infinity", "draconium", "wyvern", "draconic", "chaotic"};
        int[] expected = {0, -1, 1, 2, 3, 4};
        for (int i = 0; i < ids.length; i++) {
            MaterialInstance material = MaterialInstance.of(DataResource.material(
                    ResourceLocation.fromNamespaceAndPath("sgex", ids[i])));
            PartInstance part = PartInstance.from(GearItemSets.SWORD.mainPart().create(material), false);
            helper.assertTrue(part != null && part.isValid(), ids[i] + " part must resolve");
            helper.assertTrue(MaterialShaderSelector.visualFor(part) == expected[i],
                    ids[i] + " must select shader " + expected[i]);
        }
        helper.succeed();
    }
}
