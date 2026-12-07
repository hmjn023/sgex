package hmjn023.sgex.module.compat.mekanism;

import hmjn023.sgex.SGEX;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.network.codec.ByteBufCodecs;

import java.util.List;

/** Shared, optional integration payloads. Items remain usable when their source mod is absent. */
public final class GroupACompatDataComponents {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SGEX.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENERGY =
            COMPONENTS.registerComponentType(
                    "compat_energy",
                    builder -> builder.persistent(com.mojang.serialization.Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<ItemStack>>> GAUNTLET_INVENTORY =
            COMPONENTS.registerComponentType(
                    "gauntlet_inventory",
                    builder -> builder.persistent(ItemStack.CODEC.listOf())
                            .networkSynchronized(ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()))
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> MEKANISM_MODULES =
            COMPONENTS.registerComponentType(
                    "mekanism_modules",
                    builder -> builder.persistent(com.mojang.serialization.Codec.STRING.listOf())
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()))
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MEKA_MODE =
            COMPONENTS.registerComponentType(
                    "meka_mode",
                    builder -> builder.persistent(com.mojang.serialization.Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
            );

    private static boolean registered;

    private GroupACompatDataComponents() {
    }

    public static synchronized void register(IEventBus modEventBus) {
        if (!registered) {
            COMPONENTS.register(modEventBus);
            registered = true;
        }
    }
}
