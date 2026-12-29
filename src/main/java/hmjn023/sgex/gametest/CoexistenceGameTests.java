package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Entry point kept free of optional Mekanism and ProjectE types. */
@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class CoexistenceGameTests {
    private CoexistenceGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(CoexistenceGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void mekanismAndProjectECoresCoexist(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism") || !ModList.get().isLoaded("projecte")) {
            helper.succeed();
            return;
        }
        try {
            Class.forName("hmjn023.sgex.gametest.CoexistenceRealChecks")
                    .getMethod("run", GameTestHelper.class).invoke(null, helper);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Mekanism and ProjectE coexistence test failed", exception);
        }
    }
}
