package hmjn023.sgex.mixin.mekanism;

import mekanism.api.gear.IModule;
import mekanism.common.content.gear.IRadialModuleContainerItem;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.compat.mekanism.MekanismModule;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearItem;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = GearItem.class, remap = false)
public interface GearItemMekanismMixin extends IRadialModuleContainerItem {
    @Override
    default ResourceLocation getRadialIdentifier() {
        return ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "mekanic_gear");
    }

    @Override
    default boolean supportsSlotType(ItemStack stack, EquipmentSlot slotType) {
        if (!MekanismModule.isMekanicCoreAllowed(stack)) {
            return false;
        }
        boolean slotMatched;
        if (stack.getItem() instanceof ArmorItem armorItem) {
            slotMatched = armorItem.getEquipmentSlot() == slotType;
        } else {
            slotMatched = slotType == EquipmentSlot.MAINHAND || slotType == EquipmentSlot.OFFHAND;
        }
        return slotMatched && getModules(stack).stream().anyMatch(IModule::handlesAnyModeChange);
    }
}
