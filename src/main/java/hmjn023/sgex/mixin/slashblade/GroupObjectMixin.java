package hmjn023.sgex.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hmjn023.sgex.module.compat.slashblade.SGEXSBRenderContext;
import mods.flammpfeil.slashblade.client.renderer.model.obj.GroupObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GroupObject.class, remap = false)
public abstract class GroupObjectMixin {
    @Shadow public String name;

    @Inject(method = "render", at = @At("HEAD"))
    private void sgex$enterGroup(VertexConsumer consumer, PoseStack pose, int light, int color, CallbackInfo ci) {
        SGEXSBRenderContext.enterGroup(name);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void sgex$leaveGroup(VertexConsumer consumer, PoseStack pose, int light, int color, CallbackInfo ci) {
        SGEXSBRenderContext.leaveGroup();
    }
}
