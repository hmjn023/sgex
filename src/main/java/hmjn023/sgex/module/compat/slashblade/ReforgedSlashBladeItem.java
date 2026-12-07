package hmjn023.sgex.module.compat.slashblade;

import net.minecraft.world.item.Item;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

/** Rebuilt Silent Gear SlashBlade host item. */
public final class ReforgedSlashBladeItem extends Item implements GearItem {
    public ReforgedSlashBladeItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public GearType getGearType() {
        return GearTypes.SWORD.get();
    }
}
