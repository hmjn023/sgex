package hmjn023.sgex.module.compat.mekanism;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class MekaPlateArmorItem extends ArmorItem implements GearItem {
    private static final int ENERGY_PER_DURABILITY = 100;
    private final Supplier<GearType> gearTypeSupplier;

    public MekaPlateArmorItem(Holder<ArmorMaterial> material, Type type, Supplier<GearType> gearTypeSupplier, Properties properties) {
        super(material, type, properties);
        this.gearTypeSupplier = gearTypeSupplier;
    }

    @Override
    public GearType getGearType() {
        return gearTypeSupplier.get();
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
        if (amount <= 0) {
            return 0;
        }
        var energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        int cost = amount * ENERGY_PER_DURABILITY;
        if (energy != null && energy.extractEnergy(cost, true) >= cost) {
            energy.extractEnergy(cost, false);
            return 0;
        }
        return super.damageItem(stack, amount, entity, onBroken);
    }
}
