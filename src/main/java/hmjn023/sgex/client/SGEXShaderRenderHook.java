package hmjn023.sgex.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class SGEXShaderRenderHook {
    private static final ResourceLocation ARMOR_OVERLAY_TEX =
            ResourceLocation.withDefaultNamespace("textures/models/armor/iron_layer_1.png");

    private SGEXShaderRenderHook() {
    }

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (!SGEXConfig.USE_SHADER.get()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        boolean hasCosmic = false;
        int maxTraceTier = 0;

        for (ItemStack armor : entity.getArmorSlots()) {
            if (armor.isEmpty()) {
                continue;
            }
            if (SGEXShaders.hasCosmicVisual(armor)) {
                hasCosmic = true;
            }
            maxTraceTier = Math.max(maxTraceTier, SGEXShaders.getTraceTier(armor));
        }

        if (hasCosmic && SGEXShaders.isCosmicReady()) {
            SGEXShaders.updateCurrentCosmicUniforms(0.45F);
            RenderType cosmicType = SGEXShaders.cosmicRenderType(ARMOR_OVERLAY_TEX);
            renderModelOverlay(event, entity, cosmicType, FastColor.ARGB32.color(115, 255, 255, 255));
        } else if (maxTraceTier > 0 && SGEXShaders.isTraceReady()) {
            SGEXShaders.updateCurrentTraceUniforms(maxTraceTier);
            RenderType traceType = SGEXShaders.traceRenderType(ARMOR_OVERLAY_TEX);
            renderModelOverlay(event, entity, traceType, FastColor.ARGB32.color(120, 255, 255, 255));
        }
    }

    private static void renderModelOverlay(RenderLivingEvent.Post<?, ?> event, LivingEntity entity,
                                           RenderType renderType, int color) {
        PoseStack poseStack = event.getPoseStack();
        float bodyYaw = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        float scale = 0.9375F * 1.03F;
        poseStack.scale(scale, scale, scale);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(renderType);
        event.getRenderer().getModel().renderToBuffer(
                poseStack,
                consumer,
                event.getPackedLight(),
                OverlayTexture.NO_OVERLAY,
                color
        );
        poseStack.popPose();
    }
}
