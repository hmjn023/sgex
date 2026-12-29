package hmjn023.sgex.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import hmjn023.sgex.registry.SGEXDataComponents;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record CoreAttachment(
        ResourceLocation coreId,
        ResourceLocation familyId,
        int level,
        boolean removable,
        boolean recoverable,
        boolean allowOverwrite,
        DataComponentPatch recoveryPayload
) {
    private static final int REMOVABLE_FLAG = 1;
    private static final int RECOVERABLE_FLAG = 1 << 1;
    private static final int ALLOW_OVERWRITE_FLAG = 1 << 2;

    private static final Codec<CoreAttachment> UNVALIDATED_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("core_id").forGetter(CoreAttachment::coreId),
            ResourceLocation.CODEC.fieldOf("family_id").forGetter(CoreAttachment::familyId),
            Codec.INT.fieldOf("level").forGetter(CoreAttachment::level),
            Codec.BOOL.optionalFieldOf("removable", true).forGetter(CoreAttachment::removable),
            Codec.BOOL.optionalFieldOf("recoverable", true).forGetter(CoreAttachment::recoverable),
            Codec.BOOL.optionalFieldOf("allow_overwrite", false).forGetter(CoreAttachment::allowOverwrite),
            DataComponentPatch.CODEC.optionalFieldOf("recovery_payload", DataComponentPatch.EMPTY)
                    .forGetter(CoreAttachment::recoveryPayload)
    ).apply(instance, CoreAttachment::new));

    public static final Codec<CoreAttachment> CODEC = UNVALIDATED_CODEC.validate(CoreAttachment::validate);

    public static final StreamCodec<RegistryFriendlyByteBuf, CoreAttachment> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC,
            CoreAttachment::coreId,
            ResourceLocation.STREAM_CODEC,
            CoreAttachment::familyId,
            ByteBufCodecs.VAR_INT,
            CoreAttachment::level,
            ByteBufCodecs.VAR_INT,
            CoreAttachment::flags,
            DataComponentPatch.STREAM_CODEC,
            CoreAttachment::recoveryPayload,
            CoreAttachment::fromFlags
    );

    public CoreAttachment {
        recoveryPayload = sanitize(recoveryPayload);
    }

    private DataResult<CoreAttachment> validate() {
        if (coreId == null || familyId == null) {
            return DataResult.error(() -> "Core and family IDs must be present");
        }
        if (level < 1) {
            return DataResult.error(() -> "Core level must be positive");
        }
        return DataResult.success(this);
    }

    private static final ResourceLocation OLD_SPELLBOOK_CORE = ResourceLocation.parse("sgex:catalyst_irons_spellbook");
    private static final ResourceLocation OLD_OVERCASTING = ResourceLocation.parse("sgex:overcasting");

    /** Old saves keep the source book here until the gear is salvaged. It grants no upgrade. */
    public boolean isRetiredOvercasting() {
        return OLD_SPELLBOOK_CORE.equals(coreId) && OLD_OVERCASTING.equals(familyId);
    }

    public boolean isValid() {
        return validate().result().isPresent();
    }

    private int flags() {
        int flags = 0;
        if (removable) {
            flags |= REMOVABLE_FLAG;
        }
        if (recoverable) {
            flags |= RECOVERABLE_FLAG;
        }
        if (allowOverwrite) {
            flags |= ALLOW_OVERWRITE_FLAG;
        }
        return flags;
    }

    private static CoreAttachment fromFlags(
            ResourceLocation coreId,
            ResourceLocation familyId,
            int level,
            int flags,
            DataComponentPatch recoveryPayload
    ) {
        CoreAttachment attachment = new CoreAttachment(
                coreId,
                familyId,
                level,
                (flags & REMOVABLE_FLAG) != 0,
                (flags & RECOVERABLE_FLAG) != 0,
                (flags & ALLOW_OVERWRITE_FLAG) != 0,
                recoveryPayload
        );
        return attachment.validate().result().orElseThrow(() -> new DecoderException(
                "Invalid Core attachment in network data"
        ));
    }

    private static DataComponentPatch sanitize(DataComponentPatch patch) {
        if (patch == null) {
            return DataComponentPatch.EMPTY;
        }
        DataComponentType<?> coresComponent = SGEXDataComponents.CORES.get();
        return patch.forget(type -> type == coresComponent);
    }
}
