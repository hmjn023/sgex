package hmjn023.sgex.block.furnace;

import com.mojang.datafixers.util.Pair;
import hmjn023.sgex.SGEX;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/** Reflection isolates the optional Productive Metalworks implementation from normal SGEX startup. */
public final class PMWFurnaceBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger(SGEX.MODID);
    private static boolean reportedFailure;

    private PMWFurnaceBridge() {
    }

    /** Called when PMW accepts a heater as part of the foundry structure. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void acceptCoil(Object controller, Level level, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof RFFurnaceBlock)) {
            return;
        }
        try {
            Field coilType = controller.getClass().getDeclaredField("coilType");
            coilType.setAccessible(true);
            coilType.set(controller, Enum.valueOf((Class<? extends Enum>) coilType.getType(), "ENERGY"));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            report(exception);
        }
    }

    /** Returns true only when this adapter owns the current heating cycle. */
    public static boolean tick(Object processor, Level level, Object controller) {
        RFFurnaceBlockEntity furnace = furnace(level, controller);
        if (furnace == null) {
            return false;
        }
        if (furnace.heatStage() <= 0) {
            return true;
        }
        try {
            ClassLoader loader = controller.getClass().getClassLoader();
            Class<?> fuelInterface = Class.forName("cy.jdkdigital.productivemetalworks.util.IFoundryFuel", true, loader);
            Class<?> fuelMap = Class.forName("cy.jdkdigital.productivemetalworks.common.datamap.FuelMap", true, loader);
            Object properties = fuelMap.getConstructor(int.class, float.class, float.class)
                    .newInstance(furnace.temperature(), 0.0F, furnace.speed());
            Object available = fuel(loader, fuelInterface, properties, Integer.MAX_VALUE);
            Object spent = fuel(loader, fuelInterface, properties, 0);
            Method meltItems = processor.getClass().getMethod("meltItems", Level.class,
                    controller.getClass(), fuelInterface, fuelInterface);
            boolean changed = (boolean) meltItems.invoke(processor, level, controller, spent, available);
            if (changed) {
                controller.getClass().getMethod("sync", Level.class).invoke(controller, level);
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            report(exception);
        }
        return true;
    }

    public static Object foundryFuel(Level level, Object controller) {
        RFFurnaceBlockEntity furnace = furnace(level, controller);
        if (furnace == null) {
            return null;
        }
        try {
            ClassLoader loader = controller.getClass().getClassLoader();
            Class<?> type = Class.forName("cy.jdkdigital.productivemetalworks.util.IFoundryFuel", true, loader);
            Class<?> map = Class.forName("cy.jdkdigital.productivemetalworks.common.datamap.FuelMap", true, loader);
            Object properties = map.getConstructor(int.class, float.class, float.class)
                    .newInstance(furnace.temperature(), 0.0F, furnace.speed());
            return fuel(loader, type, properties, furnace.heatStage() > 0 ? Integer.MAX_VALUE : 0);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            report(exception);
            return null;
        }
    }

    private static Object fuel(ClassLoader loader, Class<?> type, Object properties, int initialAmount) {
        int[] amount = {initialAmount};
        return Proxy.newProxyInstance(loader, new Class<?>[]{type}, (proxy, method, arguments) -> switch (method.getName()) {
            case "getFuelData" -> properties;
            case "getAmount" -> amount[0];
            case "isEmpty" -> amount[0] <= 0;
            case "grow" -> { amount[0] += (int) arguments[0]; yield null; }
            case "shrink" -> { amount[0] -= (int) arguments[0]; yield null; }
            case "toString" -> "SGEX RF furnace fuel";
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == arguments[0];
            default -> throw new UnsupportedOperationException(method.getName());
        });
    }

    private static RFFurnaceBlockEntity furnace(Level level, Object controller) {
        try {
            Object data = controller.getClass().getMethod("getMultiblockData").invoke(controller);
            if (data == null) {
                return null;
            }
            @SuppressWarnings("unchecked")
            Pair<BlockPos, BlockPos> corners = (Pair<BlockPos, BlockPos>) data.getClass().getMethod("topCorners").invoke(data);
            int height = (int) data.getClass().getMethod("height").invoke(data);
            BlockPos first = corners.getFirst();
            BlockPos second = corners.getSecond();
            BlockPos center = new BlockPos((first.getX() + second.getX()) / 2,
                    first.getY() - height, (first.getZ() + second.getZ()) / 2);
            return level.getBlockEntity(center) instanceof RFFurnaceBlockEntity found ? found : null;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            report(exception);
            return null;
        }
    }

    private static void report(Exception exception) {
        if (!reportedFailure) {
            reportedFailure = true;
            LOGGER.error("Unable to integrate SGEX RF furnace with Productive Metalworks", exception);
        }
    }
}
