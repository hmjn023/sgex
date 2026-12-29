package hmjn023.sgex.core;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.silentchaos512.gear.api.traits.TraitInstance;
import net.silentchaos512.gear.gear.part.PartInstance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A trait extracted from a part; the core stores all traits without copying the part's stats. */
public record EmbossmentTraitData(ResourceLocation traitId, int level) {
    private static final String DATA_KEY = "sgex_embossment";
    private static final String TRAITS_KEY = "traits";

    public EmbossmentTraitData {
        if (traitId == null || level < 1) {
            throw new IllegalArgumentException("Embossment data requires a trait and a positive level");
        }
    }

    /** Returns every trait contributed by all materials in this particular kind of part. */
    public static List<EmbossmentTraitData> extractAll(ItemStack partStack) {
        if (partStack.isEmpty()) {
            return List.of();
        }
        PartInstance part = PartInstance.from(partStack);
        if (part == null || !part.isValid()) {
            return List.of();
        }
        return part.getMaterials().stream()
                .flatMap(material -> material.getTraits(part.getKey()).stream())
                .filter(TraitInstance::isValid)
                .filter(trait -> trait.getLevel() > 0)
                .map(trait -> new EmbossmentTraitData(trait.getTraitId(), trait.getLevel()))
                .toList();
    }

    /** Compatibility accessor for callers that select a single trait. */
    public static Optional<EmbossmentTraitData> extract(ItemStack partStack, ResourceLocation selectedTrait) {
        return extractAll(partStack).stream()
                .filter(trait -> selectedTrait == null || selectedTrait.equals(trait.traitId()))
                .findFirst();
    }

    public void writeTo(ItemStack embossmentCore) {
        writeAllTo(embossmentCore, List.of(this));
    }

    public static void writeAllTo(ItemStack embossmentCore, List<EmbossmentTraitData> traits) {
        if (traits.isEmpty()) {
            throw new IllegalArgumentException("Embossment requires at least one trait");
        }
        CustomData original = embossmentCore.get(DataComponents.CUSTOM_DATA);
        CompoundTag root = original == null ? new CompoundTag() : original.copyTag();
        CompoundTag payload = new CompoundTag();
        ListTag list = new ListTag();
        for (EmbossmentTraitData trait : traits) {
            CompoundTag entry = new CompoundTag();
            entry.putString("trait", trait.traitId().toString());
            entry.putInt("level", trait.level());
            list.add(entry);
        }
        payload.put(TRAITS_KEY, list);
        // Keep the old fields readable by older versions for the first trait.
        payload.putString("trait", traits.getFirst().traitId().toString());
        payload.putInt("level", traits.getFirst().level());
        root.put(DATA_KEY, payload);
        embossmentCore.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    public static Optional<EmbossmentTraitData> read(ItemStack embossmentCore) {
        return readAll(embossmentCore).stream().findFirst();
    }

    public static Optional<EmbossmentTraitData> read(DataComponentPatch patch) {
        return readAll(patch).stream().findFirst();
    }

    public static List<EmbossmentTraitData> readAll(ItemStack embossmentCore) {
        CustomData data = embossmentCore.get(DataComponents.CUSTOM_DATA);
        return data == null ? List.of() : readAll(data.copyTag());
    }

    public static List<EmbossmentTraitData> readAll(DataComponentPatch patch) {
        return patch.get(DataComponents.CUSTOM_DATA).map(data -> readAll(data.copyTag())).orElseGet(List::of);
    }

    private static List<EmbossmentTraitData> readAll(CompoundTag root) {
        if (!root.contains(DATA_KEY, Tag.TAG_COMPOUND)) {
            return List.of();
        }
        CompoundTag payload = root.getCompound(DATA_KEY);
        if (payload.contains(TRAITS_KEY, Tag.TAG_LIST)) {
            ListTag entries = payload.getList(TRAITS_KEY, Tag.TAG_COMPOUND);
            List<EmbossmentTraitData> result = new ArrayList<>();
            for (int i = 0; i < entries.size(); i++) {
                parseEntry(entries.getCompound(i)).ifPresent(result::add);
            }
            return List.copyOf(result);
        }
        // Existing cores stored a single trait directly in the payload.
        return parseEntry(payload).map(List::of).orElseGet(List::of);
    }

    private static Optional<EmbossmentTraitData> parseEntry(CompoundTag entry) {
        ResourceLocation trait = ResourceLocation.tryParse(entry.getString("trait"));
        int level = entry.getInt("level");
        return trait == null || level < 1 ? Optional.empty() : Optional.of(new EmbossmentTraitData(trait, level));
    }
}
