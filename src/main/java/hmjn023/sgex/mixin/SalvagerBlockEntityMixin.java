package hmjn023.sgex.mixin;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.recipe.ReconstructionPayload;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.silentchaos512.gear.block.SgContainerBlockEntity;
import net.silentchaos512.gear.block.salvager.SalvagerBlockEntity;
import net.silentchaos512.gear.crafting.recipe.salvage.SalvagingRecipe;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.util.GearData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

@Mixin(value = SalvagerBlockEntity.class, remap = false)
public abstract class SalvagerBlockEntityMixin extends SgContainerBlockEntity {
    @Shadow(remap = false)
    @Final
    private static int[] SLOTS_OUTPUT;

    private SalvagerBlockEntityMixin() {
        super(null, null, null, 0);
    }

    @Inject(method = "getSalvagedPartsWithChance", at = @At("RETURN"), cancellable = true, remap = false)
    private void sgex$includeRecoverableCoresAndCatalysts(
            SalvagingRecipe recipe,
            ItemStack gearStack,
            CallbackInfoReturnable<Collection<ItemStack>> callback
    ) {
        InstalledCores installed = CoreHelper.getInstalledCores(gearStack);
        if (!installed.isValid()) {
            callback.setReturnValue(List.of(oneItem(gearStack)));
            return;
        }

        // Plan core recovery before collecting a separately retained reconstruction
        // catalyst, so Mekanic state is owned by exactly one of the returned items.
        ItemStack sanitizedGear = gearStack;
        if (!installed.entries().isEmpty()) {
            var preview = CoreHelper.prepareCoresForSalvager(gearStack);
            if (preview.isEmpty()) {
                callback.setReturnValue(List.of(oneItem(gearStack)));
                return;
            }
            sanitizedGear = preview.orElseThrow().sanitizedGear();
        }
        List<ItemStack> results = new ArrayList<>(callback.getReturnValue());
        boolean hasCatalysts = sgex$preserveCatalystParts(sanitizedGear, results);

        if (installed.entries().isEmpty()) {
            if (hasCatalysts) {
                SalvagerBlockEntity salvager = (SalvagerBlockEntity) (Object) this;
                long freeSlots = Arrays.stream(SLOTS_OUTPUT).filter(slot -> salvager.getItem(slot).isEmpty()).count();
                if (results.size() > freeSlots) {
                    callback.setReturnValue(List.of(oneItem(gearStack)));
                    return;
                }
                callback.setReturnValue(List.copyOf(results));
            }
            return;
        }

        var recoveryPlan = CoreHelper.prepareCoresForSalvager(gearStack);
        if (recoveryPlan.isEmpty()) {
            callback.setReturnValue(List.of(oneItem(gearStack)));
            return;
        }

        results.addAll(recoveryPlan.orElseThrow().recoveredCores());
        SalvagerBlockEntity salvager = (SalvagerBlockEntity) (Object) this;
        long freeSlots = Arrays.stream(SLOTS_OUTPUT).filter(slot -> salvager.getItem(slot).isEmpty()).count();
        if (results.size() > freeSlots) {
            callback.setReturnValue(List.of(oneItem(gearStack)));
            return;
        }

        if (CoreHelper.takeCoresForSalvager(gearStack).isEmpty()) {
            callback.setReturnValue(List.of(oneItem(gearStack)));
            return;
        }
        callback.setReturnValue(List.copyOf(results));
    }

    private static boolean sgex$preserveCatalystParts(ItemStack gearStack, List<ItemStack> results) {
        if (!CoreHelper.isSilentGearItem(gearStack)) {
            return false;
        }

        boolean modified = false;
        ItemStack retainedCatalyst = gearStack.getOrDefault(SGEXDataComponents.RECONSTRUCTION_CATALYST.get(),
                ItemContainerContents.EMPTY).copyOne();
        if (!retainedCatalyst.isEmpty()) {
            retainedCatalyst = ReconstructionPayload.recoverCatalyst(gearStack, retainedCatalyst);
            boolean replaced = false;
            for (int i = 0; i < results.size(); i++) {
                if (ItemStack.isSameItem(results.get(i), retainedCatalyst)) {
                    results.set(i, retainedCatalyst);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) results.add(retainedCatalyst);
            modified = true;
        }
        CustomData gearCustomData = gearStack.get(DataComponents.CUSTOM_DATA);

        for (PartInstance part : GearData.getConstruction(gearStack).parts()) {
            ItemStack partItem = part.getItem();
            if (!sgex$isCatalystStack(partItem)) {
                continue;
            }
            ItemStack preserved = oneItem(partItem);
            if (!preserved.has(DataComponents.CUSTOM_DATA) && gearCustomData != null) {
                preserved.set(DataComponents.CUSTOM_DATA, gearCustomData);
            }

            boolean replaced = false;
            for (int i = 0; i < results.size(); i++) {
                if (ItemStack.isSameItem(results.get(i), preserved)) {
                    results.set(i, preserved);
                    replaced = true;
                    modified = true;
                    break;
                }
            }
            if (!replaced) {
                results.add(preserved);
                modified = true;
            }
        }

        if (gearCustomData != null) {
            for (ItemStack result : results) {
                if (sgex$isCatalystStack(result) && !result.has(DataComponents.CUSTOM_DATA)) {
                    result.set(DataComponents.CUSTOM_DATA, gearCustomData);
                    modified = true;
                }
            }
        }

        return modified;
    }

    private static boolean sgex$isCatalystStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return SGEX.MODID.equals(id.getNamespace()) && id.getPath().startsWith("catalyst_");
    }

    private static ItemStack oneItem(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }
}
