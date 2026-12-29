package hmjn023.sgex.mixin;

import java.util.function.BiFunction;
import net.silentchaos512.gear.api.property.TraitListProperty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Silent Gear 4.2.2 combines material trait levels as ints before clamping. */
@Mixin(value = TraitListProperty.class, remap = false)
public abstract class TraitListPropertyMixin {
    @ModifyArg(
            method = "computeTraits",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;merge(Ljava/lang/Object;Ljava/lang/Object;Ljava/util/function/BiFunction;)Ljava/lang/Object;", ordinal = 0, remap = false),
            index = 2,
            remap = false
    )
    private BiFunction<Object, Object, Object> sgex$saturateTraitLevelSum(
            BiFunction<Object, Object, Object> originalMerge) {
        return (left, right) -> {
            if (left instanceof Integer first && right instanceof Integer second) {
                long sum = (long) first + second;
                return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, sum));
            }
            return originalMerge.apply(left, right);
        };
    }
}
