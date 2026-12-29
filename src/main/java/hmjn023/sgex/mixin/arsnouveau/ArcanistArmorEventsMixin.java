// SPDX-License-Identifier: GPL-3.0-only
// Integration based on TicEXArsModule (LGPL-3.0-only), (c) 2025, 2026 Moffy.
// Adapted for Silent Gear by hmjn023, 2026-12-30. See THIRD_PARTY_NOTICES.md.

package hmjn023.sgex.mixin.arsnouveau;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import hmjn023.sgex.core.ArcaneArmorCore;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.github.jarva.allthearcanistgear.common.event.ArmorEvents", remap = false)
abstract class ArcanistArmorEventsMixin {
    @WrapOperation(method = "processArmorEvent", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack useDonorProtection(LivingEntity wearer, EquipmentSlot slot, Operation<ItemStack> original) {
        ItemStack equipped = original.call(wearer, slot);
        return ArcaneArmorCore.findSourceArmor(equipped, slot).orElse(equipped);
    }
}
