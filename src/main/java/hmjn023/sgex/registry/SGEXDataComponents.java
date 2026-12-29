package hmjn023.sgex.registry;

import hmjn023.sgex.data.InstalledCores;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class SGEXDataComponents {
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<InstalledCores>> CORES =
            SGEXRegistries.DATA_COMPONENTS.registerComponentType(
                    "cores",
                    builder -> builder
                            .persistent(InstalledCores.CODEC)
                            .networkSynchronized(InstalledCores.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> CATALYST_SOURCE =
            SGEXRegistries.DATA_COMPONENTS.registerComponentType(
                    "catalyst_source",
                    builder -> builder.persistent(ItemContainerContents.CODEC)
                            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> RECONSTRUCTION_CATALYST =
            SGEXRegistries.DATA_COMPONENTS.registerComponentType(
                    "reconstruction_catalyst",
                    builder -> builder.persistent(ItemContainerContents.CODEC)
                            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> PSI_SENSOR =
            SGEXRegistries.DATA_COMPONENTS.registerComponentType(
                    "psi_sensor",
                    builder -> builder.persistent(ItemContainerContents.CODEC)
                            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> SLASHBLADE_FULL_INHERIT =
            SGEXRegistries.DATA_COMPONENTS.registerComponentType(
                    "slashblade_full_inherit",
                    builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL)
            );

    private SGEXDataComponents() {
    }

    public static void register() {
        // Loads this class so the deferred component is registered with the central registry.
    }
}
