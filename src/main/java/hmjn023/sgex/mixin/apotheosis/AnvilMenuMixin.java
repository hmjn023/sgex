package hmjn023.sgex.mixin.apotheosis;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import hmjn023.sgex.module.compat.apotheosis.ApotheosisModule;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = AnvilMenu.class, remap = false)
abstract class AnvilMenuMixin {
    // The second lookup reads the book after NeoForge has allowed vanilla processing.
    @ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;"
                    + "getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)"
                    + "Lnet/minecraft/world/item/enchantment/ItemEnchantments;"))
    private ItemEnchantments sgex$protectExistingLevels(ItemEnchantments incoming) {
        var menu = (AnvilMenu) (Object) this;
        return ApotheosisModule.filterAnvilBook(menu.getSlot(0).getItem(), menu.getSlot(1).getItem(), incoming);
    }
}
