package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.item.SGEXItems;
import hmjn023.sgex.module.compat.slashblade.SGEXSBRenderContext;
import hmjn023.sgex.module.compat.slashblade.SlashBladeModule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.part.MaterialGrade;
import net.silentchaos512.gear.gear.material.modifier.GradeMaterialModifier;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.gear.MaterialModifiers;
import net.silentchaos512.gear.setup.gear.PartTypes;
import net.silentchaos512.gear.util.GearData;

import java.util.List;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class SlashBladePartsGameTests {
    private SlashBladePartsGameTests() {}

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(SlashBladePartsGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void bladeAndSayaKeepMaterialsAndGrade(GameTestHelper helper) {
        if (!ModList.get().isLoaded("slashblade")) {
            helper.succeed();
            return;
        }
        ItemStack customBlueprint = new ItemStack(SlashBladeModule.REFORGED_SLASHBLADE_BLUEPRINT.get());
        ItemStack swordBlueprint = item("silentgear", "sword_blueprint");
        ItemStack rodBlueprint = item("silentgear", "rod_blueprint");
        ItemStack etheric = new ItemStack(SGEXItems.ETHERIC_INGOT.get());
        MaterialGrade.S.setGradeOnStack(etheric);
        ItemStack od = new ItemStack(SGEXItems.OD_INGOT.get());

        CraftingRecipe bladeRecipe = recipe(helper, "compat/slashblade/slashblade_blade");
        CraftingInput bladeInput = CraftingInput.of(2, 2, List.of(customBlueprint.copy(), swordBlueprint,
                etheric.copy(), etheric.copy()));
        helper.assertTrue(bladeRecipe.matches(bladeInput, helper.getLevel()), "Graded blade materials should match");
        ItemStack blade = bladeRecipe.assemble(bladeInput, helper.getLevel().registryAccess());
        PartInstance bladePart = PartInstance.from(blade, false);
        helper.assertTrue(bladePart != null && bladePart.isValid(), "Blade must be a real Silent Gear part");
        helper.assertTrue(bladePart.getPrimaryMaterial().getId().equals(id("sgex", "etheric")),
                "Blade must retain its etheric material");
        GradeMaterialModifier grade = bladePart.getPrimaryMaterial().getModifier(MaterialModifiers.GRADE.get());
        helper.assertTrue(grade != null && grade.grade() == MaterialGrade.S, "Blade must retain S grade");
        helper.assertTrue(!bladeRecipe.getRemainingItems(bladeInput).get(0).isEmpty(),
                "Reforged SlashBlade blueprint must be reusable");

        CraftingRecipe sayaRecipe = recipe(helper, "compat/slashblade/slashblade_saya");
        CraftingInput sayaInput = CraftingInput.of(2, 2, List.of(customBlueprint.copy(), rodBlueprint,
                od.copy(), od.copy()));
        helper.assertTrue(sayaRecipe.matches(sayaInput, helper.getLevel()), "Saya materials should match");
        ItemStack saya = sayaRecipe.assemble(sayaInput, helper.getLevel().registryAccess());
        PartInstance sayaPart = PartInstance.from(saya, false);
        helper.assertTrue(sayaPart != null && sayaPart.isValid()
                        && sayaPart.getPrimaryMaterial().getId().equals(id("sgex", "od")),
                "Saya must retain its independent od material");

        CraftingInput construction = CraftingInput.of(2, 2, List.of(customBlueprint.copy(),
                new ItemStack(SlashBladeModule.CATALYST_SLASHBLADE.get()), blade, saya));
        CraftingRecipe reconstruction = recipe(helper, "core/reconstruction_parts");
        helper.assertTrue(reconstruction.matches(construction, helper.getLevel()), "Blade, saya and catalyst should assemble");
        ItemStack result = reconstruction.assemble(construction, helper.getLevel().registryAccess());
        PartInstance storedBlade = GearData.getPartOfType(result, PartTypes.MAIN.get());
        PartInstance storedSaya = GearData.getPartOfType(result, PartTypes.ROD.get());
        helper.assertTrue(storedBlade != null && storedSaya != null, "Constructed blade must retain both parts");
        GradeMaterialModifier storedGrade = storedBlade.getPrimaryMaterial().getModifier(MaterialModifiers.GRADE.get());
        helper.assertTrue(storedGrade != null && storedGrade.grade() == MaterialGrade.S,
                "Constructed blade must retain the blade's material grade");
        helper.assertTrue(storedSaya.getPrimaryMaterial().getId().equals(id("sgex", "od")),
                "Constructed blade must retain the saya's material");

        try (SGEXSBRenderContext.Scope ignored = SGEXSBRenderContext.open(result)) {
            SGEXSBRenderContext.enterGroup("blade");
            int bladeColor = SGEXSBRenderContext.applyGroupTint(0xFFFFFFFF);
            SGEXSBRenderContext.leaveGroup();
            SGEXSBRenderContext.enterGroup("sheath");
            int sayaColor = SGEXSBRenderContext.applyGroupTint(0xFFFFFFFF);
            SGEXSBRenderContext.leaveGroup();
            helper.assertTrue(bladeColor != sayaColor, "Blade and sheath must use their own material colors");
        }
        helper.succeed();
    }

    private static CraftingRecipe recipe(GameTestHelper helper, String path) {
        return (CraftingRecipe) helper.getLevel().getRecipeManager().byKey(id("sgex", path)).orElseThrow().value();
    }

    private static ItemStack item(String namespace, String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(id(namespace, path)));
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
