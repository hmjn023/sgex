package hmjn023.sgex.mixin.slashblade;

import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Face;
import mods.flammpfeil.slashblade.client.renderer.util.BladeRenderState;
import hmjn023.sgex.module.compat.slashblade.SGEXSBRenderContext;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Face.class, remap = false)
public abstract class FaceMixin {
    @Inject(
            method = "addFaceForRender(Lcom/mojang/blaze3d/vertex/VertexConsumer;FLorg/joml/Matrix4f;Lorg/joml/Matrix3f;II)V",
            at = @At("HEAD"),
            require = 0
    )
    private void sgex$applyMaterialColor(
            VertexConsumer consumer,
            float textureOffset,
            Matrix4f matrix4f,
            Matrix3f normalMatrix,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci
    ) {
        Integer override = SGEXSBRenderContext.colorOverride();
        if (override != null && override != 0xFFFFFFFF) {
            BladeRenderState.setCol(override, false);
        }
    }
}
