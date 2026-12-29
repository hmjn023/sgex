package hmjn023.sgex.util;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.recipe.ReconstructionPayload;
import hmjn023.sgex.registry.SGEXDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.util.GearData;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Only construction catalysts belong to normal salvage. Upgrades must leave via the workbench. */
public record SalvagePlan(List<ItemStack> outputs) {
    public static Optional<SalvagePlan> prepare(ItemStack gear) {
        if (gear.getCount() != 1 || GearExtraction.blocksSalvage(gear)) return Optional.empty();
        var results = new ArrayList<ItemStack>();
        preserveCatalysts(gear, results);
        for (var old : CoreHelper.getInstalledCores(gear).entries()) {
            if (!old.isRetiredOvercasting()) continue;
            // The old add-on consumed a separate book. Do not copy live gear data onto it.
            var catalyst = CoreHelper.restoreCore(old).orElse(ItemStack.EMPTY);
            if (catalyst.isEmpty()) return Optional.empty();
            results.add(catalyst);
        }
        return Optional.of(new SalvagePlan(List.copyOf(results)));
    }

    // A construction part and the retained source may represent the very same catalyst.
    public boolean replaces(ItemStack part) {
        return isCatalyst(part) && outputs.stream().anyMatch(out -> ItemStack.isSameItem(out, part));
    }

    private static void preserveCatalysts(ItemStack gear, List<ItemStack> results) {
        var retained = gear.getOrDefault(SGEXDataComponents.RECONSTRUCTION_CATALYST.get(),
                ItemContainerContents.EMPTY).copyOne();
        if (!retained.isEmpty()) results.add(ReconstructionPayload.recoverCatalyst(gear, retained));

        // Legacy gear can store its catalyst as a part instead of a reconstruction component.
        var data = gear.get(DataComponents.CUSTOM_DATA);
        for (PartInstance part : GearData.getConstruction(gear).parts()) {
            var item = part.getItem();
            if (!isCatalyst(item) || results.stream().anyMatch(out -> ItemStack.isSameItem(out, item))) continue;
            results.add(item.copyWithCount(1));
        }
        if (data != null) {
            for (var item : results) {
                if (!item.has(DataComponents.CUSTOM_DATA)) item.set(DataComponents.CUSTOM_DATA, data);
            }
        }
    }

    static boolean isCatalyst(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return SGEX.MODID.equals(id.getNamespace()) && id.getPath().startsWith("catalyst_");
    }
}
