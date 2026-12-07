package hmjn023.sgex.mixin;

import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.core.EmbossmentTraitData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.property.GearProperty;
import net.silentchaos512.gear.api.property.GearPropertyValue;
import net.silentchaos512.gear.api.property.TraitListPropertyValue;
import net.silentchaos512.gear.api.traits.TraitInstance;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.core.component.GearPropertiesData;
import net.silentchaos512.gear.setup.gear.GearProperties;
import net.silentchaos512.gear.util.GearData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Mixin(value = GearData.class, remap = false)
public abstract class GearDataMixin {
    @Inject(
            method = "getProperties(Lnet/minecraft/world/item/ItemStack;)Lnet/silentchaos512/gear/core/component/GearPropertiesData;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private static void sgex$appendEmbossedTrait(
            ItemStack stack,
            CallbackInfoReturnable<GearPropertiesData> callback
    ) {
        GearPropertiesData merged = sgex$mergeEmbossedTrait(stack, callback.getReturnValue());
        if (merged != null) {
            callback.setReturnValue(merged);
        }
    }

    @Inject(
            method = "getProperties(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Lnet/silentchaos512/gear/core/component/GearPropertiesData;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private static void sgex$appendEmbossedTraitWithPlayer(
            ItemStack stack,
            Player player,
            CallbackInfoReturnable<GearPropertiesData> callback
    ) {
        GearPropertiesData merged = sgex$mergeEmbossedTrait(stack, callback.getReturnValue());
        if (merged != null) {
            callback.setReturnValue(merged);
        }
    }

    private static GearPropertiesData sgex$mergeEmbossedTrait(ItemStack stack, GearPropertiesData original) {
        if (stack.isEmpty() || original == null) {
            return null;
        }
        Optional<EmbossmentTraitData> embossedOpt = CoreEffectHandlers.embossedTrait(stack);
        if (embossedOpt.isEmpty()) {
            return null;
        }
        EmbossmentTraitData embossed = embossedOpt.orElseThrow();

        TraitListPropertyValue existingValue = original.get(GearProperties.TRAITS.get());
        List<TraitInstance> updatedTraits = new ArrayList<>();
        boolean replaced = false;
        if (existingValue != null) {
            for (TraitInstance trait : existingValue.value()) {
                if (trait.getTraitId().equals(embossed.traitId())) {
                    int mergedLevel = Math.max(trait.getLevel(), embossed.level());
                    updatedTraits.add(TraitInstance.of(DataResource.trait(embossed.traitId()), mergedLevel));
                    replaced = true;
                } else {
                    updatedTraits.add(trait);
                }
            }
        }
        if (!replaced) {
            updatedTraits.add(TraitInstance.of(DataResource.trait(embossed.traitId()), embossed.level()));
        }

        Map<GearProperty<?, ?>, GearPropertyValue<?>> updatedMap = new HashMap<>(original.properties());
        updatedMap.put(GearProperties.TRAITS.get(), TraitListPropertyValue.from(updatedTraits));
        return new GearPropertiesData(Map.copyOf(updatedMap));
    }
}
