package hmjn023.sgex.module.compat.arsnouveau;

import hmjn023.sgex.SGEX;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ArsRuntimeGameTests {
    private ArsRuntimeGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(ArsRuntimeGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void realArsSpellWriteRecipe(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ars_nouveau")) {
            helper.succeed();
            return;
        }
        try {
            Class.forName("hmjn023.sgex.module.compat.arsnouveau.ArsRuntimeChecks")
                    .getMethod("verifySpellWrite", GameTestHelper.class).invoke(null, helper);
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException("Ars spell-writing integration check failed", exception.getCause() == null
                    ? exception : exception.getCause());
        }
        helper.succeed();
    }
}
