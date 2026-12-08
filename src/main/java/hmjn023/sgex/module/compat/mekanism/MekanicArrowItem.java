package hmjn023.sgex.module.compat.mekanism;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Virtual energy arrow item supplied to {@code mekanic}-cored Silent Gear bows. */
public class MekanicArrowItem extends ArrowItem {
    public MekanicArrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull AbstractArrow createArrow(
            @NotNull Level level,
            @NotNull ItemStack ammo,
            @NotNull LivingEntity shooter,
            @Nullable ItemStack weapon
    ) {
        return new MekanicProjectile(level, shooter, ammo.copyWithCount(1), weapon);
    }

    @Override
    public boolean isInfinite(@NotNull ItemStack ammo, @NotNull ItemStack bow, @NotNull LivingEntity livingEntity) {
        return true;
    }
}
