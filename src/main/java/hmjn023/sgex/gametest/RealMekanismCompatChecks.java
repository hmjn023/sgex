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
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;

import java.util.List;

public final class RealMekanismCompatChecks {
    private RealMekanismCompatChecks() {
    }

    public static void run(GameTestHelper helper) {
        HolderLookup.Provider registries = helper.getLevel().registryAccess();

        // 1. MekaPlate Chestplate: IModuleContainer + ENERGY_UNIT + JETPACK_UNIT
        ItemStack mekaChest = new ItemStack(MekanismModule.MEKAPLATE_CHESTPLATE.get());
        helper.assertTrue(IModuleHelper.INSTANCE.isModuleContainer(mekaChest),
                "MekaPlate chestplate must be a Mekanism module container");
        IModuleContainer chestContainer = IModuleHelper.INSTANCE.getModuleContainer(mekaChest);
        helper.assertTrue(chestContainer instanceof ModuleContainer,
                "MekaPlate chestplate must return a ModuleContainer");

        IEnergyContainer energyBefore = StorageUtils.getEnergyContainer(mekaChest, 0);
        helper.assertTrue(energyBefore != null, "MekaPlate chestplate must expose Mekanism energy container");
        long maxBefore = energyBefore.getMaxEnergy();

        ModuleContainer mutableChest = (ModuleContainer) chestContainer;
        int addedEnergy = mutableChest.addModule(registries, mekaChest, MekanismModules.ENERGY_UNIT, 1);
        helper.assertTrue(addedEnergy > 0, "ENERGY_UNIT should be installable into MekaPlate chestplate");

        IModuleContainer chestAfterEnergy = IModuleHelper.INSTANCE.getModuleContainer(mekaChest);
        helper.assertTrue(chestAfterEnergy != null && chestAfterEnergy.hasEnabled(MekanismModules.ENERGY_UNIT),
                "ENERGY_UNIT must be present and enabled in MekaPlate chestplate");
        IEnergyContainer energyAfter = StorageUtils.getEnergyContainer(mekaChest, 0);
        helper.assertTrue(energyAfter != null && energyAfter.getMaxEnergy() > maxBefore,
                "ENERGY_UNIT must increase MekaPlate max energy capacity");

        ModuleContainer mutableChest2 = (ModuleContainer) chestAfterEnergy;
        int addedJetpack = mutableChest2.addModule(registries, mekaChest, MekanismModules.JETPACK_UNIT, 1);
        helper.assertTrue(addedJetpack > 0, "JETPACK_UNIT should be installable into MekaPlate chestplate");
        IModule<?> jetpack = IModuleHelper.INSTANCE.getIfEnabled(mekaChest, MekanismModules.JETPACK_UNIT);
        helper.assertTrue(jetpack != null && jetpack.isEnabled(),
                "JETPACK_UNIT must be retrievable and enabled on MekaPlate chestplate");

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

        // 3. SGear Chestplate with mekanic_core: IModuleContainer
        MaterialInstance mainMat = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "mekanic_crystal")));
        PartInstance mainPart = PartInstance.from(GearItemSets.CHESTPLATE.mainPart().create(mainMat));
        ItemStack sgearChest = GearItemSets.CHESTPLATE.gearItem().construct(List.of(mainPart));
        sgearChest = CoreHelper.installCore(
                sgearChest,
                new ItemStack(MekanismModule.MEKANIC_CORE.get()),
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

        helper.succeed();
    }
}
