package hmjn023.sgex.core;

import hmjn023.sgex.SGEX;
import java.util.stream.IntStream;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.property.ComputeContext;
import net.silentchaos512.gear.api.traits.TraitInstance;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.setup.gear.GearProperties;
import net.silentchaos512.gear.setup.gear.GearTypes;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class CoreTraitLevelGameTests {
    private CoreTraitLevelGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(CoreTraitLevelGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void traitLevelSumSaturatesInsteadOfOverflowing(GameTestHelper helper) {
        helper.assertTrue(CoreEffectHandlers.saturatingTraitLevelSum(IntStream.of(3, 5)) == 8,
                "Normal trait levels should add normally");
        helper.assertTrue(CoreEffectHandlers.saturatingTraitLevelSum(IntStream.of(Integer.MAX_VALUE, 9))
                        == Integer.MAX_VALUE,
                "High trait levels should saturate instead of wrapping negative");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void silentGearMaterialTraitMergeSaturates(GameTestHelper helper) {
        var trait = DataResource.trait(ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "incomparable"));
        var property = GearProperties.TRAITS.get();
        var normal = property.computeTraits(ComputeContext.empty(), false, GearTypes.BRACELET.get(), List.of(),
                List.of(TraitInstance.of(trait, 3), TraitInstance.of(trait, 5)), List.of());
        helper.assertTrue(normal.size() == 1 && normal.getFirst().getLevel() == 8,
                "Silent Gear should continue to add ordinary material trait levels");
        var huge = property.computeTraits(ComputeContext.empty(), false, GearTypes.BRACELET.get(), List.of(),
                List.of(TraitInstance.of(trait, Integer.MAX_VALUE - 1), TraitInstance.of(trait, 9)), List.of());
        helper.assertTrue(huge.size() == 1 && huge.getFirst().getLevel() == Integer.MAX_VALUE,
                "Silent Gear must saturate the material merge before its max-level clamp");
        helper.succeed();
    }
}
