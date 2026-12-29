// SPDX-License-Identifier: GPL-3.0-only
// Integration based on TicEXTaczModule (GPL-3.0-only), (c) 2025, 2026 Moffy.
// Adapted for Silent Gear by hmjn023, 2026-12-30. See THIRD_PARTY_NOTICES.md.

package hmjn023.sgex.module.compat.tacz;

import com.tacz.guns.item.ModernKineticGunItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearProperties;
import net.silentchaos512.gear.setup.SgDataComponents;
import net.silentchaos512.gear.util.GearData;
import net.silentchaos512.gear.util.GearHelper;

import java.util.function.Consumer;

/** Rebuilt Silent Gear firearm host item for TaCZ integration. */
public final class BlitzGunItem extends ModernKineticGunItem implements GearItem {
    public BlitzGunItem() {
        super();
    }

    @Override
    public GearType getGearType() {
        return TaCZModule.BLITZ_TYPE.get();
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        // Previously crafted guns can still carry the old cached ranged-only stats.
        if (!level.isClientSide()) {
            var stats = stack.get(SgDataComponents.GEAR_PROPERTIES);
            if (stats != null && !stats.properties().containsKey(GearProperties.ATTACK_DAMAGE.get())
                    && !GearData.getConstruction(stack).parts().isEmpty()) {
                GearData.recalculateGearData(stack, entity instanceof Player player ? player : null);
            }
        }
        GearHelper.inventoryTick(stack, level, entity, slot, selected);
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return GearData.getProperties(stack).getNumberInt(getDurabilityStat());
    }

    @Override
    public void setDamage(ItemStack stack, int damage) {
        GearHelper.setDamage(stack, damage, super::setDamage);
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBreak) {
        return GearHelper.damageItem(stack, amount, entity, onBreak);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return GearHelper.getIsRepairable(stack, repair);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return GearHelper.getBarWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return GearHelper.getBarColor(stack);
    }
}
