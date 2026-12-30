package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.item.SGEXItems;
import hmjn023.sgex.registry.SGEXDataComponents;
import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import hmjn023.sgex.module.compat.slashblade.SGEXSBRenderContext;
import hmjn023.sgex.module.compat.slashblade.SlashBladeModule;
import net.minecraft.world.inventory.AnvilMenu;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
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
import net.silentchaos512.gear.setup.GearItemSets;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class SlashBladePartsGameTests {
    private SlashBladePartsGameTests() {}

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(SlashBladePartsGameTests.class);
    }

    static ItemStack craft(GameTestHelper helper, String expected, ItemStack... items) {
        var level = helper.getLevel();
        int width = items.length == 4 ? 2 : Math.min(3, items.length);
        var input = CraftingInput.of(width, items.length / width, List.of(items));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .orElseThrow(() -> new AssertionError("No crafting recipe for " + expected)).value();
        ItemStack output = recipe.assemble(input, level.registryAccess());
        helper.assertTrue(output.is(BuiltInRegistries.ITEM.get(ResourceLocation.parse(
                expected.contains(":") ? expected : "sgex:" + expected))) && !output.isEmpty(),
                "Unexpected result for " + expected + ": " + output);
        if (BuiltInRegistries.ITEM.getKey(items[0].getItem()).getPath().endsWith("_blueprint")) {
            helper.assertTrue(recipe.getRemainingItems(input).get(0).is(items[0].getItem()), "Lost blueprint");
        }
        if (expected.equals("blitz_gun") || expected.equals("reforged_slashblade")) {
            helper.assertTrue(!GearData.getConstruction(output).parts().isEmpty(), "Missing weapon parts");
        }
        return output;
    }

    private static ItemStack core(GameTestHelper helper) {
        var shard = item("minecraft", "amethyst_shard");
        var powder = item("minecraft", "blaze_powder");
        var shell = item("minecraft", "shulker_shell");
        return craft(helper, "reconstruction_core", shard, powder, shard,
                shell, item("silentgear", "azure_electrum_ingot"), shell, shard, powder, shard);
    }

    static ItemStack smith(GameTestHelper helper, ItemStack source, String expected) {
        var paper = item("silentgear", "blueprint_paper");
        var template = craft(helper, "reconstruction_template", ItemStack.EMPTY, paper, ItemStack.EMPTY,
                paper, core(helper), paper, ItemStack.EMPTY, item("minecraft", "diamond"), ItemStack.EMPTY);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = new SmithingMenu(1, player.getInventory());
        int index = 0;
        for (ItemStack stack : List.of(template, source, core(helper))) {
            var slot = menu.getSlot(index++);
            helper.assertTrue(slot.mayPlace(stack), "Smithing slot rejected " + stack);
            slot.set(stack.copy());
        }
        var output = menu.getSlot(SmithingMenu.RESULT_SLOT);
        helper.assertTrue(output.mayPickup(player), "Cannot take " + expected);
        var result = output.remove(1);
        output.onTake(player, result);
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(2).getItem().isEmpty(),
                "Smithing must consume the template and core");
        boolean keep = expected.equals("catalyst_slashblade") && !SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get();
        var remaining = menu.getSlot(SmithingMenu.BASE_SLOT).getItem();
        helper.assertTrue(keep ? remaining.is(source.getItem()) && remaining.getCount() == 1 : remaining.isEmpty(),
                "Wrong source consumption for " + expected + ", remaining: " + remaining);
        helper.assertTrue(result.is(item("sgex", expected).getItem()), "Unexpected catalyst: " + result);
        return result;
    }

    @GameTest(template = "empty")
    public static void refiningUsesUnspentProudSouls(GameTestHelper helper) {
        if (!ModList.get().isLoaded("slashblade")) {
            helper.succeed();
            return;
        }
        var blade = item("sgex", "reforged_slashblade");
        var soul = item("slashblade", "proudsoul");
        var random = helper.getLevel().getRandom();
        BladeStateAccess.of(blade).orElseThrow().setProudSoulCount(100);
        var first = SlashBladeModule.refine(blade, soul, random);
        var state = BladeStateAccess.of(first).orElseThrow();
        int gain = state.getProudSoulCount() - 100;
        state.setProudSoulCount(10);
        var second = SlashBladeModule.refine(first, soul, random);
        int actual = BladeStateAccess.of(second).orElseThrow().getProudSoulCount();
        helper.assertTrue(actual == 10 + gain, "Spent souls restored: " + actual + " expected " + (10 + gain));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void konpakuPreservesHigherEnchantments(GameTestHelper helper) {
        if (!ModList.get().isLoaded("slashblade")) {
            helper.succeed();
            return;
        }
        var sweeping = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SWEEPING_EDGE);
        var blade = item("sgex", "reforged_slashblade");
        blade.enchant(sweeping, sweeping.value().getMaxLevel() + 1);
        var book = item("minecraft", "enchanted_book");
        book.enchant(sweeping, 1);
        var input = CraftingInput.of(3, 1, List.of(blade, item("sgex", "konpaku_core"), book));
        helper.assertTrue(SlashBladeModule.applyKonpaku(input).isEmpty(),
                "A weaker book must not downgrade the blade or consume a core");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blitzGunFromNativeGun(GameTestHelper helper) {
        if (ModList.get().isLoaded("tacz")) {
            var paper = item("silentgear", "blueprint_paper");
            var iron = item("minecraft", "iron_ingot");
            var powder = item("minecraft", "gunpowder");
            var blueprint = craft(helper, "blitz_gun_blueprint", paper, powder, paper, iron, core(helper), iron);
            var source = item("tacz", "modern_kinetic_gun");
            var gun = com.tacz.guns.api.item.IGun.getIGunOrNull(source);
            gun.setGunId(source, id("tacz", "ak47"));
            gun.setCurrentAmmoCount(source, 7);
            var catalyst = smith(helper, source, "catalyst_kinetic_gun");
            var steel = MaterialInstance.of(DataResource.material(id("silentgear", "crimson_steel")));
            var wood = MaterialInstance.of(DataResource.material(id("silentgear", "wood")));
            var result = craft(helper, "blitz_gun", blueprint, catalyst, GearItemSets.SHIELD.mainPart().create(steel),
                    SgItems.ROD.get().create(wood));
            var blitz = com.tacz.guns.api.item.IGun.getIGunOrNull(result);
            helper.assertTrue(id("tacz", "ak47").equals(blitz.getGunId(result))
                    && blitz.getCurrentAmmoCount(result) == 7, "Lost gun ID or ammunition");
            var access = helper.getLevel().registryAccess();
            var optic = item("tacz", "attachment");
            var attachment = com.tacz.guns.api.item.IAttachment.getIAttachmentOrNull(optic);
            attachment.setAttachmentId(optic, id("tacz", "scope_acog_ta31"));
            var scope = com.tacz.guns.api.item.attachment.AttachmentType.SCOPE;
            var mode = com.tacz.guns.api.item.gun.FireMode.SEMI;
            var name = Component.literal("AK test");
            result.set(DataComponents.CUSTOM_NAME, name);
            blitz.setCurrentAmmoCount(result, 3);
            blitz.setBulletInBarrel(result, true);
            blitz.setFireMode(result, mode);
            blitz.installAttachment(access, result, optic);
            var installed = blitz.getAttachment(access, result, scope);
            helper.assertTrue(!installed.isEmpty() && attachment.getAttachmentId(installed)
                    .equals(attachment.getAttachmentId(optic)), "Test scope not installed");
            for (boolean scoped : List.of(true, false)) {
                if (!scoped) blitz.unloadAttachment(access, result, scope);
                var drops = SalvagerChecks.direct(helper, result);
                var recovered = SalvagerChecks.one(helper, drops, catalyst.getItem());
                var original = recovered.get(SGEXDataComponents.CATALYST_SOURCE.get()).copyOne();
                helper.assertTrue(original.is(source.getItem()), "Lost native gun");
                result = craft(helper, "blitz_gun", blueprint, recovered,
                        SalvagerChecks.one(helper, drops, GearItemSets.SHIELD.mainPart()),
                        SalvagerChecks.one(helper, drops, SgItems.ROD.get()));
                for (var stack : List.of(original, result)) {
                    var api = com.tacz.guns.api.item.IGun.getIGunOrNull(stack);
                    var actual = api.getAttachment(access, stack, scope);
                    org.slf4j.LoggerFactory.getLogger("sgex").info(
                            "Gun round trip {} id={} ammo={} chamber={} mode={} optic={} name={}", stack,
                            api.getGunId(stack), api.getCurrentAmmoCount(stack), api.hasBulletInBarrel(stack),
                            api.getFireMode(stack), actual.isEmpty() ? "none" : attachment.getAttachmentId(actual),
                            stack.get(DataComponents.CUSTOM_NAME));
                    helper.assertTrue(api.getCurrentAmmoCount(stack) == 3 && api.hasBulletInBarrel(stack)
                            && id("tacz", "ak47").equals(api.getGunId(stack)) && api.getFireMode(stack) == mode
                            && name.equals(stack.get(DataComponents.CUSTOM_NAME))
                            && (scoped ? ItemStack.matches(installed, actual) : actual.isEmpty()),
                            "Gun payload changed during salvage and reconstruction");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void bladeAndSayaKeepMaterialsAndGrade(GameTestHelper helper) {
        if (!ModList.get().isLoaded("slashblade")) {
            helper.succeed();
            return;
        }
        var paper = item("silentgear", "blueprint_paper");
        var soul = item("slashblade", "proudsoul");
        var customBlueprint = craft(helper, "reforged_slashblade_blueprint", ItemStack.EMPTY, paper, ItemStack.EMPTY,
                soul, core(helper), soul, ItemStack.EMPTY, paper, ItemStack.EMPTY);
        boolean previous = SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get();
        ItemStack catalyst;
        try {
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(true);
            smith(helper, item("slashblade", "slashblade"), "catalyst_slashblade");
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(false);
            catalyst = smith(helper, item("slashblade", "slashblade"), "catalyst_slashblade");
        } finally {
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(previous);
        }
        ItemStack swordBlueprint = item("silentgear", "sword_blueprint");
        ItemStack rodBlueprint = item("silentgear", "rod_blueprint");
        ItemStack etheric = new ItemStack(SGEXItems.ETHERIC_INGOT.get());
        MaterialGrade.S.setGradeOnStack(etheric);
        ItemStack od = new ItemStack(SGEXItems.OD_INGOT.get());

        ItemStack blade = craft(helper, "slashblade_blade", customBlueprint.copy(), swordBlueprint,
                etheric.copy(), etheric.copy());
        PartInstance bladePart = PartInstance.from(blade, false);
        helper.assertTrue(bladePart != null && bladePart.isValid(), "Blade must be a real Silent Gear part");
        helper.assertTrue(bladePart.getPrimaryMaterial().getId().equals(id("sgex", "etheric")),
                "Blade must retain its etheric material");
        GradeMaterialModifier grade = bladePart.getPrimaryMaterial().getModifier(MaterialModifiers.GRADE.get());
        helper.assertTrue(grade != null && grade.grade() == MaterialGrade.S, "Blade must retain S grade");

        ItemStack saya = craft(helper, "slashblade_saya", customBlueprint.copy(), rodBlueprint, od.copy(), od.copy());
        PartInstance sayaPart = PartInstance.from(saya, false);
        helper.assertTrue(sayaPart != null && sayaPart.isValid()
                        && sayaPart.getPrimaryMaterial().getId().equals(id("sgex", "od")),
                "Saya must retain its independent od material");

        var rod = SgItems.ROD.get().create(MaterialInstance.of(DataResource.material(id("silentgear", "wood"))));
        var result = craft(helper, "reforged_slashblade", saya, rod, blade);
        var registry = helper.getLevel().registryAccess().registryOrThrow(
                net.minecraft.core.registries.Registries.ENCHANTMENT);
        var sweeping = registry.getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SWEEPING_EDGE);
        var book = item("minecraft", "enchanted_book");
        book.enchant(sweeping, 1);
        var enhanced = craft(helper, "reforged_slashblade", result.copy(), item("sgex", "konpaku_core"), book);
        helper.assertTrue(enhanced.getEnchantmentLevel(sweeping) == 1 && result.getEnchantmentLevel(sweeping) == 0,
                "Konpaku must transfer enchantments only to the output");
        var refine = new net.neoforged.neoforge.event.AnvilUpdateEvent(result.copy(), soul, "", 0,
                helper.makeMockPlayer(GameType.SURVIVAL));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(refine);
        helper.assertTrue(!refine.getOutput().isEmpty() && SlashBladeModule.getEffectiveRefine(refine.getOutput()) > 0,
                "Proud Soul must refine a blade without a separate core");
        var oldInput = CraftingInput.of(2, 2, List.of(customBlueprint, catalyst, blade, saya));
        helper.assertTrue(helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,
                oldInput, helper.getLevel()).isEmpty(), "Catalyst bypassed Koshirae");
        helper.assertTrue(!SlashBladeModule.hasKoshirae(result), "Fresh blade must not inherit a model");
        helper.assertTrue(GearData.getPartOfType(result, PartTypes.ROD.get()).getPrimaryMaterial()
                .getId().equals(id("silentgear", "wood")), "Missing independent handle");
        PartInstance storedBlade = GearData.getPartOfType(result, PartTypes.MAIN.get());
        PartInstance storedSaya = GearData.getConstruction(result).parts().stream()
                .filter(part -> part.getItem().is(saya.getItem())).findFirst().orElseThrow();
        helper.assertTrue(storedBlade != null && storedSaya != null, "Constructed blade must retain both parts");
        GradeMaterialModifier storedGrade = storedBlade.getPrimaryMaterial().getModifier(MaterialModifiers.GRADE.get());
        helper.assertTrue(storedGrade != null && storedGrade.grade() == MaterialGrade.S,
                "Constructed blade must retain the blade's material grade");
        helper.assertTrue(storedSaya.getPrimaryMaterial().getId().equals(id("sgex", "od")),
                "Constructed blade must retain the saya's material");

        var source = SlashBladeModule.exampleSource(helper.getLevel().registryAccess());
        var sourceState = mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess.of(source).orElseThrow();
        sourceState.setProudSoulCount(100);
        sourceState.setKillCount(42);
        sourceState.setRefine(8);
        var freshState = mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess.of(result).orElseThrow();
        freshState.setProudSoulCount(200);
        freshState.setKillCount(10);
        freshState.setRefine(3);
        var named = SlashBladeModule.bewitchedExample(result, helper.getLevel().registryAccess());
        for (boolean consume : List.of(false, true)) {
            var captured = hmjn023.sgex.recipe.CatalystSmithingRecipe.buildCatalyst(source,
                    item("sgex", "catalyst_slashblade"), true, consume);
            var inherited = SlashBladeModule.applyKoshirae(named, captured);
            var state = mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess.of(inherited).orElseThrow();
            helper.assertTrue(state.getProudSoulCount() == 200 && state.getKillCount() == 42
                    && state.getRefine() == 8 && state.getModel().equals(sourceState.getModel()),
                    "Koshirae lost blade progress or model, consume=" + consume);
            helper.assertTrue(freshState.getKillCount() == 10, "Anvil preview mutated the original blade");
            state.setProudSoulCount(317);
            state.setKillCount(81);
            state.setRefine(12);
            var effect = id("slashblade", "wither_edge");
            state.addSpecialEffect(effect);
            helper.assertTrue(state.hasSpecialEffect(effect), "SE not installed before salvage");
            inherited.set(DataComponents.CUSTOM_NAME, Component.literal("Blade test"));
            inherited.enchant(sweeping, 2);
            var drops = SalvagerChecks.direct(helper, inherited);
            var recovered = SalvagerChecks.one(helper, drops, captured.getItem());
            org.slf4j.LoggerFactory.getLogger("sgex").info(
                    "Blade catalyst consume={} source={} name={} sweep={}", consume,
                    recovered.has(SGEXDataComponents.CATALYST_SOURCE.get()), recovered.get(DataComponents.CUSTOM_NAME),
                    recovered.getEnchantmentLevel(sweeping));
            var forged = craft(helper, "reforged_slashblade", SalvagerChecks.one(helper, drops, saya.getItem()),
                    SalvagerChecks.one(helper, drops, rod.getItem()), SalvagerChecks.one(helper, drops, blade.getItem()));
            var base = SlashBladeModule.bewitchedExample(forged, helper.getLevel().registryAccess());
            var restored = SlashBladeModule.applyKoshirae(base, recovered);
            var check = mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess.of(restored).orElseThrow();
            org.slf4j.LoggerFactory.getLogger("sgex").info(
                    "Blade round trip consume={} model={} texture={} art={} effects={} souls={} kills={} refine={} "
                            + "key={} -> {} name={} -> {} sweep={} -> {}", consume, check.getModel(),
                    check.getTexture(), check.getSlashArtsKey(), check.getSpecialEffects(), check.getProudSoulCount(),
                    check.getKillCount(), check.getRefine(), state.getTranslationKey(), check.getTranslationKey(),
                    inherited.get(DataComponents.CUSTOM_NAME), restored.get(DataComponents.CUSTOM_NAME),
                    inherited.getEnchantmentLevel(sweeping), restored.getEnchantmentLevel(sweeping));
            helper.assertTrue(check.getProudSoulCount() == 317 && check.getKillCount() == 81 && check.getRefine() == 12
                            && check.getModel().equals(state.getModel()) && check.getTexture().equals(state.getTexture())
                            && java.util.Objects.equals(check.getSlashArtsKey(), state.getSlashArtsKey())
                            && check.hasSpecialEffect(effect)
                            && java.util.Set.copyOf(check.getSpecialEffects())
                                    .equals(java.util.Set.copyOf(state.getSpecialEffects())),
                    "Blade payload changed during salvage and reconstruction, consume=" + consume);
        }
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = new AnvilMenu(2, player.getInventory());
        menu.getSlot(0).set(result.copy());
        menu.getSlot(1).set(catalyst.copy());
        helper.assertTrue(menu.getSlot(2).getItem().isEmpty(), "Plain blade accepted Koshirae");
        menu.getSlot(0).set(named);
        var dressed = menu.getSlot(2).getItem();
        helper.assertTrue(!dressed.isEmpty() && SlashBladeModule.hasKoshirae(dressed)
                && GearData.getConstruction(dressed).parts().size() == 3, "Anvil failed Koshirae");

        for (var gear : List.of(result, dressed)) {
            var parts = SalvagerChecks.direct(helper, gear);
            SalvagerChecks.one(helper, parts, blade.getItem());
            SalvagerChecks.one(helper, parts, saya.getItem());
            SalvagerChecks.one(helper, parts, rod.getItem());
            if (gear == dressed) SalvagerChecks.one(helper, parts, catalyst.getItem());
            helper.assertTrue(parts.size() == (gear == dressed ? 4 : 3), "Unexpected Koshirae returns");
        }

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

    static ItemStack item(String namespace, String path) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(id(namespace, path)).orElseThrow());
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
