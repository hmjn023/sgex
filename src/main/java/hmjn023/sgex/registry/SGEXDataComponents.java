package hmjn023.sgex.registry;

import hmjn023.sgex.data.InstalledCores;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class SGEXDataComponents {
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<InstalledCores>> CORES =
            SGEXRegistries.DATA_COMPONENTS.registerComponentType(
                    "cores",
                    builder -> builder
                            .persistent(InstalledCores.CODEC)
                            .networkSynchronized(InstalledCores.STREAM_CODEC)
            );

    private SGEXDataComponents() {
    }

    public static void register() {
        // Loads this class so the deferred component is registered with the central registry.
    }
}
