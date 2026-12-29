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

/** Optional-mod-safe entry point: the native TaCZ classes are only resolved after the mod check. */
@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class TaCZEnchantmentGameTests {
    private TaCZEnchantmentGameTests() {}

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(TaCZEnchantmentGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void gunHitRunsMeleeEnchantmentsOnce(GameTestHelper helper) {
        if (!ModList.get().isLoaded("tacz")) {
            helper.succeed();
            return;
        }
        try {
            Class<?> checks = Class.forName("hmjn023.sgex.gametest.TaCZEnchantmentChecks");
            checks.getMethod("run", GameTestHelper.class).invoke(null, helper);
        } catch (ReflectiveOperationException exception) {
            Throwable cause = exception.getCause() != null ? exception.getCause() : exception;
            if (cause instanceof RuntimeException runtime) throw runtime;
            if (cause instanceof Error error) throw error;
            throw new IllegalStateException("Failed to run TaCZ enchantment checks", cause);
        }
    }
}
