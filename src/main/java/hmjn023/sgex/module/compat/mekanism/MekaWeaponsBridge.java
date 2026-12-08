package hmjn023.sgex.module.compat.mekanism;

import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.gear.IModuleHelper;
import meranha.mekaweapons.items.modules.DrawSpeedUnit;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** Optional MekaWeapons 4.3 soft-compat helpers, safely guarded behind {@code ModList.isLoaded("mekaweapons")}. */
final class MekaWeaponsBridge {
    private MekaWeaponsBridge() {
    }

    static boolean isLoaded() {
        return ModList.get().isLoaded("mekaweapons");
    }

    static boolean hasEnergyArrowModule(ItemStack bow) {
        if (!isLoaded()) {
            return false;
        }
        try {
            return IModuleHelper.INSTANCE.isEnabled(bow, WeaponsModules.ARROWENERGY_UNIT);
        } catch (LinkageError ignored) {
            return false;
        }
    }

    static boolean hasAutoFireModule(ItemStack bow) {
        if (!isLoaded()) {
            return false;
        }
        try {
            return IModuleHelper.INSTANCE.isEnabled(bow, WeaponsModules.AUTOFIRE_UNIT);
        } catch (LinkageError ignored) {
            return false;
        }
    }

    static int getDrawSpeedTicks(ItemStack bow) {
        int baseTicks = 20;
        if (!isLoaded()) {
            return baseTicks;
        }
        try {
            IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(bow);
            if (container != null) {
                IModule<DrawSpeedUnit> unit = container.getIfEnabled(WeaponsModules.DRAWSPEED_UNIT);
                if (unit != null) {
                    int reduction = Math.round(5.0F * unit.getCustomInstance().getDrawSpeed());
                    return Math.max(4, baseTicks - reduction);
                }
            }
        } catch (LinkageError ignored) {
            // MekaWeapons absent
        }
        return baseTicks;
    }

    static float getAttackAmplifierBonus(ItemStack weapon) {
        if (!isLoaded()) {
            return 0.0F;
        }
        try {
            IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(weapon);
            if (container != null) {
                var unit = container.getIfEnabled(WeaponsModules.ATTACKAMPLIFICATION_UNIT);
                if (unit != null) {
                    return Math.max(0.0F, unit.getInstalledCount() * 2.0F);
                }
            }
        } catch (LinkageError ignored) {
            // MekaWeapons absent
        }
        return 0.0F;
    }
}
