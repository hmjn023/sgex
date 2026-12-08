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

/**
 * GameTests verifying real mod API integrations when optional compat mods are loaded
 * (e.g., via {@code -PwithCompatRuntime=true}), while remaining safe to load when those
 * mods are absent.
 */
@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class SGEXRealCompatGameTests {
    private SGEXRealCompatGameTests() {
    }

    @SubscribeEvent
    public static void onRegisterGameTests(RegisterGameTestsEvent event) {
        event.register(SGEXRealCompatGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void realDraconicEvolutionIntegration(GameTestHelper helper) {
        if (!ModList.get().isLoaded("draconicevolution")) {
            helper.succeed();
            return;
        }
        invokeCheck(helper, "hmjn023.sgex.gametest.RealDECompatChecks");
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void realMekanismIntegration(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        invokeCheck(helper, "hmjn023.sgex.gametest.RealMekanismCompatChecks");
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void realCuriosAndJeiIntegration(GameTestHelper helper) {
        if (ModList.get().isLoaded("curios")) {
            invokeCheck(helper, "hmjn023.sgex.gametest.RealCuriosJeiCompatChecks", "runCurios");
        }
        if (ModList.get().isLoaded("jei")) {
            invokeCheck(helper, "hmjn023.sgex.gametest.RealCuriosJeiCompatChecks", "runJei");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void realProjectEIntegration(GameTestHelper helper) {
        if (!ModList.get().isLoaded("projecte")) {
            helper.succeed();
            return;
        }
        invokeCheck(helper, "hmjn023.sgex.gametest.RealProjectECCTweakedChecks", "runProjectE");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void realCCTweakedIntegration(GameTestHelper helper) {
        if (!ModList.get().isLoaded("computercraft")) {
            helper.succeed();
            return;
        }
        invokeCheck(helper, "hmjn023.sgex.gametest.RealProjectECCTweakedChecks", "runCCTweaked");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void realSlashBladeIntegration(GameTestHelper helper) {
        if (!ModList.get().isLoaded("slashblade")) {
            helper.succeed();
            return;
        }
        invokeCheck(helper, "hmjn023.sgex.gametest.RealSlashBladeApotheosisChecks", "runSlashBlade");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void realApotheosisIntegration(GameTestHelper helper) {
        if (!ModList.get().isLoaded("apotheosis")) {
            helper.succeed();
            return;
        }
        invokeCheck(helper, "hmjn023.sgex.gametest.RealSlashBladeApotheosisChecks", "runApotheosis");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void realFantasyEndingIntegration(GameTestHelper helper) {
        if (!ModList.get().isLoaded("fantasy_ending")) {
            helper.succeed();
            return;
        }
        invokeCheck(helper, "hmjn023.sgex.gametest.RealFantasyEndingCompatChecks", "run");
        helper.succeed();
    }

    private static void invokeCheck(GameTestHelper helper, String className) {
        invokeCheck(helper, className, "run");
    }

    private static void invokeCheck(GameTestHelper helper, String className, String methodName) {
        try {
            Class<?> clazz = Class.forName(className, true, SGEXRealCompatGameTests.class.getClassLoader());
            clazz.getMethod(methodName, GameTestHelper.class).invoke(null, helper);
        } catch (Throwable throwable) {
            Throwable cause = throwable.getCause() != null ? throwable.getCause() : throwable;
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException("Failed to execute compat check " + className + "#" + methodName, cause);
        }
    }
}
