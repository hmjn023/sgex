package hmjn023.sgex.module.compat.curios;

import hmjn023.sgex.SGEX;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client-to-server trigger to fire a stored gear projectile from the equipped Resonance Gauntlet. */
public record LaunchGauntletPayload() implements CustomPacketPayload {
    public static final LaunchGauntletPayload INSTANCE = new LaunchGauntletPayload();
    public static final Type<LaunchGauntletPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "launch_gauntlet")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, LaunchGauntletPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
