package hmjn023.sgex.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Access the vanilla invulnerability-window damage accumulator used by TConstruct secondary hits. */
@Mixin(value = LivingEntity.class, remap = false)
public interface LivingEntityLastHurtAccessor {
    @Accessor(value = "lastHurt", remap = false)
    float sgex$getLastHurt();

    @Accessor(value = "lastHurt", remap = false)
    void sgex$setLastHurt(float damage);
}
