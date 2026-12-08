package hmjn023.sgex.module.compat.slashblade;

import mods.flammpfeil.slashblade.entity.BladeItemEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Dropped Reforged SlashBlade entity that stands upright like a native SlashBlade. */
public class SBToolItemEntity extends BladeItemEntity {
    public SBToolItemEntity(EntityType<? extends BladeItemEntity> type, Level level) {
        super(type, level);
    }
}
