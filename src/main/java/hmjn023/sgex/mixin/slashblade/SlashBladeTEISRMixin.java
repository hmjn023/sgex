package hmjn023.sgex.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.flammpfeil.slashblade.client.renderer.SlashBladeTEISR;
import hmjn023.sgex.module.compat.slashblade.SGEXSBRenderContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SlashBladeTEISR.class, remap = false)
public abstract class SlashBladeTEISRMixin {
    @Unique
    private SGEXSBRenderContext.Scope sgex$scope;

    @Inject(method = "renderByItem", at = @At("HEAD"))
    private void sgex$openContextByItem(
            ItemStack stack,
            ItemDisplayContext transformType,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci
    ) {
        sgex$scope = SGEXSBRenderContext.open(stack);
    }

    @Inject(method = "renderByItem", at = @At("RETURN"))
    private void sgex$closeContextByItem(
            ItemStack stack,
            ItemDisplayContext transformType,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci
    ) {
        if (sgex$scope != null) {
            sgex$scope.close();
            sgex$scope = null;
        }
    }
}
