package hmjn023.sgex.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.silentchaos512.gear.util.TraitHelper;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.function.Function;

@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SGEXShaders {
    private static final Logger LOGGER = LoggerFactory.getLogger("sgex");

    @Nullable
    private static ShaderInstance cosmicShader;
    @Nullable
    private static ShaderInstance traceShader;

    private SGEXShaders() {
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(
                            event.getResourceProvider(),
                            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "sgex_cosmic"),
                            DefaultVertexFormat.NEW_ENTITY
                    ),
                    shader -> cosmicShader = shader
            );
        } catch (IOException exception) {
            LOGGER.error("Failed to load sgex_cosmic shader", exception);
        }

        try {
            event.registerShader(
                    new ShaderInstance(
                            event.getResourceProvider(),
                            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "sgex_trace"),
                            DefaultVertexFormat.NEW_ENTITY
                    ),
                    shader -> traceShader = shader
            );
        } catch (IOException exception) {
            LOGGER.error("Failed to load sgex_trace shader", exception);
        }
    }

    @Nullable
    public static ShaderInstance getCosmicShader() {
        return cosmicShader;
    }

    @Nullable
    public static ShaderInstance getTraceShader() {
        return traceShader;
    }

    public static boolean isCosmicReady() {
        return SGEXConfig.USE_SHADER.get() && cosmicShader != null;
    }

    public static boolean isTraceReady() {
        return SGEXConfig.USE_SHADER.get() && traceShader != null;
    }

    public static void updateCosmicUniforms(float time, float yaw, float pitch, float externalScale, float opacity) {
        if (cosmicShader == null) {
            return;
        }
        setUniform(cosmicShader, "Time", time);
        setUniform(cosmicShader, "Yaw", yaw);
        setUniform(cosmicShader, "Pitch", pitch);
        setUniform(cosmicShader, "ExternalScale", externalScale);
        setUniform(cosmicShader, "Opacity", opacity);
    }

    public static void updateCurrentCosmicUniforms(float opacity) {
        Minecraft mc = Minecraft.getInstance();
        float time = mc.level != null ? (mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(true)) : 0.0F;
        float yaw = mc.player != null ? (float) Math.toRadians(mc.player.getYRot()) : 0.0F;
        float pitch = mc.player != null ? (float) Math.toRadians(mc.player.getXRot()) : 0.0F;
        updateCosmicUniforms(time, yaw, pitch, 1.0F, opacity);
    }

    public static void updateTraceUniforms(float time, float scale, int tier) {
        if (traceShader == null) {
            return;
        }
        setUniform(traceShader, "Time", time);
        setUniform(traceShader, "Scale", scale);
        var baseColor = traceShader.getUniform("BaseColor");
        if (baseColor != null) {
            switch (tier) {
                case 2 -> baseColor.set(0.85F, 0.20F, 0.85F, 0.60F); // Wyvern: Magenta
                case 3 -> baseColor.set(1.00F, 0.55F, 0.15F, 0.65F); // Draconic: Orange-Gold
                case 4 -> baseColor.set(0.85F, 0.08F, 0.12F, 0.70F); // Chaotic: Crimson
                default -> baseColor.set(0.55F, 0.25F, 0.95F, 0.55F); // Draconium: Purple
            }
        }
    }

    public static void updateCurrentTraceUniforms(int tier) {
        Minecraft mc = Minecraft.getInstance();
        float time = mc.level != null ? (mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(true)) : 0.0F;
        updateTraceUniforms(time, 1.0F, tier);
    }

    private static void setUniform(ShaderInstance shader, String name, float value) {
        var uniform = shader.getUniform(name);
        if (uniform != null) {
            uniform.set(value);
        }
    }

    public static RenderType cosmicRenderType(ResourceLocation texture) {
        if (!isCosmicReady()) {
            return RenderType.entityTranslucent(texture);
        }
        return RenderTypes.COSMIC.apply(texture);
    }

    public static RenderType traceRenderType(ResourceLocation texture) {
        if (!isTraceReady()) {
            return RenderType.entityTranslucent(texture);
        }
        return RenderTypes.TRACE.apply(texture);
    }

    public static boolean hasCosmicVisual(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (CoreEffectHandlers.effectiveTraitLevel(stack, "omnipotence") > 0
                || CoreEffectHandlers.effectiveTraitLevel(stack, "transcendental") > 0
                || CoreEffectHandlers.effectiveTraitLevel(stack, "cosmic_unbreakable") > 0
                || CoreEffectHandlers.effectiveTraitLevel(stack, "cosmic_luck") > 0) {
            return true;
        }
        return CoreHelper.getInstalledCores(stack).entries().stream()
                .map(core -> core.familyId().getPath())
                .anyMatch(path -> path.equals("celestial") || path.equals("eternity") || path.equals("endestshot"));
    }

    public static int getTraceTier(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        int evolvedLevel = CoreHelper.getInstalledCores(stack).entries().stream()
                .filter(core -> core.familyId().getPath().equals("evolved"))
                .mapToInt(CoreAttachment::level)
                .max()
                .orElse(0);
        if (evolvedLevel > 0) {
            return Math.min(4, evolvedLevel);
        }
        int dragonForce = TraitHelper.getTraits(stack).stream()
                .filter(t -> t.getTraitId().getPath().equals("dragon_force"))
                .mapToInt(t -> t.getLevel())
                .max()
                .orElse(0);
        if (dragonForce > 0) {
            return Math.min(4, dragonForce);
        }
        int soulRending = TraitHelper.getTraits(stack).stream()
                .filter(t -> t.getTraitId().getPath().equals("soul_rending"))
                .mapToInt(t -> t.getLevel())
                .max()
                .orElse(0);
        return Math.min(4, soulRending);
    }

    private static final class RenderTypes extends RenderType {
        private static final Function<ResourceLocation, RenderType> COSMIC = Util.memoize(texture -> create(
                "sgex_cosmic",
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                1536,
                true,
                true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(SGEXShaders::getCosmicShader))
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true)
        ));

        private static final Function<ResourceLocation, RenderType> TRACE = Util.memoize(texture -> create(
                "sgex_trace",
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                1536,
                true,
                true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(SGEXShaders::getTraceShader))
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true)
        ));

        private RenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                            boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
            super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
        }
    }
}
