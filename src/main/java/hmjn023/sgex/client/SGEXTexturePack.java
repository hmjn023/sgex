package hmjn023.sgex.client;

import com.google.gson.JsonParser;
import hmjn023.sgex.SGEX;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlagSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Low-priority aliases. Only allowlisted textures are visible, never code or data packs. */
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SGEXTexturePack extends AbstractPackResources {
    private static final Logger LOGGER = LoggerFactory.getLogger("sgex");
    private static final PackType CLIENT = PackType.CLIENT_RESOURCES;
    private final Map<ResourceLocation, IoSupplier<InputStream>> resources = new HashMap<>();
    private final ZipFile archive;

    @SubscribeEvent
    public static void register(AddPackFindersEvent event) {
        if (event.getPackType() != CLIENT) return;
        var name = Component.literal("SGEX");
        var location = new PackLocationInfo("sgex_textures", name, PackSource.BUILT_IN, Optional.empty());
        var metadata = new Pack.Metadata(name, PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of(), true);
        event.addRepositorySource(output -> output.accept(new Pack(location, new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(PackLocationInfo info) {
                return new SGEXTexturePack(info);
            }

            @Override
            public PackResources openFull(PackLocationInfo info, Pack.Metadata ignored) {
                return openPrimary(info);
            }
        }, metadata, new PackSelectionConfig(true, Pack.Position.BOTTOM, true))));
    }

    private SGEXTexturePack(PackLocationInfo info) {
        super(info);
        archive = openArchive();
        int matched = 0;
        try (var input = local("texture_aliases.txt");
                var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // SGEX path, TiCEX path, fallback, PNG CRC32, optional animation CRC32.
                String[] row = line.split(" ");
                String target = "textures/" + row[0] + ".png";
                if (archive != null && addExternal(target, row[1], row[3], row[4])) {
                    matched++;
                } else if (row[2].equals("sgex")) {
                    addBundled(target);
                    if (target.startsWith("textures/fluid/")) addBundled(target + ".mcmeta");
                } else if (!row[2].equals("-")) {
                    addVanilla(target, "textures/" + row[2] + ".png");
                    addVanilla(target + ".mcmeta", "textures/" + row[2] + ".png.mcmeta");
                }
            }
        } catch (IOException e) {
            close();
            throw new UncheckedIOException(e);
        }
        LOGGER.info("SGEX texture aliases loaded ({} external PNGs)", matched);
    }

    private static InputStream local(String file) {
        return Objects.requireNonNull(SGEXTexturePack.class.getResourceAsStream("/sgex/" + file), file);
    }

    private static ZipFile openArchive() {
        Path file = FMLPaths.CONFIGDIR.get().resolve("sgex/ticex.jar");
        if (Files.isRegularFile(file)) {
            try {
                return new ZipFile(file.toFile());
            } catch (IOException e) {
                LOGGER.warn("Cannot open {}, using default textures", file, e);
            }
        }
        return null;
    }

    // Serve the PNG and its animation from the same pack so external metadata cannot leak into defaults.
    private void addBundled(String target) {
        resources.put(ResourceLocation.fromNamespaceAndPath(SGEX.MODID, target), () -> local(target));
    }

    private void addVanilla(String target, String source) {
        var stream = Minecraft.getInstance().getVanillaPackResources()
                .getResource(CLIENT, ResourceLocation.withDefaultNamespace(source));
        if (stream != null) resources.put(ResourceLocation.fromNamespaceAndPath(SGEX.MODID, target), stream);
    }

    private boolean addExternal(String target, String source, String imageCrc, String animationCrc) {
        String path = "assets/ticex/textures/" + source + ".png";
        ZipEntry image = archive.getEntry(path);
        if (!matches(image, imageCrc)) return false;
        if (!animationCrc.equals("-")) {
            ZipEntry animation = archive.getEntry(path + ".mcmeta");
            if (!matches(animation, animationCrc)) return false;
            // SGEX includes the last frame omitted from TiCEX 0.7.1's animation.
            resources.put(ResourceLocation.fromNamespaceAndPath(SGEX.MODID, target + ".mcmeta"),
                    target.equals("textures/item/konpaku_core.png")
                            ? () -> konpakuAnimation(animation) : () -> archive.getInputStream(animation));
        }
        resources.put(ResourceLocation.fromNamespaceAndPath(SGEX.MODID, target), () -> archive.getInputStream(image));
        return true;
    }

    private InputStream konpakuAnimation(ZipEntry entry) throws IOException {
        try (var reader = new InputStreamReader(archive.getInputStream(entry), StandardCharsets.UTF_8)) {
            var metadata = JsonParser.parseReader(reader).getAsJsonObject();
            var frames = metadata.getAsJsonObject("animation").getAsJsonArray("frames");
            if (frames.size() == 17) {
                var last = frames.get(16).getAsJsonObject().deepCopy();
                last.addProperty("index", 17);
                frames.add(last);
            }
            return new ByteArrayInputStream(metadata.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    private static boolean matches(ZipEntry entry, String crc) {
        return entry != null && entry.getSize() > 0 && entry.getSize() <= 1048576
                && entry.getCrc() == Long.parseLong(crc, 16);
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... path) {
        return null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
        return type == CLIENT ? resources.get(id) : null;
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        if (type != CLIENT || !namespace.equals(SGEX.MODID)) return;
        String prefix = path.isEmpty() ? "" : path + "/";
        resources.forEach((id, stream) -> {
            if (id.getPath().startsWith(prefix)) output.accept(id, stream);
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == CLIENT ? Set.of(SGEX.MODID) : Set.of();
    }

    @Override
    public void close() {
        if (archive == null) return;
        try {
            archive.close();
        } catch (IOException e) {
            LOGGER.warn("Cannot close TiCEX texture archive", e);
        }
    }
}
