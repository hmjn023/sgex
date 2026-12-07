package hmjn023.sgex.core;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.silentchaos512.gear.gear.part.PartInstance;

import java.util.Collection;
import java.util.Optional;

/** Stores only a selected trait identity and level, never source-part stats. */
public record EmbossmentTraitData(ResourceLocation traitId, int level) {
    private static final String DATA_KEY = "sgex_embossment";

    public EmbossmentTraitData {
        if (traitId == null || level < 1) {
            throw new IllegalArgumentException("Embossment data requires a trait and a positive level");
        }
    }

    public static Optional<EmbossmentTraitData> extract(ItemStack partStack, ResourceLocation selectedTrait) {
        if (partStack.isEmpty()) {
            return Optional.empty();
        }
        PartInstance part = PartInstance.from(partStack);
        if (part == null || !part.isValid()) {
            return Optional.empty();
        }

        Collection<net.silentchaos512.gear.api.traits.TraitInstance> traits = part.getMaterials().stream()
                .flatMap(material -> material.getTraits(part.getKey()).stream())
                .toList();
        return traits.stream()
                .filter(net.silentchaos512.gear.api.traits.TraitInstance::isValid)
                .filter(trait -> selectedTrait == null || selectedTrait.equals(trait.getTraitId()))
                .findFirst()
                .map(trait -> new EmbossmentTraitData(trait.getTraitId(), trait.getLevel()));
    }

    public void writeTo(ItemStack embossmentCore) {
        CompoundTag root = new CompoundTag();
        CompoundTag payload = new CompoundTag();
        payload.putString("trait", traitId.toString());
        payload.putInt("level", level);
        root.put(DATA_KEY, payload);
        embossmentCore.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    public static Optional<EmbossmentTraitData> read(ItemStack embossmentCore) {
        CustomData customData = embossmentCore.get(DataComponents.CUSTOM_DATA);
        return customData == null ? Optional.empty() : read(customData.copyTag());
    }

    public static Optional<EmbossmentTraitData> read(net.minecraft.core.component.DataComponentPatch patch) {
        return patch.get(DataComponents.CUSTOM_DATA).flatMap(data -> read(data.copyTag()));
    }

    private static Optional<EmbossmentTraitData> read(CompoundTag root) {
        if (!root.contains(DATA_KEY, CompoundTag.TAG_COMPOUND)) {
            return Optional.empty();
        }
        CompoundTag payload = root.getCompound(DATA_KEY);
        ResourceLocation traitId = ResourceLocation.tryParse(payload.getString("trait"));
        int level = payload.getInt("level");
        if (traitId == null || level < 1) {
            return Optional.empty();
        }
        return Optional.of(new EmbossmentTraitData(traitId, level));
    }
}
