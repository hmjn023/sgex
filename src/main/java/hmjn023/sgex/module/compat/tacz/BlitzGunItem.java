package hmjn023.sgex.module.compat.tacz;

import net.minecraft.world.item.Item;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

/** Rebuilt Silent Gear firearm host item for TaCZ integration. */
public final class BlitzGunItem extends Item implements GearItem {
    public BlitzGunItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public GearType getGearType() {
        return GearTypes.RANGED_WEAPON.get();
    }
}
