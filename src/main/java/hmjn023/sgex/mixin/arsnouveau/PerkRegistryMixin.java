// SPDX-License-Identifier: GPL-3.0-only
// Integration based on TicEXArsModule (LGPL-3.0-only), (c) 2025, 2026 Moffy.
// Adapted for Silent Gear by hmjn023, 2026-12-30. See THIRD_PARTY_NOTICES.md.

package hmjn023.sgex.mixin.arsnouveau;

import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import com.hollingsworth.arsnouveau.api.registry.PerkRegistry;
import hmjn023.sgex.core.ArcaneArmorCore;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = PerkRegistry.class, remap = false)
abstract class PerkRegistryMixin {
    @Inject(method = "getPerkProvider(Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true)
    private static void useDonorThreadSlots(ItemStack gear, CallbackInfoReturnable<List<List<PerkSlot>>> callback) {
        ItemStack source = ArcaneArmorCore.findArsArmor(gear);
        if (!source.isEmpty()) callback.setReturnValue(PerkRegistry.getPerkProvider(source.getItem()));
    }
}
