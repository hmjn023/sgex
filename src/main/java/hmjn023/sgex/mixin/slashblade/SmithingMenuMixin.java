package hmjn023.sgex.mixin.slashblade;

import hmjn023.sgex.recipe.CatalystSmithingRecipe;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SmithingMenu.class, remap = false)
abstract class SmithingMenuMixin {
    @Shadow private RecipeHolder<SmithingRecipe> selectedRecipe;

    // Vanilla smithing shrinks all three slots without consulting getRemainingItems.
    @Inject(method = "shrinkStackInSlot", at = @At("HEAD"), cancellable = true)
    private void sgex$keepSourceBlade(int slot, CallbackInfo ci) {
        if (slot == SmithingMenu.BASE_SLOT && selectedRecipe != null
                && selectedRecipe.value() instanceof CatalystSmithingRecipe recipe && recipe.keepsBase()) {
            ci.cancel();
        }
    }
}
