package hmjn023.sgex.module.compat.mekanism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * Client-only 2-layer 3D MekaSuit module renderer, HUD overlay, and MekaEdge discharge particles.
 * Kept isolated so dedicated servers never resolve client renderer classes.
 */
public final class MekanismArmorRenderHook {
    private static final ResourceLocation MEKA_MODULE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "textures/entity/meka_modules.png");

    private MekanismArmorRenderHook() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(MekanismArmorRenderHook::afterLivingRender);
        NeoForge.EVENT_BUS.addListener(MekanismArmorRenderHook::renderMekaSuitHud);
        NeoForge.EVENT_BUS.addListener(MekanismArmorRenderHook::onClientTick);
        NeoForge.EVENT_BUS.addListener(MekanismArmorRenderHook::onAttackEntity);
    }

    private static boolean hasMekanicArmor(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof MekaPlateArmorItem) {
            return true;
        }
        return CoreHelper.getInstalledCores(stack).entries().stream()
                .anyMatch(core -> core.familyId().getPath().equals("mekanic"));
    }

    private static void afterLivingRender(RenderLivingEvent.Post<?, ?> event) {
        if (!SGEXConfig.USE_ARMOR_MODEL.get()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity.isInvisible()) {
            return;
        }

        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack legs = entity.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feet = entity.getItemBySlot(EquipmentSlot.FEET);

        boolean hasHead = hasMekanicArmor(head);
        boolean hasChest = hasMekanicArmor(chest);
        boolean hasLegs = hasMekanicArmor(legs);
        boolean hasFeet = hasMekanicArmor(feet);

        if (!hasHead && !hasChest && !hasLegs && !hasFeet) {
            return;
        }

        // Layer 1: Energy conduit overlay on the armor silhouette
        PoseStack poseStack = event.getPoseStack();
        float partialTick = event.getPartialTick();
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        float overlayScale = 0.9375F * 1.03F;
        poseStack.scale(overlayScale, overlayScale, overlayScale);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        VertexConsumer overlay = event.getMultiBufferSource()
                .getBuffer(RenderType.entityTranslucent(MEKA_MODULE_TEXTURE));
        event.getRenderer().getModel().renderToBuffer(
                poseStack,
                overlay,
                event.getPackedLight(),
                OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(68, 64, 224, 255)
        );
        poseStack.popPose();

        // Layer 2: 3D MekaSuit module geometry (jetpack pods, solar fin, visor)
        VertexConsumer moduleConsumer = event.getMultiBufferSource()
                .getBuffer(RenderType.entityTranslucentEmissive(MEKA_MODULE_TEXTURE));

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));

        if (hasChest) {
            renderChestModules(poseStack, moduleConsumer, entity.isCrouching());
        }
        if (hasHead) {
            float headYaw = Mth.lerp(partialTick, entity.yHeadRotO, entity.yHeadRot) - bodyYaw;
            float headPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
            renderHeadModules(poseStack, moduleConsumer, headYaw, headPitch, entity.isCrouching());
        }

        poseStack.popPose();
    }

    private static void renderChestModules(PoseStack poseStack, VertexConsumer consumer, boolean crouching) {
        poseStack.pushPose();
        double yBase = crouching ? 1.08D : 1.32D;
        poseStack.translate(0.0D, yBase, -0.20D);
        if (crouching) {
            poseStack.mulPose(Axis.XP.rotationDegrees(25.0F));
        }

        // Central energy core module
        renderBox(poseStack, consumer, -0.10F, -0.28F, -0.08F, 0.10F, 0.02F, 0.02F, 72, 230, 255, 220);
        // Left & right jetpack thruster pods
        renderBox(poseStack, consumer, -0.22F, -0.34F, -0.10F, -0.11F, -0.02F, 0.01F, 52, 190, 235, 215);
        renderBox(poseStack, consumer, 0.11F, -0.34F, -0.10F, 0.22F, -0.02F, 0.01F, 52, 190, 235, 215);

        poseStack.popPose();
    }

    private static void renderHeadModules(
            PoseStack poseStack,
            VertexConsumer consumer,
            float headYaw,
            float headPitch,
            boolean crouching
    ) {
        poseStack.pushPose();
        poseStack.translate(0.0D, crouching ? 1.24D : 1.50D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-headYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(headPitch));

        // Glowing visor band on front of helmet
        renderBox(poseStack, consumer, -0.22F, 0.18F, 0.23F, 0.22F, 0.27F, 0.27F, 80, 245, 255, 200);
        // Solar helmet array fin on top
        renderBox(poseStack, consumer, -0.18F, 0.48F, -0.18F, 0.18F, 0.52F, 0.18F, 40, 180, 245, 210);

        poseStack.popPose();
    }

    private static void renderBox(
            PoseStack poseStack,
            VertexConsumer consumer,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            int r,
            int g,
            int b,
            int a
    ) {
        PoseStack.Pose pose = poseStack.last();
        // Front (+Z)
        quad(consumer, pose, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0, 0, 1, r, g, b, a);
        // Back (-Z)
        quad(consumer, pose, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0, 0, -1, r, g, b, a);
        // Top (+Y)
        quad(consumer, pose, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ, 0, 1, 0, r, g, b, a);
        // Bottom (-Y)
        quad(consumer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, 0, -1, 0, r, g, b, a);
        // Right (+X)
        quad(consumer, pose, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1, 0, 0, r, g, b, a);
        // Left (-X)
        quad(consumer, pose, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1, 0, 0, r, g, b, a);
    }

    private static void quad(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            float nx, float ny, float nz,
            int r, int g, int b, int a
    ) {
        consumer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setUv(0, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x2, y2, z2).setColor(r, g, b, a).setUv(1, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x3, y3, z3).setColor(r, g, b, a).setUv(1, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x4, y4, z4).setColor(r, g, b, a).setUv(0, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }

    private static void renderMekaSuitHud(RenderGuiEvent.Post event) {
        if (!SGEXConfig.USE_ARMOR_MODEL.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }

        long totalEnergy = 0L;
        long totalCapacity = 0L;
        int armorPieces = 0;
        int moduleCount = 0;

        for (ItemStack armor : player.getInventory().armor) {
            if (!hasMekanicArmor(armor)) {
                continue;
            }
            armorPieces++;
            var energy = armor.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy != null) {
                totalEnergy += energy.getEnergyStored();
                totalCapacity += energy.getMaxEnergyStored();
            }
            var container = mekanism.api.gear.IModuleHelper.INSTANCE.getModuleContainer(armor);
            if (container != null && container.installedCount() > 0) {
                moduleCount += container.installedCount();
            } else {
                var modules = armor.get(GroupACompatDataComponents.MEKANISM_MODULES.get());
                if (modules != null) {
                    moduleCount += modules.size();
                }
            }
        }

        ItemStack mainHand = player.getMainHandItem();
        boolean holdingMekaEdge = mainHand.getItem() == MekanismModule.MEKA_EDGE.get();
        if (armorPieces == 0 && !holdingMekaEdge) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int x = 8;
        int y = 8;
        int width = 128;
        int height = holdingMekaEdge && armorPieces > 0 ? 34 : 24;

        graphics.fill(x, y, x + width, y + height, 0x88101822);
        graphics.renderOutline(x, y, width, height, 0xCC33D6FF);

        if (armorPieces > 0) {
            int pct = totalCapacity > 0 ? (int) Math.min(100L, (totalEnergy * 100L) / totalCapacity) : 100;
            String shieldTag = SGEXConfig.MEKAPLATE_USE_SHIELD.get() ? "SHIELD ON" : "SHIELD OFF";
            graphics.drawString(mc.font, "MekaSuit " + pct + "% [" + moduleCount + "M]", x + 5, y + 4, 0xFF55E6FF, false);
            graphics.drawString(mc.font, shieldTag + " (" + armorPieces + "/4)", x + 5, y + 14, 0xFFAEEBFF, false);
        } else {
            String mode = mainHand.getOrDefault(GroupACompatDataComponents.MEKA_MODE.get(), "NORMAL");
            graphics.drawString(mc.font, "MekaEdge [" + mode + "]", x + 5, y + 4, 0xFF55E6FF, false);
            var edgeEnergy = mainHand.getCapability(Capabilities.EnergyStorage.ITEM);
            int pct = edgeEnergy != null && edgeEnergy.getMaxEnergyStored() > 0
                    ? (int) Math.min(100L, (edgeEnergy.getEnergyStored() * 100L) / edgeEnergy.getMaxEnergyStored())
                    : 100;
            graphics.drawString(mc.font, "Energy: " + pct + "%", x + 5, y + 14, 0xFFAEEBFF, false);
        }
        if (holdingMekaEdge && armorPieces > 0) {
            String mode = mainHand.getOrDefault(GroupACompatDataComponents.MEKA_MODE.get(), "NORMAL");
            graphics.drawString(mc.font, "MekaEdge: " + mode, x + 5, y + 24, 0xFF80F0FF, false);
        }
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || mc.isPaused()) {
            return;
        }
        if (player.getMainHandItem().getItem() != MekanismModule.MEKA_EDGE.get()) {
            return;
        }
        if (player.swinging || player.tickCount % 6 == 0) {
            double angle = (player.tickCount * 0.4D);
            double px = player.getX() + Math.cos(angle) * 0.65D;
            double py = player.getY() + player.getBbHeight() * 0.55D;
            double pz = player.getZ() + Math.sin(angle) * 0.65D;
            mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 0.0D, 0.02D, 0.0D);
        }
    }

    private static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            return;
        }
        if (player.getMainHandItem().getItem() != MekanismModule.MEKA_EDGE.get()) {
            return;
        }
        var target = event.getTarget();
        for (int i = 0; i < 6; i++) {
            double ox = (player.getRandom().nextDouble() - 0.5D) * target.getBbWidth();
            double oy = player.getRandom().nextDouble() * target.getBbHeight();
            double oz = (player.getRandom().nextDouble() - 0.5D) * target.getBbWidth();
            player.level().addParticle(
                    ParticleTypes.ELECTRIC_SPARK,
                    target.getX() + ox,
                    target.getY() + oy,
                    target.getZ() + oz,
                    ox * 0.1D,
                    0.05D,
                    oz * 0.1D
            );
        }
    }
}
