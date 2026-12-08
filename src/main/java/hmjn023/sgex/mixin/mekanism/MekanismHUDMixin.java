package hmjn023.sgex.mixin.mekanism;

import mekanism.client.render.hud.MekanismHUD;
import mekanism.common.tags.MekanismTags;
import hmjn023.sgex.module.compat.mekanism.MekanismModule;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = MekanismHUD.class, remap = false)
public abstract class MekanismHUDMixin {
    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"
            ),
            require = 0
    )
    private boolean sgex$allowMekanicHelmetHud(ItemStack stack, TagKey<Item> tag) {
        if (stack.is(tag)) {
            return true;
        }
        return tag.equals(MekanismTags.Items.MEKASUIT_HUD_RENDERER) && MekanismModule.isMekaHelmet(stack);
    }
}
