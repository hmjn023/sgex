package hmjn023.sgex.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record InstalledCores(List<CoreAttachment> entries) {
    public static final InstalledCores EMPTY = new InstalledCores(List.of());

    private static final Codec<InstalledCores> UNVALIDATED_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CoreAttachment.CODEC.listOf().fieldOf("entries").forGetter(InstalledCores::entries)
    ).apply(instance, InstalledCores::new));

    public static final Codec<InstalledCores> CODEC = UNVALIDATED_CODEC.validate(InstalledCores::validate);
    public static final StreamCodec<RegistryFriendlyByteBuf, InstalledCores> STREAM_CODEC =
            CoreAttachment.STREAM_CODEC.apply(ByteBufCodecs.list())
                    .map(InstalledCores::decodeValidated, InstalledCores::entriesForEncoding);

    public InstalledCores {
        entries = List.copyOf(entries);
    }

    private DataResult<InstalledCores> validate() {
        if (entries.stream().anyMatch(core -> !core.isValid())) {
            return DataResult.error(() -> "Installed cores contain an invalid Core entry");
        }
        long distinctFamilies = entries.stream().map(CoreAttachment::familyId).distinct().count();
        if (distinctFamilies != entries.size()) {
            return DataResult.error(() -> "Only one Core from each family may be installed");
        }
        return DataResult.success(this);
    }

    public boolean isValid() {
        return validate().result().isPresent();
    }

    private static InstalledCores decodeValidated(List<CoreAttachment> entries) {
        InstalledCores installed = new InstalledCores(entries);
        if (installed.validate().result().isEmpty()) {
            throw new DecoderException("Invalid or duplicate installed Core entries");
        }
        return installed;
    }

    private static List<CoreAttachment> entriesForEncoding(InstalledCores installed) {
        if (installed.validate().result().isEmpty()) {
            throw new DecoderException("Cannot encode invalid installed Core entries");
        }
        return installed.entries();
    }

    public List<CoreAttachment> activeEntries() {
        if (entries.stream().noneMatch(CoreAttachment::isRetiredOvercasting)) return entries;
        return entries.stream().filter(core -> !core.isRetiredOvercasting()).toList();
    }

    public boolean containsFamily(ResourceLocation familyId) {
        return activeEntries().stream().anyMatch(entry -> entry.familyId().equals(familyId));
    }

    public Optional<InstalledCores> with(CoreAttachment attachment, CoreInstallMode mode) {
        if (validate().result().isEmpty() || !attachment.isValid()) {
            return Optional.empty();
        }
        List<CoreAttachment> updated = new ArrayList<>(entries);
        for (int index = 0; index < updated.size(); index++) {
            CoreAttachment installed = updated.get(index);
            if (installed.familyId().equals(attachment.familyId())) {
                if (attachment.level() == installed.level()
                        && mode == CoreInstallMode.ALLOW_SAME_LEVEL_OVERWRITE
                        && attachment.allowOverwrite()) {
                    updated.set(index, attachment);
                    return Optional.of(new InstalledCores(updated));
                }
                if (mode != CoreInstallMode.PROGRESSION || installed.level() + 1 != attachment.level()) {
                    return Optional.empty();
                }
                updated.set(index, attachment);
                return Optional.of(new InstalledCores(updated));
            }
        }
        if (attachment.level() != 1 || mode != CoreInstallMode.PROGRESSION) {
            return Optional.empty();
        }
        updated.add(attachment);
        return Optional.of(new InstalledCores(updated));
    }

    public List<CoreAttachment> withoutRecoverableCores() {
        return entries.stream().filter(core -> !core.recoverable()).toList();
    }

    public Optional<InstalledCores> withoutFamily(ResourceLocation familyId) {
        List<CoreAttachment> updated = entries.stream()
                .filter(entry -> !entry.familyId().equals(familyId))
                .toList();
        return updated.size() == entries.size() ? Optional.empty() : Optional.of(new InstalledCores(updated));
    }
}
