package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.module.compat.mekanism.MekanismModule;
import hmjn023.sgex.module.compat.projecte.ProjectEModule;
import hmjn023.sgex.recipe.CoreInstallationRecipe;
import hmjn023.sgex.util.CoreHelper;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.gear.IModuleHelper;
import mekanism.common.content.gear.ModuleContainer;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.registries.MekanismModules;
import moze_intel.projecte.api.capabilities.PECapabilities;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.item.GearItemSet;
import net.silentchaos512.gear.setup.GearItemSets;

import java.util.List;

/** Runs only after both optional mods have loaded. */
public final class CoexistenceRealChecks {
    private static final ResourceLocation MEKANIC = id("mekanic");

    private CoexistenceRealChecks() {
    }

    public static void run(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        List<GearItemSet<?>> sets = List.of(GearItemSets.HELMET, GearItemSets.CHESTPLATE,
                GearItemSets.LEGGINGS, GearItemSets.BOOTS);
        List<EquipmentSlot> slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET);
        List<ItemStack> gemCores = List.of(new ItemStack(ProjectEModule.ABYSSAL_CORE.get()),
                new ItemStack(ProjectEModule.INFERNAL_CORE.get()),
                new ItemStack(ProjectEModule.GRAVITY_CORE.get()),
                new ItemStack(ProjectEModule.HURRICANE_CORE.get()));
        List<ResourceLocation> gemFamilies = List.of(id("abyssal"), id("infernal"), id("gravity"), id("hurricane"));
        CoreInstallationRecipe recipe = new CoreInstallationRecipe(CraftingBookCategory.MISC);

        for (int i = 0; i < slots.size(); i++) {
            for (boolean gemFirst : new boolean[]{true, false}) {
                EquipmentSlot slot = slots.get(i);
                ItemStack gemCore = gemCores.get(i);
                MaterialInstance iron = MaterialInstance.of(DataResource.material(
                        ResourceLocation.fromNamespaceAndPath("silentgear", "iron")));
                GearItemSet<?> set = sets.get(i);
                PartInstance main = PartInstance.from(set.mainPart().create(iron));
                ItemStack gear = set.gearItem().construct(List.of(main));
                CompoundTag metadata = new CompoundTag();
                metadata.putString("coexistence_test", "preserved");
                gear.set(DataComponents.CUSTOM_DATA, CustomData.of(metadata));
                ItemStack mekanic = new ItemStack(MekanismModule.MEKANIC_CORE.get());
                ItemStack first = gemFirst ? gemCore : mekanic;
                ItemStack second = gemFirst ? mekanic : gemCore;
                gear = install(helper, recipe, gear, first);
                gear = install(helper, recipe, gear, second);
                helper.assertTrue(CoreHelper.hasCore(gear, MEKANIC) && CoreHelper.hasCore(gear, gemFamilies.get(i)),
                        "Both families must coexist on " + slot + " in either order");
                helper.assertTrue("preserved".equals(gear.get(DataComponents.CUSTOM_DATA).copyTag()
                        .getString("coexistence_test")), "Installing both cores must retain existing custom data");
                IModuleContainer moduleContainer = IModuleHelper.INSTANCE.getModuleContainer(gear);
                helper.assertTrue(moduleContainer instanceof ModuleContainer,
                        "Mekanic must expose a Mekanism module container on " + slot);
                int added = ((ModuleContainer) moduleContainer).addModule(helper.getLevel().registryAccess(), gear,
                        MekanismModules.ENERGY_UNIT, 1);
                helper.assertTrue(added > 0 && IModuleHelper.INSTANCE.isEnabled(gear, MekanismModules.ENERGY_UNIT),
                        "Mekanism module must install and remain active alongside Gem on " + slot);
                var energy = gear.getCapability(Capabilities.EnergyStorage.ITEM);
                helper.assertTrue(energy != null && energy.receiveEnergy(10_000, false) > 0,
                        "Combined armor must accept Mekanism energy on " + slot);
                int charged = energy.getEnergyStored();
                player.setItemSlot(slot, gear);
                helper.assertTrue(ProjectEModule.hasActiveAbility(player, slot),
                        "Gem ability must be active alongside Mekanic on " + slot);
                helper.assertTrue(gear.getCapability(PECapabilities.EXTRA_FUNCTION_ITEM_CAPABILITY) != null,
                        "Combined armor must expose ProjectE extra action on " + slot);
                helper.assertTrue(gear.getCapability(PECapabilities.MODE_CHANGER_ITEM_CAPABILITY) != null,
                        "Combined armor must expose ProjectE mode on " + slot);
                helper.assertTrue(gear.getCapability(PECapabilities.CHARGE_ITEM_CAPABILITY) != null,
                        "Combined armor must expose ProjectE charge on " + slot);

                // Both effects must fire in the same actual damage event: Gem's 20% reduction
                // and the charged Mekanic shield's additional energy-consuming reduction.
                var event = new LivingDamageEvent.Pre(player,
                        new DamageContainer(player.damageSources().generic(), 20.0F));
                NeoForge.EVENT_BUS.post(event);
                int afterHit = gear.getCapability(Capabilities.EnergyStorage.ITEM).getEnergyStored();
                helper.assertTrue(event.getNewDamage() < 16.0F && afterHit < charged,
                        "Gem damage reduction and Mekanic shield must both run on " + slot
                                + ", damage=" + event.getNewDamage() + ", FE=" + charged + "->" + afterHit);

                var salvage = CoreHelper.prepareCoresForSalvager(gear).orElseThrow();
                helper.assertTrue(salvage.recoveredCores().size() == 2
                                && salvage.recoveredCores().stream().anyMatch(stack -> stack.is(gemCore.getItem()))
                                && salvage.recoveredCores().stream().anyMatch(stack -> stack.is(MekanismModule.MEKANIC_CORE.get())
                                        && stack.get(MekanismDataComponents.MODULE_CONTAINER.get()) != null
                                        && stack.get(MekanismDataComponents.ATTACHED_ENERGY.get()) != null),
                        "Salvaging must recover both cores and transfer the current Mekanic payload on " + slot);
                helper.assertTrue(salvage.sanitizedGear().get(MekanismDataComponents.MODULE_CONTAINER.get()) == null
                                && salvage.sanitizedGear().get(MekanismDataComponents.ATTACHED_ENERGY.get()) == null,
                        "Salvaging must not duplicate the Mekanic payload on " + slot);
                helper.assertTrue(IModuleHelper.INSTANCE.isEnabled(gear, MekanismModules.ENERGY_UNIT),
                        "Preparing salvage must not mutate the original gear on " + slot);

                CoreHelper.removeCore(gear, gemFamilies.get(i)).orElseThrow();
                helper.assertTrue(CoreHelper.hasCore(gear, MEKANIC)
                                && IModuleHelper.INSTANCE.isEnabled(gear, MekanismModules.ENERGY_UNIT),
                        "Removing Gem must preserve Mekanic modules on " + slot);
                helper.assertTrue(IModuleHelper.INSTANCE.getModuleContainer(gear) != null
                                && gear.getCapability(Capabilities.EnergyStorage.ITEM) != null,
                        "Removing Gem must preserve Mekanism capabilities on " + slot);
                helper.assertTrue(gear.getCapability(Capabilities.EnergyStorage.ITEM).getEnergyStored() == afterHit,
                        "Removing Gem must preserve Mekanic energy on " + slot);
                gear = install(helper, recipe, gear, gemCore);
                var removed = CoreHelper.removeCore(gear, MEKANIC).orElseThrow();
                helper.assertTrue(CoreHelper.hasCore(gear, gemFamilies.get(i)),
                        "Removing Mekanic must preserve Gem on " + slot);
                player.setItemSlot(slot, gear);
                helper.assertTrue(ProjectEModule.hasActiveAbility(player, slot),
                        "Gem must remain active after Mekanic removal on " + slot);
                helper.assertTrue(gear.getCapability(PECapabilities.EXTRA_FUNCTION_ITEM_CAPABILITY) != null
                                && gear.getCapability(PECapabilities.MODE_CHANGER_ITEM_CAPABILITY) != null
                                && gear.getCapability(PECapabilities.CHARGE_ITEM_CAPABILITY) != null,
                        "Removing Mekanic must preserve ProjectE capabilities on " + slot);
                ItemStack recovered = new ItemStack(MekanismModule.MEKANIC_CORE.get());
                recovered.applyComponents(removed.recoveryPayload());
                var modules = recovered.get(MekanismDataComponents.MODULE_CONTAINER.get());
                helper.assertTrue(modules != null && modules.hasEnabled(MekanismModules.ENERGY_UNIT),
                        "Recovered Mekanic core must retain modules on " + slot);
                helper.assertTrue(gear.get(MekanismDataComponents.MODULE_CONTAINER.get()) == null,
                        "Gear must not retain duplicate Mekanism modules on " + slot);
                player.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        helper.succeed();
    }

    private static ItemStack install(GameTestHelper helper, CoreInstallationRecipe recipe,
            ItemStack gear, ItemStack core) {
        CraftingInput input = CraftingInput.of(2, 1, List.of(gear, core.copy()));
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "Core installation recipe must match");
        ItemStack result = recipe.assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(!result.isEmpty(), "Core installation recipe must produce gear");
        return result;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
    }
}
