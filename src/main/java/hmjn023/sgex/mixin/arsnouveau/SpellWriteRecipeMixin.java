// SPDX-License-Identifier: GPL-3.0-only
// Integration based on TicEXArsModule (LGPL-3.0-only), (c) 2025, 2026 Moffy.
// Adapted for Silent Gear by hmjn023, 2026-12-30. See THIRD_PARTY_NOTICES.md.

package hmjn023.sgex.mixin.arsnouveau;

import com.hollingsworth.arsnouveau.api.registry.SpellCasterRegistry;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ReactiveEnchantmentRecipe;
import com.hollingsworth.arsnouveau.common.crafting.recipes.SpellWriteRecipe;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

/** Allows Ars' existing parchment-writing recipe to recognise an installed Reactive Core. */
@Mixin(value = SpellWriteRecipe.class, remap = false)
public abstract class SpellWriteRecipeMixin extends EnchantingApparatusRecipe {
    protected SpellWriteRecipeMixin() {
        super(Ingredient.EMPTY, ItemStack.EMPTY, List.of(), 0, true);
    }

    @Inject(method = "matches(Lcom/hollingsworth/arsnouveau/common/crafting/recipes/ApparatusRecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void sgex$matchReactiveCore(ApparatusRecipeInput input, Level level, Player player,
                                       CallbackInfoReturnable<Boolean> result) {
        if (!CoreHelper.hasCore(input.catalyst(), ResourceLocation.fromNamespaceAndPath("sgex", "reactive"))) {
            return;
        }
        ItemStack parchment = ReactiveEnchantmentRecipe.getParchment(input.pedestals());
        if (parchment.isEmpty()) {
            return;
        }
        var caster = SpellCasterRegistry.from(parchment);
        if (caster != null && !caster.getSpell().isEmpty() && super.matches(input, level, player)) {
            result.setReturnValue(true);
        }
    }
}
