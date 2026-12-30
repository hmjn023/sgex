package hmjn023.sgex.gametest;

import dev.shadowsoffire.apotheosis.loot.LootCategory;
import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import mods.flammpfeil.slashblade.client.renderer.CarryType;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.module.compat.slashblade.NativeReforgedSlashBladeItem;
import hmjn023.sgex.module.compat.slashblade.SBToolItemEntity;
import hmjn023.sgex.module.compat.slashblade.SlashBladeModule;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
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

        ResourceLocation model = ResourceLocation.fromNamespaceAndPath("sgex", "test_blade_model");
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("sgex", "test_blade_texture");
        ResourceLocation effect = ResourceLocation.fromNamespaceAndPath("slashblade", "wither_edge");
        stateOpt.get().setModel(model);
        stateOpt.get().setTexture(texture);
        stateOpt.get().setCarryType(CarryType.NINJA);
        stateOpt.get().setAdjust(new Vec3(0.25, 0.5, 0));
        stateOpt.get().setFirstPersonOffset(new Vec3(0, -0.25, 0.5));
        stateOpt.get().addSpecialEffect(effect);
        ItemStack catalyst = new ItemStack(SlashBladeModule.CATALYST_SLASHBLADE.get());
        helper.assertTrue(SlashBladeModule.copyBladeData(blade, catalyst),
                "Blade catalyst must capture native blade state");
        ItemStack restored = new ItemStack(SlashBladeModule.REFORGED_SLASHBLADE.get());
        SlashBladeModule.applyCatalystStateToBlade(catalyst, restored);
        var restoredState = BladeStateAccess.of(restored).orElseThrow();
        helper.assertTrue(restoredState.getModel().filter(model::equals).isPresent(),
                "Rebuilt blade must retain the original model");
        helper.assertTrue(restoredState.getTexture().filter(texture::equals).isPresent(),
                "Rebuilt blade must retain the original texture");
        helper.assertTrue(restoredState.getCarryType() == CarryType.NINJA
                        && restoredState.getAdjust().equals(new Vec3(0.25, 0.5, 0))
                        && restoredState.getFirstPersonOffset().equals(new Vec3(0, -0.25, 0.5)),
                "Rebuilt blade must retain carry type and model offsets");
        helper.assertTrue(restoredState.hasSpecialEffect(effect),
                "Rebuilt blade must retain the original special effects");
        if (SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get()) {
            helper.assertTrue(restoredState.getRefine() == 5 && restoredState.getProudSoulCount() == 250,
                    "Consuming the blade must retain refine and proud souls");
        } else {
            helper.assertTrue(restoredState.getRefine() != 5 && restoredState.getProudSoulCount() != 250,
                    "Non-consuming catalyst must not copy refine or proud souls");
        }

        var level = helper.getLevel();
        Vec3 pos = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        ItemEntity drop = new ItemEntity(level, pos.x, pos.y, pos.z, blade.copy());
        helper.assertTrue(level.addFreshEntity(drop), "Failed to spawn dropped blade");
        drop.tick();
        var blades = level.getEntitiesOfClass(SBToolItemEntity.class, drop.getBoundingBox().inflate(1));
        helper.assertTrue(drop.isRemoved() && blades.size() == 1,
                "Dropping a Reforged SlashBlade must leave exactly one standing blade");
        SBToolItemEntity entity = blades.getFirst();
        entity.tick();
        helper.assertTrue(entity.isAlive() && ItemStack.matches(blade, entity.getItem()),
                "Dropped blade must survive its first tick with all components intact");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        entity.setNoPickUpDelay();
        entity.playerTouch(player);
        helper.assertTrue(entity.isRemoved() && ItemStack.matches(blade, player.getInventory().getItem(0)),
                "The player must be able to recover the original blade");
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
