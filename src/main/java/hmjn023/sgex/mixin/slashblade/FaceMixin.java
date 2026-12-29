package hmjn023.sgex.mixin.slashblade;

import hmjn023.sgex.module.compat.slashblade.SGEXSBRenderContext;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = Face.class, remap = false)
public abstract class FaceMixin {
    // SlashBlade packs the color before calling Face; changing BladeRenderState here is too late.
    @ModifyVariable(
            method = "addFaceForRender(Lcom/mojang/blaze3d/vertex/VertexConsumer;FLorg/joml/Matrix4f;Lorg/joml/Matrix3f;II)V",
            at = @At("HEAD"), argsOnly = true, index = 6, require = 0
    )
    private int sgex$applyMaterialColor(int originalColor) {
        return SGEXSBRenderContext.applyGroupTint(originalColor);
    }
}
