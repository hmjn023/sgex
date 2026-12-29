package hmjn023.sgex.module.compat.slashblade;

import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.gear.PartTypes;
import net.silentchaos512.gear.util.GearData;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * Thread-local rendering context shared between SlashBlade renderers and client mixins
 * so Reforged SlashBlades carry SGear tinting and Koshirae state through OBJ passes.
 */
public final class SGEXSBRenderContext {
    private static final ThreadLocal<ItemStack> ACTIVE_STACK = new ThreadLocal<>();
    private static final ThreadLocal<PartColors> PART_COLORS = new ThreadLocal<>();
    private static final ThreadLocal<Deque<String>> GROUPS = ThreadLocal.withInitial(ArrayDeque::new);

    private SGEXSBRenderContext() {
    }

    public static Scope open(ItemStack stack) {
        ItemStack previousStack = ACTIVE_STACK.get();
        PartColors previousColors = PART_COLORS.get();
        if (stack != null && !stack.isEmpty() && stack.getItem() instanceof GearItem) {
            ACTIVE_STACK.set(stack);
            if (SlashBladeModule.hasKoshirae(stack)) {
                PART_COLORS.remove();
            } else {
                int handle = colorFor(stack, PartTypes.ROD.get());
                int saya = GearData.getConstruction(stack).parts().stream()
                        .filter(part -> part.getItem().is(SlashBladeModule.SLASHBLADE_SAYA.get()))
                        .findFirst().map(part -> part.getColor(stack) | 0xFF000000).orElse(handle);
                PART_COLORS.set(new PartColors(colorFor(stack, PartTypes.MAIN.get()), saya));
            }
        } else {
            ACTIVE_STACK.remove();
            PART_COLORS.remove();
        }
        return () -> {
            if (previousStack != null) {
                ACTIVE_STACK.set(previousStack);
            } else {
                ACTIVE_STACK.remove();
            }
            if (previousColors != null) {
                PART_COLORS.set(previousColors);
            } else {
                PART_COLORS.remove();
            }
        };
    }

    public static ItemStack activeStack() {
        return ACTIVE_STACK.get();
    }

    public static void enterGroup(String group) {
        GROUPS.get().push(group == null ? "" : group.toLowerCase(Locale.ROOT));
    }

    public static void leaveGroup() {
        Deque<String> groups = GROUPS.get();
        if (!groups.isEmpty()) {
            groups.pop();
        }
        if (groups.isEmpty()) {
            GROUPS.remove();
        }
    }

    public static int applyGroupTint(int original) {
        PartColors colors = PART_COLORS.get();
        Deque<String> groups = GROUPS.get();
        if (colors == null || groups.isEmpty()) {
            return original;
        }
        String group = groups.peek();
        int tint;
        if (group.contains("sheath") || group.contains("saya")) {
            tint = colors.saya();
        } else if (group.startsWith("blade") || group.startsWith("item_blade") || group.startsWith("item_damaged")) {
            tint = colors.blade();
        } else {
            return original;
        }
        int red = ((original >> 16) & 0xFF) * ((tint >> 16) & 0xFF) / 255;
        int green = ((original >> 8) & 0xFF) * ((tint >> 8) & 0xFF) / 255;
        int blue = (original & 0xFF) * (tint & 0xFF) / 255;
        return (original & 0xFF000000) | (red << 16) | (green << 8) | blue;
    }

    private static int colorFor(ItemStack stack, net.silentchaos512.gear.api.part.PartType type) {
        PartInstance part = GearData.getPartOfType(stack, type);
        return part == null || !part.isValid() ? 0xFFFFFFFF : part.getColor(stack) | 0xFF000000;
    }

    private record PartColors(int blade, int saya) {}

    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}
