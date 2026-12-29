package hmjn023.sgex.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.util.MaterialShaderSelector;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.core.component.GearConstructionData;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.gear.PartTypes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Nested rendering context: each shader pass follows the actual Silent Gear part being drawn. */
public final class SGEXItemShaderContext {
    private static final ThreadLocal<Deque<Frame>> FRAMES = ThreadLocal.withInitial(ArrayDeque::new);

    private SGEXItemShaderContext() {}

    public static Scope open(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        FRAMES.get().push(new Frame(pose, buffers, light, overlay));
        return () -> {
            Deque<Frame> frames = FRAMES.get();
            frames.pop();
            if (frames.isEmpty()) FRAMES.remove();
        };
    }

    public static void selectPart(PartInstance part, GearConstructionData construction) {
        Frame frame = current();
        if (frame == null) return;
        PartInstance shown = part;
        if (part != null && part.getType() == PartTypes.MAIN.get()) {
            PartInstance coating = construction.getCoatingOrMainPart();
            if (coating != null) shown = coating;
        }
        frame.visual = MaterialShaderSelector.visualFor(shown);
    }

    public static void queueQuads(List<BakedQuad> quads) {
        Frame frame = current();
        if (frame == null || frame.visual == 0 || quads.isEmpty()) return;
        if (!SGEXConfig.USE_SHADER.get()) return;
        frame.draws.add(new Draw(frame.visual, frame.pose.last().copy(), quads));
    }

    /** Flush after the normal renderer returns, so its retained CUTOUT consumer remains valid. */
    public static void flush() {
        Frame frame = current();
        if (frame == null) return;
        for (int visual = -1; visual <= 4; visual++) {
            if (visual == 0) continue;
            final int chosen = visual;
            if (frame.draws.stream().noneMatch(draw -> draw.visual == chosen)) continue;
            RenderType type = SGEXShaders.itemPass(visual);
            VertexConsumer consumer = frame.buffers.getBuffer(type);
            for (Draw draw : frame.draws) {
                if (draw.visual != visual) continue;
                for (BakedQuad quad : draw.quads) {
                    consumer.putBulkData(draw.pose, quad, 1F, 1F, 1F, 1F, frame.light, frame.overlay);
                }
            }
        }
    }

    private static Frame current() {
        Deque<Frame> frames = FRAMES.get();
        return frames.isEmpty() ? null : frames.peek();
    }

    private static final class Frame {
        final PoseStack pose;
        final MultiBufferSource buffers;
        final int light;
        final int overlay;
        int visual;
        final List<Draw> draws = new ArrayList<>();

        Frame(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            this.pose = pose;
            this.buffers = buffers;
            this.light = light;
            this.overlay = overlay;
        }
    }

    private record Draw(int visual, PoseStack.Pose pose, List<BakedQuad> quads) {}

    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override void close();
    }
}
