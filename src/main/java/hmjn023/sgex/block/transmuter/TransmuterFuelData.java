package hmjn023.sgex.block.transmuter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import hmjn023.sgex.SGEX;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/** Datapack-defined fluid fuel, in millibuckets and four-tick processing cycles. */
public record TransmuterFuelData(int amount, int duration, int temperature, int rate) {
    public static final Codec<TransmuterFuelData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("amount").forGetter(TransmuterFuelData::amount),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("duration").forGetter(TransmuterFuelData::duration),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("temperature", 0).forGetter(TransmuterFuelData::temperature),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("rate", 0).forGetter(TransmuterFuelData::rate)
    ).apply(instance, TransmuterFuelData::new));
    public static final DataMapType<Fluid, TransmuterFuelData> TYPE = DataMapType.builder(
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "transmuter_fuel"), Registries.FLUID, CODEC
    ).build();

    @EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void register(RegisterDataMapTypesEvent event) {
            event.register(TYPE);
        }
    }
}
