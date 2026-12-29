// SPDX-License-Identifier: GPL-3.0-only
// Integration based on TicEXArsModule (LGPL-3.0-only), (c) 2025, 2026 Moffy.
// Adapted for Silent Gear by hmjn023, 2026-12-30. See THIRD_PARTY_NOTICES.md.

package hmjn023.sgex.module.compat.arsnouveau;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Cooldown belongs to the triggering equipment, not the wearer. */
final class ReactiveCooldown {
    private static final String NEXT_CAST = "sgex_reactive_next_cast";

    private ReactiveCooldown() {
    }

    static boolean isReady(ItemStack stack, long now) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || now >= data.copyTag().getLong(NEXT_CAST);
    }

    static void markUsed(ItemStack stack, long now, int cooldown) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
        tag.putLong(NEXT_CAST, now + Math.max(0, cooldown));
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
}
