package hmjn023.sgex.module.compat.slashblade;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Both Silent Gear part recipes and final reconstruction reuse the blade blueprint. */
public final class ReusableSlashBladeBlueprintItem extends Item {
    public ReusableSlashBladeBlueprintItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return stack.copyWithCount(1);
    }
}
