package hmjn023.sgex.module.compat.curios;

import com.mojang.serialization.Codec;
import hmjn023.sgex.SGEX;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sparse slot indices avoid allocating an enormous list for high trait levels. */
public final class GauntletDataComponents {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SGEX.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Map<String, ItemStack>>> SLOTS =
            COMPONENTS.registerComponentType("gauntlet_slots", builder -> builder
                    .persistent(Codec.unboundedMap(Codec.STRING, ItemStack.CODEC))
                    .networkSynchronized(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ItemStack.STREAM_CODEC)));

    private GauntletDataComponents() {
    }

    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
    }
}
