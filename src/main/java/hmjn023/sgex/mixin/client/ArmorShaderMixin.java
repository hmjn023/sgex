package hmjn023.sgex.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import hmjn023.sgex.client.SGEXShaders;
import hmjn023.sgex.config.SGEXConfig;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HumanoidArmorLayer.class)
abstract class ArmorShaderMixin {
    // At the foil check NeoForge has already selected, animated and drawn the model for this slot.
    @ModifyExpressionValue(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;"
            + "Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            remap = false, require = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hasFoil()Z"))
    private boolean sgex$renderArmorEffect(boolean foil, @Local ItemStack stack, @Local Model model,
            @Local(argsOnly = true) PoseStack pose, @Local(argsOnly = true) MultiBufferSource buffers,
            @Local(argsOnly = true) int light, @Local(argsOnly = true) EquipmentSlot slot) {
        if (!SGEXConfig.USE_SHADER.get()) return foil;
        int visual = SGEXShaders.hasCosmicVisual(stack) ? -1 : SGEXShaders.getTraceTier(stack);
        if (visual == 0) return foil;
        if (!SGEXShaders.ready(visual)) return true;
        var consumer = SGEXShaders.armorPass(buffers, visual, slot == EquipmentSlot.LEGS);
        model.renderToBuffer(pose, consumer, light, OverlayTexture.NO_OVERLAY, 0x78FFFFFF);
        return foil;
    }
}
