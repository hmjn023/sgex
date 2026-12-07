package hmjn023.sgex.module.compat.mekanism;

import net.minecraft.world.item.Item;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;

import java.util.function.Supplier;

/** A lightweight optional gear host whose gear type is supplied by Silent Gear's registry. */
public class GroupACompatTypedGearItem extends Item implements GearItem {
    private final Supplier<GearType> gearTypeSupplier;

    public GroupACompatTypedGearItem(Properties properties, Supplier<GearType> gearTypeSupplier) {
        super(properties.stacksTo(1));
        this.gearTypeSupplier = gearTypeSupplier;
    }

    @Override
    public GearType getGearType() {
        return gearTypeSupplier.get();
    }
}
