package hmjn023.sgex.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.client.renderer.layers.LayerMainBlade;
import mods.flammpfeil.slashblade.registry.combo.ComboState;
import hmjn023.sgex.module.compat.slashblade.SGEXSBRenderContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LayerMainBlade.class, remap = false)
public abstract class LayerMainBladeMixin {
    @Unique
    private SGEXSBRenderContext.Scope sgex$scope;

    @Inject(method = "renderMainBlade", at = @At("HEAD"))
    private void sgex$openMainBladeContext(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            LivingEntity entity,
            float partialTicks,
            ItemStack stack,
            ISlashBladeState state,
            ComboState combo,
            double time,
            CallbackInfo ci
    ) {
        sgex$scope = SGEXSBRenderContext.open(stack);
    }

    @Inject(method = "renderMainBlade", at = @At("RETURN"))
    private void sgex$closeMainBladeContext(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            LivingEntity entity,
            float partialTicks,
            ItemStack stack,
            ISlashBladeState state,
            ComboState combo,
            double time,
            CallbackInfo ci
    ) {
        if (sgex$scope != null) {
            sgex$scope.close();
            sgex$scope = null;
        }
    }
}
