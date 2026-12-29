package hmjn023.sgex.recipe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.item.GearItemSet;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.setup.gear.PartTypes;

import java.util.ArrayList;
import java.util.List;

/** Default material parts for the original, fixed-ingredient reconstruction recipes. */
final class ReconstructionDefaults {
    private ReconstructionDefaults() {
    }

    static ItemStack construct(ItemStack result, List<PartInstance> suppliedParts) {
        if (!(result.getItem() instanceof GearItem gear)) return result;
        String id = BuiltInRegistries.ITEM.getKey(result.getItem()).getPath();
        GearItemSet<?> set = switch (id) {
            case "reforged_slashblade", "revival_spellbook", "meka_edge" -> GearItemSets.SWORD;
            case "blitz_gun" -> GearItemSets.CROSSBOW;
            case "meka_tool" -> GearItemSets.PAXEL;
            default -> null;
        };
        if (set == null) return result;

        List<PartInstance> parts = new ArrayList<>(suppliedParts);
        boolean hasMain = parts.stream().anyMatch(part -> part.getType() == PartTypes.MAIN.get());
        boolean hasRod = parts.stream().anyMatch(part -> part.getType() == PartTypes.ROD.get());
        if (!hasMain) {
            ResourceLocation materialId = switch (id) {
                case "meka_edge", "meka_tool" -> ResourceLocation.fromNamespaceAndPath("silentgear", "refined_obsidian");
                default -> ResourceLocation.fromNamespaceAndPath("silentgear", "crimson_steel");
            };
            MaterialInstance material = MaterialInstance.of(DataResource.material(materialId));
            if (material.getNullable() == null) {
                material = MaterialInstance.of(DataResource.material(
                        ResourceLocation.fromNamespaceAndPath("silentgear", "iron")));
            }
            PartInstance main = PartInstance.from(set.mainPart().create(material), false);
            if (main == null || !main.isValid()) return ItemStack.EMPTY;
            parts.add(main);
        }
        if (!gear.getGearType().isArmor() && !hasRod) {
            MaterialInstance wood = MaterialInstance.of(DataResource.material(
                    ResourceLocation.fromNamespaceAndPath("silentgear", "wood")));
            PartInstance rod = PartInstance.from(SgItems.ROD.get().create(wood), false);
            if (rod != null && rod.isValid() && gear.supportsPart(result, rod)) parts.add(rod);
        }
        return gear.construct(parts);
    }
}
