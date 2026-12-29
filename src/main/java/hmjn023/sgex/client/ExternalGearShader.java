package hmjn023.sgex.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import hmjn023.sgex.SGEX;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.util.GsonHelper;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** Give each SGEX pass its own program and uniforms, borrowing only the active resource pack's stages. */
final class ExternalGearShader {
    private static final Logger LOGGER = LoggerFactory.getLogger("sgex");

    private ExternalGearShader() {}

    static void register(RegisterShadersEvent event, String name, String source, Consumer<ShaderInstance> ready) {
        ResourceProvider provider = event.getResourceProvider();
        ResourceLocation local = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, name);
        ResourceLocation external = ResourceLocation.parse(source);
        var descriptor = provider.getResource(file(external, ".json"));
        if (descriptor.isEmpty()) return;

        try {
            ResourceProvider view = isolatedView(provider, descriptor.get(), local);
            ShaderInstance shader = new ShaderInstance(view, local, DefaultVertexFormat.NEW_ENTITY);
            if (!compatible(shader, name)) {
                shader.close();
                LOGGER.warn("Unexpected uniforms in {}, using vanilla glint", source);
                return;
            }
            event.registerShader(shader, instance -> {
                ready.accept(instance);
                LOGGER.info("SGEX loaded external shader {}", source);
            });
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Cannot load {}, using vanilla glint", source, e);
        }
    }

    private static boolean compatible(ShaderInstance shader, String name) {
        if (name.equals("cosmic")) {
            var uv = shader.getUniform("cosmicuvs");
            return uv != null && uv.getCount() == 40 && shader.getUniform("opacity") != null
                    && shader.getUniform("externalScale") != null && shader.getUniform("time") != null
                    && shader.getUniform("pitch") != null && shader.getUniform("yaw") != null;
        }
        var color = shader.getUniform("BaseColor");
        return color != null && color.getCount() == 4 && shader.getUniform("Time") != null;
    }

    private static ResourceProvider isolatedView(ResourceProvider provider, Resource descriptor,
                                                  ResourceLocation local) throws IOException {
        JsonObject json;
        try (var reader = descriptor.openAsReader()) {
            json = GsonHelper.parse(reader);
        }
        // Program caches are keyed by stage name. Never close the owning mod's program on reload.
        var stages = Map.of(
                file(local, ".vsh"), file(ResourceLocation.parse(json.get("vertex").getAsString()), ".vsh"),
                file(local, ".fsh"), file(ResourceLocation.parse(json.get("fragment").getAsString()), ".fsh"));
        json.addProperty("vertex", local.toString());
        json.addProperty("fragment", local.toString());
        // DE uses GLSL vector names. Vanilla infers the vector length from the count field.
        for (var entry : json.getAsJsonArray("uniforms")) {
            var uniform = entry.getAsJsonObject();
            switch (uniform.get("type").getAsString()) {
                case "vec3", "vec4" -> uniform.addProperty("type", "float");
                case "i_vec2" -> uniform.addProperty("type", "int");
            }
        }
        byte[] config = json.toString().getBytes(StandardCharsets.UTF_8);
        ResourceLocation key = file(local, ".json");
        Resource adapted = new Resource(descriptor.source(), () -> new ByteArrayInputStream(config));
        return id -> id.equals(key) ? Optional.of(adapted) : provider.getResource(stages.getOrDefault(id, id));
    }

    private static ResourceLocation file(ResourceLocation id, String extension) {
        return id.withPath("shaders/core/" + id.getPath() + extension);
    }
}
