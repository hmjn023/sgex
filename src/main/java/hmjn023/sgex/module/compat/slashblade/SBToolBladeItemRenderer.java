package hmjn023.sgex.module.compat.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import mods.flammpfeil.slashblade.client.renderer.entity.BladeItemEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.item.ItemEntity;

/** Client renderer for {@link SBToolItemEntity} opening {@link SGEXSBRenderContext}. */
public class SBToolBladeItemRenderer extends BladeItemEntityRenderer {
    public SBToolBladeItemRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
            ItemEntity entity,
            float entityYaw,
            float partialTicks,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        try (SGEXSBRenderContext.Scope ignored = SGEXSBRenderContext.open(entity.getItem())) {
            super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
        }
    }
}
