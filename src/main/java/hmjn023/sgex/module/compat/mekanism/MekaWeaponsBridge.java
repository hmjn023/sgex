package hmjn023.sgex.module.compat.mekanism;

import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.gear.IModuleHelper;
import meranha.mekaweapons.items.modules.DrawSpeedUnit;
import meranha.mekaweapons.items.modules.WeaponsModules;
import meranha.mekaweapons.MekaWeapons;
import mekanism.common.util.StorageUtils;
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

    static long getEnergyArrowCost() {
        return isLoaded() ? Math.max(0L, MekaWeapons.general.mekaBowEnergyArrowUsage.get()) : Long.MAX_VALUE;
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
                    var energy = StorageUtils.getEnergyContainer(weapon, 0);
                    boolean ranged = weapon.getItem() instanceof net.silentchaos512.gear.api.item.GearItem gear
                            && gear.getGearType().matches(net.silentchaos512.gear.setup.gear.GearTypes.RANGED_WEAPON.get());
                    long usage = ranged ? MekaWeapons.general.mekaBowEnergyUsage.get()
                            : MekaWeapons.general.mekaTanaEnergyUsage.get();
                    if (energy == null || energy.getEnergy() < usage) {
                        return 0.0F;
                    }
                    int setting = unit.getCustomInstance().attackDamage().ordinal();
                    return unit.getInstalledCount() > 4
                            ? setting / 5.0F * (unit.getInstalledCount() + 1)
                            : setting;
                }
            }
        } catch (LinkageError ignored) {
            // MekaWeapons absent
        }
        return 0.0F;
    }
}
