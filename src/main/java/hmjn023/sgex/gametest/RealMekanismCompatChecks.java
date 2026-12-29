package hmjn023.sgex.gametest;

import mekanism.api.energy.IEnergyContainer;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.gear.IModuleHelper;
import mekanism.common.content.gear.ModuleContainer;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.StorageUtils;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.module.compat.mekanism.MekanismModule;
import hmjn023.sgex.module.compat.mekanism.MekanicCoreItem;
import hmjn023.sgex.module.compat.mekanism.MekanicLuaBridge;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;

import java.util.List;

public final class RealMekanismCompatChecks {
    private RealMekanismCompatChecks() {
    }

    static void assertPayload(GameTestHelper helper, ItemStack source, ItemStack target) {
        var modules = mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get();
        var energy = mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get();
        var ops = helper.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var expected = modules.codecOrThrow().encodeStart(ops, source.get(modules)).getOrThrow();
        var actual = modules.codecOrThrow().encodeStart(ops, target.get(modules)).getOrThrow();
        helper.assertTrue(expected.equals(actual), "Module mismatch " + expected + " -> " + actual);
        helper.assertTrue(java.util.Objects.equals(source.get(energy), target.get(energy)), "Charge mismatch on " + target);
    }

    public static void verifyRebuilt(GameTestHelper helper, ItemStack gear) {
        SalvagerChecks.direct(helper, gear);
        var container = (ModuleContainer) IModuleHelper.INSTANCE.getModuleContainer(gear);
        int added = container.addModule(helper.getLevel().registryAccess(), gear, MekanismModules.ENERGY_UNIT, 1);
        helper.assertTrue(added == 1, "Could not install energy unit on " + gear);
        StorageUtils.getEnergyContainer(gear, 0).setEnergy(1000);
        var orphan = gear.copy();
        orphan.remove(hmjn023.sgex.registry.SGEXDataComponents.RECONSTRUCTION_CATALYST.get());
        SalvagerChecks.blocked(helper, orphan);
        var results = new java.util.ArrayList<>(SalvagerChecks.extractThenSalvage(helper, gear));
        var unit = SalvagerChecks.one(helper, results, MekanismModules.ENERGY_UNIT.get().getItemHolder().value());
        results.remove(unit);
        var catalyst = SalvagerChecks.one(helper, results, MekanismModule.CATALYST_MEKA_TOOL.get());
        helper.assertTrue(results.size() == 3, "Wrong Meka-Tool returns");
        var nativeTool = catalyst.get(hmjn023.sgex.registry.SGEXDataComponents.CATALYST_SOURCE.get()).copyOne();
        helper.assertTrue(!MekanicCoreItem.hasInstalledModules(nativeTool), "Module duplicated in catalyst");
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(gear.getItem());
        var rebuilt = SlashBladePartsGameTests.craft(helper, id.toString(), results.toArray(ItemStack[]::new));
        var rebuiltContainer = (ModuleContainer) IModuleHelper.INSTANCE.getModuleContainer(rebuilt);
        rebuiltContainer.addModule(helper.getLevel().registryAccess(), rebuilt, MekanismModules.ENERGY_UNIT, 1);
        assertPayload(helper, gear, rebuilt);
    }

    public static void run(GameTestHelper helper) {
        HolderLookup.Provider registries = helper.getLevel().registryAccess();

        // 1. A normal Silent Gear chestplate becomes a Mekanism module container via the Core.
        MaterialInstance mainMat = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "mekanic_crystal")));
        PartInstance mainPart = PartInstance.from(GearItemSets.CHESTPLATE.mainPart().create(mainMat));
        ItemStack mekaChest = CoreHelper.installCore(
                GearItemSets.CHESTPLATE.gearItem().construct(List.of(mainPart)),
                new ItemStack(MekanismModule.CATALYST_MEKAPLATE_CHESTPLATE.get()),
                CoreInstallMode.PROGRESSION).orElseThrow();
        helper.assertTrue(IModuleHelper.INSTANCE.isModuleContainer(mekaChest),
                "Mekanic Core chestplate must be a Mekanism module container");
        IModuleContainer chestContainer = IModuleHelper.INSTANCE.getModuleContainer(mekaChest);
        helper.assertTrue(chestContainer instanceof ModuleContainer,
                "Mekanic Core chestplate must return a ModuleContainer");

        IEnergyContainer energyBefore = StorageUtils.getEnergyContainer(mekaChest, 0);
        helper.assertTrue(energyBefore != null, "Mekanic Core chestplate must expose Mekanism energy container");
        long maxBefore = energyBefore.getMaxEnergy();

        ModuleContainer mutableChest = (ModuleContainer) chestContainer;
        int addedEnergy = mutableChest.addModule(registries, mekaChest, MekanismModules.ENERGY_UNIT, 1);
        helper.assertTrue(addedEnergy > 0, "ENERGY_UNIT should be installable into Mekanic Core chestplate");

        IModuleContainer chestAfterEnergy = IModuleHelper.INSTANCE.getModuleContainer(mekaChest);
        helper.assertTrue(chestAfterEnergy != null && chestAfterEnergy.hasEnabled(MekanismModules.ENERGY_UNIT),
                "ENERGY_UNIT must be present and enabled in Mekanic Core chestplate");
        IEnergyContainer energyAfter = StorageUtils.getEnergyContainer(mekaChest, 0);
        helper.assertTrue(energyAfter != null && energyAfter.getMaxEnergy() > maxBefore,
                "ENERGY_UNIT must increase MekaPlate max energy capacity");

        ModuleContainer mutableChest2 = (ModuleContainer) chestAfterEnergy;
        int addedJetpack = mutableChest2.addModule(registries, mekaChest, MekanismModules.JETPACK_UNIT, 1);
        helper.assertTrue(addedJetpack > 0, "JETPACK_UNIT should be installable into Mekanic Core chestplate");
        IModule<?> jetpack = IModuleHelper.INSTANCE.getIfEnabled(mekaChest, MekanismModules.JETPACK_UNIT);
        helper.assertTrue(jetpack != null && jetpack.isEnabled(),
                "JETPACK_UNIT must be retrievable and enabled on Mekanic Core chestplate");

        // 2. MekaEdge: IModuleContainer + ENERGY_UNIT
        ItemStack mekaEdge = new ItemStack(MekanismModule.MEKA_EDGE.get());
        helper.assertTrue(IModuleHelper.INSTANCE.isModuleContainer(mekaEdge),
                "MekaEdge must be a Mekanism module container");
        IModuleContainer edgeContainer = IModuleHelper.INSTANCE.getModuleContainer(mekaEdge);
        helper.assertTrue(edgeContainer instanceof ModuleContainer,
                "MekaEdge must return a ModuleContainer");
        int edgeAdded = ((ModuleContainer) edgeContainer).addModule(registries, mekaEdge, MekanismModules.ENERGY_UNIT, 1);
        helper.assertTrue(edgeAdded > 0, "ENERGY_UNIT should be installable into MekaEdge");
        helper.assertTrue(IModuleHelper.INSTANCE.isEnabled(mekaEdge, MekanismModules.ENERGY_UNIT),
                "ENERGY_UNIT must be enabled on MekaEdge");

        // 3. Plain SGear Chestplate without mekanic_core must be gated by ModuleHelperMixin
        ItemStack sgearChest = GearItemSets.CHESTPLATE.gearItem().construct(List.of(mainPart));
        helper.assertTrue(IModuleHelper.INSTANCE.getModuleContainer(sgearChest) == null,
                "Plain SGear chestplate without mekanic_core must not expose a Mekanism IModuleContainer");

        // 4. SGear Chestplate with mekanic_core: IModuleContainer
        sgearChest = CoreHelper.installCore(
                sgearChest,
                new ItemStack(MekanismModule.CATALYST_MEKAPLATE_CHESTPLATE.get()),
                CoreInstallMode.PROGRESSION
        ).orElseThrow();

        IModuleContainer sgearContainer = IModuleHelper.INSTANCE.getModuleContainer(sgearChest);
        helper.assertTrue(sgearContainer != null,
                "SGear chestplate with mekanic_core must have a Mekanism IModuleContainer");
        if (sgearContainer instanceof ModuleContainer mutableSgear) {
            int added = mutableSgear.addModule(registries, sgearChest, MekanismModules.ENERGY_UNIT, 1);
            helper.assertTrue(added > 0, "ENERGY_UNIT should be installable into mekanic_core SGear chestplate");
            helper.assertTrue(IModuleHelper.INSTANCE.isEnabled(sgearChest, MekanismModules.ENERGY_UNIT),
                    "ENERGY_UNIT must be enabled on mekanic_core SGear chestplate");
        }

        // Source and destination both have MODULE_CONTAINER but disjoint modules.
        // The source has a jetpack while destination already has an energy unit.
        ItemStack payload = new ItemStack(mekanism.common.registries.MekanismItems.MEKASUIT_BODYARMOR.get());
        ModuleContainer payloadContainer = (ModuleContainer) IModuleHelper.INSTANCE.getModuleContainer(payload);
        helper.assertTrue(payloadContainer.addModule(registries, payload, MekanismModules.JETPACK_UNIT, 1) > 0,
                "Source jetpack must be installable");
        helper.assertTrue(!MekanicCoreItem.canMergePayload(mekaChest, sgearChest),
                "Two separately installed modules of the same type must not silently merge");
        ItemStack duplicateCore = new ItemStack(MekanismModule.CATALYST_MEKAPLATE_CHESTPLATE.get());
        duplicateCore.set(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get(),
                mekaChest.get(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get()));
        helper.assertTrue(CoreHelper.installCore(mekaChest, duplicateCore, CoreInstallMode.PROGRESSION).isEmpty(),
                "Core installation must reject overlapping modules rather than silently discard one");
        helper.assertTrue(MekanicCoreItem.canMergePayload(payload, sgearChest),
                "Different module types must be mergeable");
        StorageUtils.getEnergyContainer(payload, 0).setEnergy(1_000);
        MekanicCoreItem.inheritPayload(payload, sgearChest);
        helper.assertTrue(IModuleHelper.INSTANCE.isEnabled(sgearChest, MekanismModules.ENERGY_UNIT),
                "Payload inheritance must keep destination modules");
        helper.assertTrue(IModuleHelper.INSTANCE.isEnabled(sgearChest, MekanismModules.JETPACK_UNIT),
                "Payload inheritance must restore the source module even when a destination component exists");
        helper.assertTrue(StorageUtils.getEnergyContainer(sgearChest, 0).getEnergy() == 1_000,
                "Payload inheritance must restore stored Mekanism energy");
        Object[] luaEnergy = MekanicLuaBridge.getEnergy(sgearChest);
        helper.assertTrue(luaEnergy.length == 2 && ((Long) luaEnergy[0]) == 1_000L,
                "Mekanic Lua properties must report the real stored energy");
        helper.assertTrue(!MekanicLuaBridge.getModuleData(sgearChest).isEmpty(),
                "Mekanic Lua properties must include installed module configs");

        // Installing -> editing native modules/energy -> removing must transfer ownership,
        // rather than cloning the original snapshot and leaving live modules in the gear.
        var separated = SalvagerChecks.extract(helper, sgearChest,
                MekanismModules.JETPACK_UNIT.get().getItemHolder().value());
        helper.assertTrue(!IModuleHelper.INSTANCE.isEnabled(separated.gear(), MekanismModules.JETPACK_UNIT)
                        && IModuleHelper.INSTANCE.isEnabled(separated.gear(), MekanismModules.ENERGY_UNIT)
                        && StorageUtils.getEnergyContainer(separated.gear(), 0).getEnergy() == 1_000,
                "Selective Mekanism extraction changed the other unit or charge");
        var residual = SalvagerChecks.extractThenSalvage(helper, separated.gear());
        var residualCore = SalvagerChecks.one(helper, residual, MekanismModule.CATALYST_MEKAPLATE_CHESTPLATE.get());
        assertPayload(helper, separated.gear(), residualCore);
        var outputs = SalvagerChecks.extractThenSalvage(helper, sgearChest);
        var returned = SalvagerChecks.one(helper, outputs, MekanismModule.CATALYST_MEKAPLATE_CHESTPLATE.get());
        helper.assertTrue(outputs.size() == 2, "Unexpected extra Mekanic outputs");
        var fresh = GearItemSets.CHESTPLATE.gearItem().construct(List.of(mainPart));
        var rebuilt = CoreHelper.installCore(fresh, returned, CoreInstallMode.PROGRESSION).orElseThrow();
        MekanicCoreItem.inheritPayload(returned, rebuilt);
        assertPayload(helper, sgearChest, returned);
        assertPayload(helper, sgearChest, rebuilt);
        var removal = CoreHelper.prepareCoreRemoval(sgearChest).orElseThrow();
        var recoveredModules = removal.removedCore().get(
                mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get());
        var removedEnergy = removal.removedCore().get(
                mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get());
        var remainingModules = removal.updatedGear().get(
                mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get());
        helper.assertTrue(recoveredModules != null && recoveredModules.hasEnabled(MekanismModules.JETPACK_UNIT)
                        && recoveredModules.hasEnabled(MekanismModules.ENERGY_UNIT),
                "Recovered core must hold the current module configuration");
        helper.assertTrue(removedEnergy != null && removedEnergy.containers().getFirst() == 1_000,
                "Recovered core must hold the current energy");
        helper.assertTrue(remainingModules == null || remainingModules.modules().isEmpty(),
                "Detached gear must not retain a duplicate module container");
        helper.assertTrue(removal.updatedGear().get(
                mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get()) == null,
                "Detached gear must not retain duplicate energy");
        ItemStack reinstalled = CoreHelper.installCore(removal.updatedGear(), removal.removedCore(),
                CoreInstallMode.PROGRESSION).orElseThrow();
        MekanicCoreItem.inheritPayload(removal.removedCore(), reinstalled);
        helper.assertTrue(IModuleHelper.INSTANCE.isEnabled(reinstalled, MekanismModules.JETPACK_UNIT),
                "Reinstalling the recovered core must restore the current module configuration");

        ItemStack retainedCatalyst = new ItemStack(MekanismModule.CATALYST_MEKAPLATE_CHESTPLATE.get());
        retainedCatalyst.set(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get(), recoveredModules);
        retainedCatalyst.set(mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get(), removedEnergy);
        sgearChest.set(hmjn023.sgex.registry.SGEXDataComponents.RECONSTRUCTION_CATALYST.get(),
                net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(retainedCatalyst)));
        var split = SalvagerChecks.extract(helper, sgearChest, retainedCatalyst.getItem());
        ItemStack sanitizedCatalyst = split.gear().get(
                hmjn023.sgex.registry.SGEXDataComponents.RECONSTRUCTION_CATALYST.get()).copyOne();
        helper.assertTrue(sanitizedCatalyst.get(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get()) == null,
                "A separately recovered catalyst must not duplicate modules returned in the core");
        helper.assertTrue(split.output().get(
                mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get()) != null,
                "Extraction must preserve the modules on the recovered core");

        // 5. Meka-Tool: IModuleContainer + ENERGY_UNIT
        ItemStack mekaTool = new ItemStack(MekanismModule.MEKA_TOOL.get());
        helper.assertTrue(IModuleHelper.INSTANCE.isModuleContainer(mekaTool),
                "Meka-Tool must be a Mekanism module container");
        IModuleContainer toolContainer = IModuleHelper.INSTANCE.getModuleContainer(mekaTool);
        helper.assertTrue(toolContainer instanceof ModuleContainer,
                "Meka-Tool must return a ModuleContainer");
        int toolAdded = ((ModuleContainer) toolContainer).addModule(registries, mekaTool, MekanismModules.ENERGY_UNIT, 1);
        helper.assertTrue(toolAdded > 0, "ENERGY_UNIT should be installable into Meka-Tool");

        // 6. GearItem / GearArmorItem Mekanism Mixin & Chemical capability verification
        helper.assertTrue(sgearChest.getItem() instanceof mekanism.common.content.gear.IRadialModuleContainerItem,
                "GearItem must implement IRadialModuleContainerItem via GearItemMekanismMixin");
        helper.assertTrue(sgearChest.getItem() instanceof mekanism.common.item.interfaces.IJetpackItem,
                "GearArmorItem must implement IJetpackItem via GearArmorItemMekanismMixin");
        helper.assertTrue(mekanism.common.capabilities.Capabilities.CHEMICAL.getCapability(sgearChest) != null,
                "mekanic_core SGear chestplate must expose Mekanism chemical capability for jetpack hydrogen");

        // 7. Mekanic Energy Arrow & Bow Catalyst verification
        PartInstance bowPart = PartInstance.from(GearItemSets.BOW.mainPart().create(mainMat));
        ItemStack sgearBow = GearItemSets.BOW.gearItem().construct(List.of(bowPart));
        sgearBow = CoreHelper.installCore(
                sgearBow,
                new ItemStack(MekanismModule.CATALYST_MEKA_BOW.get()),
                CoreInstallMode.PROGRESSION
        ).orElseThrow();
        helper.assertTrue(IModuleHelper.INSTANCE.getModuleContainer(sgearBow) != null,
                "SGear bow with catalyst_meka_bow must expose Mekanism IModuleContainer");
        ItemStack arrowStack = new ItemStack(MekanismModule.MEKANIC_ARROW.get());
        helper.assertTrue(arrowStack.getItem() instanceof hmjn023.sgex.module.compat.mekanism.MekanicArrowItem,
                "MEKANIC_ARROW must be registered as MekanicArrowItem");

        // These modules belong to MekaWeapons, not the Mekanism Meka-Tool.
        // Checking just that a container exists misses an unusable empty supported-module table.
        if (ModList.get().isLoaded("mekaweapons")) {
            checkMekaWeaponsModules(helper, registries, sgearBow, mainMat);
        }

        helper.succeed();
    }

    private static void checkMekaWeaponsModules(GameTestHelper helper, HolderLookup.Provider registries,
            ItemStack bow, MaterialInstance material) {
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(
                        ResourceLocation.fromNamespaceAndPath("mekaweapons", "bow_limb")).isPresent(),
                "MekaWeapons bow-limb recipe must load so the original bow can be crafted");
        var arrowEnergy = meranha.mekaweapons.items.modules.WeaponsModules.ARROWENERGY_UNIT;
        var drawSpeed = meranha.mekaweapons.items.modules.WeaponsModules.DRAWSPEED_UNIT;
        var attackAmplification = meranha.mekaweapons.items.modules.WeaponsModules.ATTACKAMPLIFICATION_UNIT;
        helper.assertTrue(IModuleHelper.INSTANCE.getSupported(bow.getItem()).contains(arrowEnergy.get()),
                "Mekanic SGear bow must support MekaWeapons energy-arrow modules");
        helper.assertTrue(IModuleHelper.INSTANCE.getSupported(bow.getItem()).contains(drawSpeed.get()),
                "Mekanic SGear bow must support MekaWeapons draw-speed modules");
        IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(bow);
        helper.assertTrue(container instanceof ModuleContainer, "Bow must expose a mutable module container");
        int installed = ((ModuleContainer) container).addModule(registries, bow, arrowEnergy, 1);
        helper.assertTrue(installed > 0 && IModuleHelper.INSTANCE.isEnabled(bow, arrowEnergy),
                "Energy-arrow module must actually be installable on a Mekanic bow");

        ItemStack sword = GearItemSets.SWORD.gearItem().construct(List.of(
                PartInstance.from(GearItemSets.SWORD.mainPart().create(material))));
        sword = CoreHelper.installCore(sword, new ItemStack(MekanismModule.CATALYST_MEKA_TANA.get()),
                CoreInstallMode.PROGRESSION).orElseThrow();
        helper.assertTrue(IModuleHelper.INSTANCE.getSupported(sword.getItem()).contains(attackAmplification.get()),
                "Mekanic SGear sword must support MekaWeapons attack amplification");
        var mutable = (ModuleContainer) IModuleHelper.INSTANCE.getModuleContainer(sword);
        helper.assertTrue(mutable.addModule(registries, sword, attackAmplification, 1) == 1, "Missing attack module");
        var bows = SalvagerChecks.extractThenSalvage(helper, bow);
        var swords = SalvagerChecks.extractThenSalvage(helper, sword);
        helper.assertTrue(bows.size() == 2 && swords.size() == 2, "Unexpected MekaWeapons returns");
        assertPayload(helper, bow, SalvagerChecks.one(helper, bows, MekanismModule.CATALYST_MEKA_BOW.get()));
        assertPayload(helper, sword, SalvagerChecks.one(helper, swords, MekanismModule.CATALYST_MEKA_TANA.get()));
    }
}
