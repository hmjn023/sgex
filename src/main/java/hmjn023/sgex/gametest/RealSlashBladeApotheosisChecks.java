package hmjn023.sgex.gametest;

import dev.shadowsoffire.apotheosis.loot.LootCategory;
import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.compat.slashblade.NativeReforgedSlashBladeItem;
import hmjn023.sgex.module.compat.slashblade.SBToolItemEntity;
import hmjn023.sgex.module.compat.slashblade.SlashBladeModule;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;

import java.util.List;

public final class RealSlashBladeApotheosisChecks {
    private RealSlashBladeApotheosisChecks() {
    }

    public static void runSlashBlade(GameTestHelper helper) {
        ItemStack blade = new ItemStack(SlashBladeModule.REFORGED_SLASHBLADE.get());
        helper.assertTrue(blade.getItem() instanceof NativeReforgedSlashBladeItem,
                "REFORGED_SLASHBLADE must be NativeReforgedSlashBladeItem when SlashBlade is loaded");
        helper.assertTrue(blade.getItem() instanceof ItemSlashBlade && blade.getItem() instanceof GearItem,
                "Reforged SlashBlade must implement both ItemSlashBlade and GearItem");

        var stateOpt = BladeStateAccess.of(blade);
        helper.assertTrue(stateOpt.isPresent(), "Reforged SlashBlade must expose ISlashBladeState");
        stateOpt.get().setRefine(5);
        stateOpt.get().setProudSoulCount(250);
        helper.assertTrue(BladeStateAccess.of(blade).orElseThrow().getRefine() == 5,
                "Reforged SlashBlade refine state must persist");

        SBToolItemEntity entity = new SBToolItemEntity(SlashBladeModule.SB_TOOL_ENTITY.get(), helper.getLevel());
        entity.setItem(blade);
        helper.assertTrue(entity.getItem().is(SlashBladeModule.REFORGED_SLASHBLADE.get()),
                "SBToolItemEntity must hold Reforged SlashBlade item");
    }

    public static void runApotheosis(GameTestHelper helper) {
        MaterialInstance mat = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "etheric")));
        PartInstance chestPart = PartInstance.from(GearItemSets.CHESTPLATE.mainPart().create(mat));
        ItemStack chest = GearItemSets.CHESTPLATE.gearItem().construct(List.of(chestPart));
        LootCategory chestCat = LootCategory.forItem(chest);
        helper.assertTrue(chestCat != null && !chestCat.isNone() && chestCat.isArmor(),
                "SGear chestplate must map to an Apotheosis armor LootCategory");

        PartInstance swordPart = PartInstance.from(GearItemSets.SWORD.mainPart().create(mat));
        ItemStack sword = GearItemSets.SWORD.gearItem().construct(List.of(swordPart));
        LootCategory swordCat = LootCategory.forItem(sword);
        helper.assertTrue(swordCat != null && !swordCat.isNone() && swordCat.isMelee(),
                "SGear sword must map to an Apotheosis melee LootCategory");
    }
}
