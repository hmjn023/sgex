package hmjn023.sgex.module.compat.projecte;

import hmjn023.sgex.module.compat.irons.CompatReflection;
import net.minecraft.world.item.ItemStack;

final class CompatData {
    private CompatData() {
    }

    static boolean isToggleEnabled(ItemStack stack, String key, boolean defaultValue) {
        return CompatReflection.getCustomBoolean(stack, "projecte", key, defaultValue);
    }

    static void setToggleEnabled(ItemStack stack, String key, boolean enabled) {
        CompatReflection.setCustomBoolean(stack, "projecte", key, enabled);
    }
}
