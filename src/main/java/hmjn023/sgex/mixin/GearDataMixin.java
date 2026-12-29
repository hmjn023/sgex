package hmjn023.sgex.mixin;

import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.core.EmbossmentTraitData;
import hmjn023.sgex.module.compat.irons.IronsSpellbookModule;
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

@Mixin(value = GearData.class, remap = false)
public abstract class GearDataMixin {
    @Inject(
            method = "getProperties(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Lnet/silentchaos512/gear/core/component/GearPropertiesData;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private static void sgex$appendAdditionalTraits(
            ItemStack stack,
            Player player,
            CallbackInfoReturnable<GearPropertiesData> callback
    ) {
        GearPropertiesData merged = sgex$mergeAdditionalTraits(stack, callback.getReturnValue());
        if (merged != null) {
            callback.setReturnValue(merged);
        }
    }

    private static GearPropertiesData sgex$mergeAdditionalTraits(ItemStack stack, GearPropertiesData original) {
        if (stack.isEmpty() || original == null) {
            return null;
        }
        List<EmbossmentTraitData> embossed = CoreEffectHandlers.embossedTraits(stack);
        boolean revivalSpellbook = IronsSpellbookModule.REVIVAL_SPELLBOOK.isBound()
                && stack.is(IronsSpellbookModule.REVIVAL_SPELLBOOK.get());
        if (embossed.isEmpty() && !revivalSpellbook) {
            return null;
        }

        TraitListPropertyValue existingValue = original.get(GearProperties.TRAITS.get());
        List<TraitInstance> updatedTraits = new ArrayList<>();
        if (existingValue != null) {
            updatedTraits.addAll(existingValue.value());
        }
        for (EmbossmentTraitData added : embossed) {
            boolean merged = false;
            for (int i = 0; i < updatedTraits.size(); i++) {
                TraitInstance existing = updatedTraits.get(i);
                if (existing.getTraitId().equals(added.traitId())) {
                    int sum = (int) Math.min(Integer.MAX_VALUE, (long) existing.getLevel() + added.level());
                    updatedTraits.set(i, TraitInstance.of(DataResource.trait(added.traitId()), sum));
                    merged = true;
                    break;
                }
            }
            if (!merged) {
                updatedTraits.add(TraitInstance.of(DataResource.trait(added.traitId()), added.level()));
            }
        }

        if (revivalSpellbook && updatedTraits.stream().noneMatch(trait ->
                trait.getTraitId().equals(IronsSpellbookModule.OVERCASTING_TRAIT))) {
            updatedTraits.add(TraitInstance.of(DataResource.trait(IronsSpellbookModule.OVERCASTING_TRAIT), 1));
        }

        Map<GearProperty<?, ?>, GearPropertyValue<?>> updatedMap = new HashMap<>(original.properties());
        updatedMap.put(GearProperties.TRAITS.get(), TraitListPropertyValue.from(updatedTraits));
        return new GearPropertiesData(Map.copyOf(updatedMap));
    }
}
