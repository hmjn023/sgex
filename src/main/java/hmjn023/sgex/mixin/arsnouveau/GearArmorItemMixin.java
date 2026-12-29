// SPDX-License-Identifier: GPL-3.0-only
// Integration based on TicEXArsModule (LGPL-3.0-only), (c) 2025, 2026 Moffy.
// Adapted for Silent Gear by hmjn023, 2026-12-30. See THIRD_PARTY_NOTICES.md.

package hmjn023.sgex.mixin.arsnouveau;

import hmjn023.sgex.core.ArcaneArmorCore;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.item.gear.GearArmorItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GearArmorItem.class, remap = false)
abstract class GearArmorItemMixin extends ArmorItem {
    private GearArmorItemMixin(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Inject(method = "makesPiglinsNeutral", at = @At("RETURN"), cancellable = true)
    private void useDonorPiglinNeutrality(ItemStack gear, LivingEntity wearer, CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValue()) return;
        ItemStack source = ArcaneArmorCore.findArsArmor(gear);
        if (!source.isEmpty() && source.makesPiglinsNeutral(wearer)) callback.setReturnValue(true);
    }

    @Override
    public boolean canWalkOnPowderedSnow(ItemStack gear, LivingEntity wearer) {
        ItemStack source = ArcaneArmorCore.findArsArmor(gear);
        return (!source.isEmpty() && source.canWalkOnPowderedSnow(wearer)) || super.canWalkOnPowderedSnow(gear, wearer);
    }
}
