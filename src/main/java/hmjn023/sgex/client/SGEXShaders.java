package hmjn023.sgex.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import net.silentchaos512.gear.util.TraitHelper;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SGEXShaders {
    private static final float[] STAR_UVS = new float[40];
    private static boolean starsReady;

    @Nullable
    private static ShaderInstance cosmicShader;
    @Nullable
    private static ShaderInstance traceShader;

    private SGEXShaders() {
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        cosmicShader = null;
        traceShader = null;
        ExternalGearShader.register(event, "cosmic", "avaritia:cosmic", shader -> cosmicShader = shader);
        ExternalGearShader.register(event, "trace", "draconicevolution:tools/tool_trace",
                shader -> traceShader = shader);
    }

    @SubscribeEvent
    public static void onAtlasStitched(TextureAtlasStitchedEvent event) {
        var atlas = event.getAtlas();
        if (!atlas.location().equals(InventoryMenu.BLOCK_ATLAS)) return;
        starsReady = false;
        for (int i = 0; i < 10; i++) {
            var id = ResourceLocation.fromNamespaceAndPath("avaritia", "misc/cosmic/cosmic_" + i);
            TextureAtlasSprite sprite = atlas.getTextures().get(id);
            if (sprite == null) return;
            STAR_UVS[4 * i] = sprite.getU0();
            STAR_UVS[4 * i + 1] = sprite.getV0();
            STAR_UVS[4 * i + 2] = sprite.getU1();
            STAR_UVS[4 * i + 3] = sprite.getV1();
        }
        starsReady = true;
    }

    public static boolean isCosmicReady() {
        return SGEXConfig.USE_SHADER.get() && starsReady && cosmicShader != null;
    }

    public static boolean isTraceReady() {
        return SGEXConfig.USE_SHADER.get() && traceShader != null;
    }

    private static ShaderInstance cosmic(float opacity) {
        Minecraft mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera();
        cosmicShader.safeGetUniform("time").set(time(mc));
        cosmicShader.safeGetUniform("yaw").set((float) Math.toRadians(camera.getYRot()));
        cosmicShader.safeGetUniform("pitch").set((float) Math.toRadians(camera.getXRot()));
        cosmicShader.safeGetUniform("externalScale").set(1.0F);
        cosmicShader.safeGetUniform("opacity").set(opacity);
        cosmicShader.safeGetUniform("cosmicuvs").set(STAR_UVS);
        return cosmicShader;
    }

    private static float time(Minecraft mc) {
        return mc.level == null ? 0.0F : mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(true);
    }

    private static ShaderInstance trace(int tier) {
        traceShader.safeGetUniform("Time").set(time(Minecraft.getInstance()));
        var baseColor = traceShader.getUniform("BaseColor");
        if (baseColor != null) {
            switch (tier) {
                case 2 -> baseColor.set(0.85F, 0.20F, 0.85F, 0.60F); // Wyvern: Magenta
                case 3 -> baseColor.set(1.00F, 0.55F, 0.15F, 0.65F); // Draconic: Orange-Gold
                case 4 -> baseColor.set(0.85F, 0.08F, 0.12F, 0.70F); // Chaotic: Crimson
                default -> baseColor.set(0.55F, 0.25F, 0.95F, 0.55F); // Draconium: Purple
            }
        }
        return traceShader;
    }

    public static RenderType itemPass(int visual) {
        return ready(visual) ? RenderTypes.PASSES.apply(new Pass(visual, Target.ITEM)) : RenderType.glint();
    }

    public static boolean ready(int visual) {
        return visual < 0 ? isCosmicReady() : isTraceReady();
    }

    public static VertexConsumer armorPass(MultiBufferSource buffers, int visual, boolean leggings) {
        var consumer = buffers.getBuffer(RenderTypes.PASSES.apply(new Pass(visual, Target.ARMOR)));
        if (visual > 0) return consumer;
        String mask = leggings ? "models/armor/iron_layer_2" : "models/armor/iron_layer_1";
        return sprite(ResourceLocation.withDefaultNamespace(mask)).wrap(consumer);
    }

    public static VertexConsumer wingPass(MultiBufferSource buffers) {
        return sprite(ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "entity/celestial_wings"))
                .wrap(buffers.getBuffer(RenderTypes.PASSES.apply(new Pass(-1, Target.WINGS))));
    }

    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    private enum Target {
        ITEM(0.85F), ARMOR(0.45F), WINGS(0.92F);

        final float opacity;

        Target(float opacity) {
            this.opacity = opacity;
        }
    }

    private record Pass(int visual, Target target) {}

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
        // Gear passes use the base geometry's depth as a mask. DE's fragment shader has no texture sampler.
        private static final Function<Pass, RenderType> PASSES = Util.memoize(pass -> create(
                "sgex_external_" + pass.visual(), DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> pass.visual() < 0
                                ? cosmic(pass.target().opacity) : trace(pass.visual())))
                        .setTextureState(new TextureStateShard(InventoryMenu.BLOCK_ATLAS, false, false))
                        // Equal-depth overlays must use the same view offset as armorCutoutNoCull.
                        .setLayeringState(pass.target() == Target.ARMOR ? VIEW_OFFSET_Z_LAYERING : NO_LAYERING)
                        .setDepthTestState(pass.target() == Target.WINGS ? LEQUAL_DEPTH_TEST : EQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(false)));

        private RenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                            boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
            super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
        }
    }
}
