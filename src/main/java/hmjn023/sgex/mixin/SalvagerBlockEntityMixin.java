package hmjn023.sgex.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import hmjn023.sgex.util.CoreHelper;
import hmjn023.sgex.util.GearExtraction;
import hmjn023.sgex.util.SalvagePlan;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.block.salvager.SalvagerBlockEntity;
import net.silentchaos512.gear.crafting.recipe.salvage.SalvagingRecipe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;

@Mixin(value = SalvagerBlockEntity.class, remap = false)
public abstract class SalvagerBlockEntityMixin {
    @Shadow(remap = false) @Final private static int[] SLOTS_OUTPUT;

    @Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
    private void sgex$rejectUpgrades(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
        if (slot == 0 && CoreHelper.isSilentGearItem(stack) && GearExtraction.blocksSalvage(stack)) {
            callback.setReturnValue(false);
        }
    }

    // Reserve space for the worst case before rolling part losses. Retrying a blocked
    // machine must neither consume the input nor keep rerolling until parts disappear.
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/silentchaos512/gear/block/salvager/SalvagerBlockEntity;isOutputFull()Z"))
    private static boolean sgex$reserve(boolean full, @Local(argsOnly = true) SalvagerBlockEntity machine,
            @Local SalvagingRecipe recipe, @Share("sgexPlan") LocalRef<SalvagePlan> shared) {
        var input = machine.getInputItem();
        if (full || !CoreHelper.isSilentGearItem(input)) return full;
        long free = Arrays.stream(SLOTS_OUTPUT).filter(slot -> machine.getItem(slot).isEmpty()).count();
        var plan = SalvagePlan.prepare(input).orElse(null);
        if (plan == null) return true;
        long parts = recipe.getPossibleResults(machine).stream().filter(stack -> !plan.replaces(stack)).count();
        if (parts + plan.outputs().size() > free) return true;
        shared.set(plan);
        return false;
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/silentchaos512/gear/block/salvager/SalvagerBlockEntity;getSalvagedPartsWithChance("
                    + "Lnet/silentchaos512/gear/crafting/recipe/salvage/SalvagingRecipe;"
                    + "Lnet/minecraft/world/item/ItemStack;)Ljava/util/Collection;"))
    private static Collection<ItemStack> sgex$complete(Collection<ItemStack> rolled,
            @Share("sgexPlan") LocalRef<SalvagePlan> shared) {
        var plan = shared.get();
        if (plan == null) return rolled;
        var results = new ArrayList<>(rolled);
        results.removeIf(plan::replaces);
        results.addAll(plan.outputs());
        return results;
    }
}
