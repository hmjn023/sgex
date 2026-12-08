package hmjn023.sgex.mixin.apotheosis;

import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LootCategory.class, remap = false)
public abstract class LootCategoryMixin {
    @Inject(method = "forItem", at = @At("RETURN"), cancellable = true)
    private static void sgex$mapSilentGearToLootCategory(ItemStack stack, CallbackInfoReturnable<LootCategory> cir) {
        LootCategory current = cir.getReturnValue();
        if (current != null && !current.isNone()) {
            return;
        }
        if (stack.isEmpty() || !(stack.getItem() instanceof GearItem gearItem)) {
            return;
        }
        GearType type = gearItem.getGearType();
        if (type.matches(GearTypes.HELMET.get())) {
            cir.setReturnValue(Apoth.LootCategories.HELMET);
        } else if (type.matches(GearTypes.CHESTPLATE.get())) {
            cir.setReturnValue(Apoth.LootCategories.CHESTPLATE);
        } else if (type.matches(GearTypes.LEGGINGS.get())) {
            cir.setReturnValue(Apoth.LootCategories.LEGGINGS);
        } else if (type.matches(GearTypes.BOOTS.get())) {
            cir.setReturnValue(Apoth.LootCategories.BOOTS);
        } else if (type.matches(GearTypes.RANGED_WEAPON.get())) {
            cir.setReturnValue(Apoth.LootCategories.BOW);
        } else if (type.matches(GearTypes.HARVEST_TOOL.get())) {
            cir.setReturnValue(Apoth.LootCategories.BREAKER);
        } else if (type.matches(GearTypes.MELEE_WEAPON.get()) || type.matches(GearTypes.WEAPON.get())) {
            cir.setReturnValue(Apoth.LootCategories.MELEE_WEAPON);
        }
    }
}
