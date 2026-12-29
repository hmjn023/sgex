package hmjn023.sgex.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import hmjn023.sgex.client.SGEXItemShaderContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.client.renderer.GearRangedItemRenderer;
import net.silentchaos512.gear.core.component.GearConstructionData;
import net.silentchaos512.gear.gear.part.PartInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(value = GearRangedItemRenderer.class, remap = false)
public abstract class GearRangedItemRendererMixin {
    @WrapMethod(method = "renderByItem", remap = false)
    private void sgex$renderWithItemShaders(ItemStack stack, ItemDisplayContext display, PoseStack pose,
                                            MultiBufferSource buffers, int light, int overlay, Operation<Void> original) {
        try (SGEXItemShaderContext.Scope ignored = SGEXItemShaderContext.open(stack, pose, buffers, light, overlay)) {
            original.call(stack, display, pose, buffers, light, overlay);
            SGEXItemShaderContext.flush();
        }
    }

    @WrapOperation(method = "renderByItem", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/silentchaos512/gear/client/renderer/GearRangedItemRenderer;getPartTextureLocations(Lnet/silentchaos512/gear/api/item/GearType;Lnet/silentchaos512/gear/gear/part/PartInstance;Lnet/silentchaos512/gear/core/component/GearConstructionData;)Ljava/util/List;"), remap = false)
    private List<ResourceLocation> sgex$selectPart(GearRangedItemRenderer self, GearType type, PartInstance part,
                                                   GearConstructionData construction,
                                                   Operation<List<ResourceLocation>> original) {
        SGEXItemShaderContext.selectPart(part, construction);
        return original.call(self, type, part, construction);
    }

    @WrapOperation(method = "renderByItem", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/silentchaos512/gear/client/renderer/GearRangedItemRenderer;getQuadsForSprite(Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)Ljava/util/List;"), remap = false)
    private List<BakedQuad> sgex$queuePartOverlay(GearRangedItemRenderer self, TextureAtlasSprite sprite,
                                                 Operation<List<BakedQuad>> original) {
        List<BakedQuad> quads = original.call(self, sprite);
        SGEXItemShaderContext.queueQuads(quads);
        return quads;
    }
}
