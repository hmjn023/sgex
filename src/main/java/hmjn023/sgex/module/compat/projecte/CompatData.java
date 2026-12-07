package hmjn023.sgex.module.compat.projecte;

import hmjn023.sgex.module.compat.irons.CompatReflection;
import net.minecraft.world.item.ItemStack;

final class CompatData {
    private CompatData() {
    }

    static boolean hasAbility(ItemStack stack, String ability) {
        return ability.equals(CompatReflection.getCustomString(stack, "projecte", "ability", ""));
    }

    static void setAbility(ItemStack stack, String ability) {
        CompatReflection.setCustomString(stack, "projecte", "ability", ability);
    }

    static boolean isToggleEnabled(ItemStack stack, String key, boolean defaultValue) {
        return CompatReflection.getCustomBoolean(stack, "projecte", key, defaultValue);
    }

    static void setToggleEnabled(ItemStack stack, String key, boolean enabled) {
        CompatReflection.setCustomBoolean(stack, "projecte", key, enabled);
    }
}
