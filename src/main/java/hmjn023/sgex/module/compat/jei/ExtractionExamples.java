package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.module.compat.jei.ExtractionCategory.Example;
import hmjn023.sgex.module.compat.psi.PsiModule;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import hmjn023.sgex.util.GearExtraction;
import hmjn023.sgex.util.GearExtraction.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.fml.ModList;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.util.GearData;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** JEI-only examples built from the synchronized installation recipes and the workbench's selectable entries. */
final class ExtractionExamples {
    private final Map<ResourceLocation, Example> examples = new LinkedHashMap<>();

    List<Example> build() {
        var pick = CoreRecipeExamples.gear(GearItemSets.PICKAXE);
        var leather = MaterialInstance.of(DataResource.material("leather"));
        part(pick, SgItems.TIP.get().create(MaterialInstance.of(DataResource.material("diamond"))));
        part(pick, SgItems.COATING.get().create(MaterialInstance.of(DataResource.material("gold"))));
        part(pick, SgItems.GRIP.get().create(leather));
        part(pick, SgItems.BINDING.get().create(MaterialInstance.of(DataResource.material("string"))));
        part(CoreRecipeExamples.gear(GearItemSets.BOOTS), SgItems.LINING.get().create(leather));
        // Put the short part and module groups before the longer list of individual cores.
        return examples.values().stream().sorted(java.util.Comparator
                .comparingInt((Example e) -> e.kind() == Kind.CORE ? 1 : 0)
                .thenComparing(Example::kind)
                .thenComparing(Example::id)).toList();
    }

    private void part(ItemStack base, ItemStack part) {
        var input = base.copy();
        GearData.addUpgradePart(input, PartInstance.from(part));
        GearData.recalculateGearData(input, null);
        add(input, base, Kind.PART);
    }

    void installed(ItemStack gear, ItemStack core) {
        var id = BuiltInRegistries.ITEM.getKey(core.getItem());
        for (var entry : GearExtraction.entries(gear)) {
            if (entry.kind() != Kind.CORE || !entry.available() || !entry.icon().is(core.getItem())) continue;
            var attachment = CoreHelper.getInstalledCores(gear).activeEntries().get(entry.index());
            CoreHelper.prepareCoreRemoval(gear.copy(), attachment.familyId()).ifPresent(result ->
                    recordExample(gear, result.updatedGear(), result.removedCore(), Kind.CORE));
        }
        var mods = ModList.get();
        var input = gear.copy();
        switch (id.toString()) {
            case "sgex:draconium_evolved_core" -> {
                if (mods.isLoaded("draconicevolution")) {
                    Draconic.addEnergy(input);
                    add(input, gear, Kind.DE);
                }
            }
            case "sgex:catalyst_mekaplate_chestplate" -> {
                if (mods.isLoaded("mekanism")) {
                    Mekanism.addEnergy(input);
                    add(input, gear, Kind.MEKA);
                }
            }
            case "sgex:alterative_core" -> {
                if (mods.isLoaded("ars_nouveau")) {
                    Ars.addThread(input);
                    add(input, gear, Kind.THREAD);
                }
            }
            case "sgex:psionizing_radiation_core" -> {
                if (mods.isLoaded("psi")) sensor(core);
            }
        }
    }

    private void sensor(ItemStack core) {
        var sensor = BuiltInRegistries.ITEM.get(ResourceLocation.parse("psi:exosuit_sensor_water"))
                .getDefaultInstance();
        if (sensor.isEmpty()) return;
        CoreHelper.installCore(CoreRecipeExamples.gear(GearItemSets.HELMET), core.copy(), CoreInstallMode.PROGRESSION)
                .ifPresent(helmet -> {
                    var input = helmet.copy();
                    PsiModule.setSensorEvent(input, "psi.event.underwater");
                    input.set(SGEXDataComponents.PSI_SENSOR.get(), ItemContainerContents.fromItems(List.of(sensor)));
                    add(input, helmet, Kind.SENSOR);
                });
    }

    private void add(ItemStack input, ItemStack kept, Kind kind) {
        GearExtraction.entries(input).stream().filter(e -> e.kind() == kind && e.available()).findFirst()
                .ifPresent(entry -> recordExample(input, kept, entry.icon(), kind));
    }

    private void recordExample(ItemStack input, ItemStack kept, ItemStack recovered, Kind kind) {
        var item = BuiltInRegistries.ITEM.getKey(recovered.getItem());
        var id = ResourceLocation.fromNamespaceAndPath("sgex", "extract/" + kind.name().toLowerCase(Locale.ROOT)
                + "/" + item.getNamespace() + "/" + item.getPath());
        examples.putIfAbsent(id, new Example(id, kind, input.copy(), kept.copy(), recovered.copy()));
    }

    // Each nested class is only loaded when its optional mod is present.
    private static class Draconic {
        static void addEnergy(ItemStack input) {
            var module = com.brandon3055.draconicevolution.init.DEModules.DRACONIUM_ENERGY.get().createEntity();
            input.set(com.brandon3055.draconicevolution.init.ItemData.MODULE_ENTITIES.get(), List.of(module));
        }
    }

    private static class Mekanism {
        static void addEnergy(ItemStack input) {
            var modules = mekanism.api.gear.IModuleHelper.INSTANCE.getModuleContainer(input);
            if (modules instanceof mekanism.common.content.gear.ModuleContainer container) {
                container.addModule(Minecraft.getInstance().level.registryAccess(), input,
                        mekanism.common.registries.MekanismModules.ENERGY_UNIT, 1);
            }
        }
    }

    private static class Ars {
        static void addThread(ItemStack input) {
            var holder = new com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder();
            var repair = com.hollingsworth.arsnouveau.common.perk.RepairingPerk.INSTANCE;
            input.set(com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry.ARMOR_PERKS.get(),
                    holder.setPerks(List.of(repair)));
        }
    }
}
