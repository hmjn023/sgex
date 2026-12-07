package hmjn023.sgex.module.compat.projecte;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;

import java.util.function.Supplier;

/** Rebuilt Silent Gear Singular Gem armor piece. */
public final class SingularGemArmorItem extends ArmorItem implements GearItem {
    private final Supplier<GearType> gearTypeSupplier;

    public SingularGemArmorItem(Holder<ArmorMaterial> material, Type type, Supplier<GearType> gearTypeSupplier, Properties properties) {
        super(material, type, properties.stacksTo(1));
        this.gearTypeSupplier = gearTypeSupplier;
    }

    @Override
    public GearType getGearType() {
        return gearTypeSupplier.get();
    }
}
