package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.block.transmuter.FluidTransmutationResolver;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.Map;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class JEIIndexGameTests {
    private JEIIndexGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(JEIIndexGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void jeiRecipesMatchTransmuterResolver(GameTestHelper helper) {
        Map<ResourceLocation, ResourceLocation> expected = new HashMap<>();
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            FluidTransmutationResolver.nextCompatibleFluid(fluid).ifPresent(output ->
                    expected.put(BuiltInRegistries.FLUID.getKey(fluid), BuiltInRegistries.FLUID.getKey(output)));
        }
        Map<ResourceLocation, ResourceLocation> displayed = new HashMap<>();
        for (JEIModule.FluidTransmutationRecipe recipe : JEIModule.fluidTransmutationRecipes()) {
            helper.assertTrue(displayed.putIfAbsent(recipe.inputFluid(), recipe.outputFluid()) == null,
                    "JEI must not advertise multiple outputs for one source fluid");
        }
        helper.assertTrue(expected.equals(displayed), "JEI conversions must match the machine's resolver");
        helper.succeed();
    }
}
