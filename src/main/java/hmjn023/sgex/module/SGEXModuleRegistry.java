package hmjn023.sgex.module;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class SGEXModuleRegistry {
    private static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger(SGEX.MODID);
    private static final Map<String, ModuleSpec> MODULES = new LinkedHashMap<>();

    private SGEXModuleRegistry() {
    }

    public static void register(ModuleSpec spec) {
        if (MODULES.putIfAbsent(spec.id(), spec) != null) {
            throw new IllegalStateException("A SGEX module is already registered with ID " + spec.id());
        }
    }

    public static void register(String modId, String moduleClassName) {
        register(new ModuleSpec(modId, Set.of(modId), null, moduleClassName));
    }

    public static void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        MODULES.values().forEach(spec -> initialize(spec, modEventBus, neoForgeEventBus));
    }

    public static boolean isModuleEnabled(String moduleId) {
        if (!SGEXConfig.COMMON_SPEC.isLoaded()) {
            return true;
        }
        return !SGEXConfig.DISABLED_MODULES.get().contains(moduleId);
    }

    private static void initialize(ModuleSpec spec, IEventBus modEventBus, IEventBus neoForgeEventBus) {
        if (!isModuleEnabled(spec.id())) {
            LOGGER.info("Skipping disabled SGEX module {}", spec.id());
            return;
        }
        if (spec.dist() != null && spec.dist() != FMLEnvironment.dist) {
            return;
        }
        if (!Boolean.getBoolean("sgex.forceLoadAllModules")
                && !spec.requiredMods().stream().allMatch(ModList.get()::isLoaded)) {
            return;
        }

        try {
            Class<?> moduleClass = Class.forName(
                    spec.moduleClassName(),
                    true,
                    SGEXModuleRegistry.class.getClassLoader()
            );
            SGEXModule module = (SGEXModule) moduleClass.getDeclaredConstructor().newInstance();
            module.initialize(modEventBus, neoForgeEventBus);
            if (FMLEnvironment.dist == Dist.CLIENT) {
                module.initializeClient(modEventBus);
            }
            LOGGER.info("Initialized optional SGEX module {}", spec.id());
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.error("Could not initialize optional SGEX module {}", spec.id(), exception);
        }
    }

    public record ModuleSpec(String id, Set<String> requiredMods, Dist dist, String moduleClassName) {
        public ModuleSpec {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Module ID must not be blank");
            }
            requiredMods = Set.copyOf(requiredMods);
            if (moduleClassName == null || moduleClassName.isBlank()) {
                throw new IllegalArgumentException("Module class name must not be blank");
            }
        }
    }
}
