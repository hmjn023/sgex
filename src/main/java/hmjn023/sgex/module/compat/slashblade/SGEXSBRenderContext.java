package hmjn023.sgex.module.compat.slashblade;

import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearItem;

/**
 * Thread-local rendering context shared between SlashBlade renderers and client mixins
 * so Reforged SlashBlades carry SGear tinting and Koshirae state through OBJ passes.
 */
public final class SGEXSBRenderContext {
    private static final ThreadLocal<ItemStack> ACTIVE_STACK = new ThreadLocal<>();
    private static final ThreadLocal<Integer> COLOR_OVERRIDE = new ThreadLocal<>();

    private SGEXSBRenderContext() {
    }

    public static Scope open(ItemStack stack) {
        ItemStack previousStack = ACTIVE_STACK.get();
        Integer previousColor = COLOR_OVERRIDE.get();
        if (stack != null && !stack.isEmpty() && stack.getItem() instanceof GearItem) {
            ACTIVE_STACK.set(stack);
            int color = resolveTintColor(stack);
            COLOR_OVERRIDE.set(color);
        } else {
            ACTIVE_STACK.remove();
            COLOR_OVERRIDE.remove();
        }
        return () -> {
            if (previousStack != null) {
                ACTIVE_STACK.set(previousStack);
            } else {
                ACTIVE_STACK.remove();
            }
            if (previousColor != null) {
                COLOR_OVERRIDE.set(previousColor);
            } else {
                COLOR_OVERRIDE.remove();
            }
        };
    }

    public static ItemStack activeStack() {
        return ACTIVE_STACK.get();
    }

    public static Integer colorOverride() {
        return COLOR_OVERRIDE.get();
    }

    private static int resolveTintColor(ItemStack stack) {
        // Default neutral white when no custom material tint is needed;
        // Koshirae blades use their own model/texture colors directly.
        if (SlashBladeModule.hasKoshirae(stack)) {
            return 0xFFFFFFFF;
        }
        return 0xFFE8F4FF;
    }

    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}
