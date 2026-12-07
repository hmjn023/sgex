package hmjn023.sgex.module.compat.avaritia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.client.SGEXShaders;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.registry.SGEXDataComponents;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidType;

/** Client-only wing overlay and molten fluid texture extensions for the Avaritia module. */
public final class AvaritiaWingRenderHook {
    private static final ResourceLocation WING_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "textures/entity/celestial_wings.png");

    private AvaritiaWingRenderHook() {
    }

    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(AvaritiaWingRenderHook::renderWings);
        modEventBus.addListener(AvaritiaWingRenderHook::registerClientExtensions);
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        registerFluid(event, AvaritiaModule.MOLTEN_BLAZING_TYPE.get(), "blazing");
        registerFluid(event, AvaritiaModule.MOLTEN_CRYSTAL_MATRIX_TYPE.get(), "crystal_matrix");
        registerFluid(event, AvaritiaModule.MOLTEN_NEUTRON_TYPE.get(), "neutron");
        registerFluid(event, AvaritiaModule.MOLTEN_INFINITY_TYPE.get(), "infinity");
    }

    private static void registerFluid(RegisterClientExtensionsEvent event, FluidType type, String name) {
        ResourceLocation still = ResourceLocation.fromNamespaceAndPath("sgex", "fluid/molten/" + name + "/still");
        ResourceLocation flowing = ResourceLocation.fromNamespaceAndPath("sgex", "fluid/molten/" + name + "/flowing");
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return still;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return flowing;
            }
        }, type);
    }

    private static void renderWings(RenderPlayerEvent.Post event) {
        if (!SGEXConfig.USE_ARMOR_MODEL.get()) {
            return;
        }
        Player player = event.getEntity();
        if (player.isInvisible()) {
            return;
        }

        boolean hasCelestial = false;
        boolean hasTranscendental = false;
        for (ItemStack armor : player.getInventory().armor) {
            if (armor.isEmpty()) {
                continue;
            }
            InstalledCores cores = armor.getOrDefault(SGEXDataComponents.CORES.get(), InstalledCores.EMPTY);
            if (cores.entries().stream().anyMatch(core -> core.familyId().getPath().equals("celestial"))) {
                hasCelestial = true;
            }
            if (CoreEffectHandlers.effectiveTraitLevel(armor, "transcendental") > 0) {
                hasTranscendental = true;
            }
        }

        boolean isFlying = player.getAbilities().flying || player.isFallFlying() || !player.onGround();
        if (!hasCelestial && !(hasTranscendental && isFlying)) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        float partialTick = event.getPartialTick();
        float bodyYaw = Mth.lerp(partialTick, player.yBodyRotO, player.yBodyRot);
        float time = player.tickCount + partialTick;
        float flapSpeed = isFlying ? 0.35F : 0.12F;
        float flapBase = isFlying ? 28.0F : 16.0F;
        float flapAngle = flapBase + Mth.sin(time * flapSpeed) * (isFlying ? 18.0F : 6.0F);

        RenderType renderType;
        if (SGEXShaders.isCosmicReady()) {
            SGEXShaders.updateCurrentCosmicUniforms(0.92F);
            renderType = SGEXShaders.cosmicRenderType(WING_TEXTURE);
        } else {
            renderType = RenderType.entityTranslucentEmissive(WING_TEXTURE);
        }

        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(renderType);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        double yOffset = player.isCrouching() ? 1.15D : 1.38D;
        poseStack.translate(0.0D, yOffset, -0.18D);
        if (player.isCrouching()) {
            poseStack.mulPose(Axis.XP.rotationDegrees(25.0F));
        }

        // Right wing
        renderWingSide(poseStack, consumer, 1.0F, flapAngle);
        // Left wing
        renderWingSide(poseStack, consumer, -1.0F, flapAngle);

        poseStack.popPose();
    }

    private static void renderWingSide(PoseStack poseStack, VertexConsumer consumer, float side, float flapAngle) {
        poseStack.pushPose();
        poseStack.translate(side * 0.10F, 0.0F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -flapAngle));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * -12.0F));

        PoseStack.Pose pose = poseStack.last();
        float width = 1.25F;
        float height = 1.25F;

        // Front face
        vertex(consumer, pose, 0.0F, 0.25F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F);
        vertex(consumer, pose, side * width, 0.25F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F);
        vertex(consumer, pose, side * width, 0.25F - height, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, -1.0F);
        vertex(consumer, pose, 0.0F, 0.25F - height, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, -1.0F);

        // Back face
        vertex(consumer, pose, 0.0F, 0.25F - height, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F);
        vertex(consumer, pose, side * width, 0.25F - height, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F);
        vertex(consumer, pose, side * width, 0.25F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F);
        vertex(consumer, pose, 0.0F, 0.25F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);

        poseStack.popPose();
    }

    private static void vertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x,
            float y,
            float z,
            float u,
            float v,
            float nx,
            float ny,
            float nz
    ) {
        consumer.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 235)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }
}
