package hmjn023.sgex.recipe;

import hmjn023.sgex.module.compat.slashblade.SlashBladeModule;
import hmjn023.sgex.module.compat.tacz.TaCZModule;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;

import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.setup.GearItemSets;

import java.util.List;

public final class WeaponExamples {
    private WeaponExamples() {}

    /** Use the same part construction and component transfer as the workbench. */
    public static ItemStack create(Item item, HolderLookup.Provider access) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.getNamespace().equals("sgex")) return item.getDefaultInstance();
        ItemStack source;
        Item catalyst;
        if (id.getPath().equals("reforged_slashblade")) {
            var main = MaterialInstance.of(DataResource.material(ResourceLocation.parse("sgex:etheric")));
            var rod = MaterialInstance.of(DataResource.material(ResourceLocation.parse("sgex:od")));
            if (main.getNullable() == null || rod.getNullable() == null) return ItemStack.EMPTY;
            var edge = PartInstance.from(SlashBladeModule.SLASHBLADE_BLADE.get().create(main), false);
            var sheath = PartInstance.from(SlashBladeModule.SLASHBLADE_SAYA.get().create(rod), false);
            var wood = MaterialInstance.of(DataResource.material(ResourceLocation.parse("silentgear:wood")));
            var handle = PartInstance.from(SgItems.ROD.get().create(wood), false);
            if (edge == null || sheath == null || handle == null) return ItemStack.EMPTY;
            return ((GearItem) item).construct(List.of(edge, handle, sheath));
        } else if (id.getPath().equals("blitz_gun")) {
            source = TaCZModule.exampleSource(access);
            catalyst = TaCZModule.CATALYST_KINETIC_GUN.get();
        } else {
            return item.getDefaultInstance();
        }
        if (source.isEmpty()) return ItemStack.EMPTY;
        var steel = MaterialInstance.of(DataResource.material(ResourceLocation.parse("silentgear:crimson_steel")));
        var wood = MaterialInstance.of(DataResource.material(ResourceLocation.parse("silentgear:wood")));
        var plate = PartInstance.from(GearItemSets.SHIELD.mainPart().create(steel), false);
        var rod = PartInstance.from(SgItems.ROD.get().create(wood), false);
        if (plate == null || rod == null) return ItemStack.EMPTY;
        ItemStack gear = ((GearItem) item).construct(List.of(plate, rod));
        if (!gear.isEmpty()) {
            var payload = CatalystSmithingRecipe.buildCatalyst(source, new ItemStack(catalyst), false, true);
            ReconstructionPayload.inheritCatalyst(payload, gear);
        }
        return gear;
    }
}
