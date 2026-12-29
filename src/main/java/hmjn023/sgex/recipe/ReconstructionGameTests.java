package hmjn023.sgex.recipe;

import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.common.perk.MagicCapacityPerk;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.core.ArcaneArmorCore;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.item.SGEXItems;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.module.compat.fantasyending.FantasyEndingModule;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.registry.SGEXRegistries;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.util.GearData;

import java.util.List;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ReconstructionGameTests {
    private ReconstructionGameTests() {}

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(ReconstructionGameTests.class);
    }

    @GameTest(template = "empty")
    public static void catalystPreservesSourceAndTargetProperties(GameTestHelper helper) {
        helper.assertTrue(SGEXRegistries.RECONSTRUCTION_PART_SERIALIZER.isBound(), "part recipe serializer missing");
        ItemStack source = new ItemStack(Items.DIAMOND_SWORD);
        source.set(DataComponents.CUSTOM_NAME, Component.literal("Reconstructed weapon"));
        source.setDamageValue(12);
        CompoundTag tag = new CompoundTag();
        tag.putString("source_mod_data", "kept");
        source.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        CatalystSmithingRecipe recipe = new CatalystSmithingRecipe(
                Ingredient.of(SGEXItems.RECONSTRUCTION_TEMPLATE.get()), Ingredient.of(Items.DIAMOND_SWORD),
                Ingredient.of(SGEXItems.RECONSTRUCTION_CORE.get()), new ItemStack(Items.STICK), false);
        ItemStack catalyst = recipe.assemble(new SmithingRecipeInput(
                new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()), source,
                new ItemStack(SGEXItems.RECONSTRUCTION_CORE.get())), helper.getLevel().registryAccess());
        ItemStack captured = catalyst.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                ItemContainerContents.EMPTY).copyOne();
        helper.assertTrue(captured.is(Items.DIAMOND_SWORD) && captured.getDamageValue() == 12,
                "catalyst must preserve the original item and its damage");
        ItemStack target = new ItemStack(Items.GOLDEN_SWORD);
        int targetMaxDamage = target.getMaxDamage();
        ReconstructionPayload.inheritCatalyst(catalyst, target);
        helper.assertTrue("Reconstructed weapon".equals(target.getHoverName().getString()), "custom name was lost");
        helper.assertTrue("kept".equals(target.get(DataComponents.CUSTOM_DATA).copyTag().getString("source_mod_data")),
                "native custom data was lost");
        helper.assertTrue(target.getMaxDamage() == targetMaxDamage && target.getDamageValue() == 0,
                "source durability must not replace target durability");
        helper.assertTrue(!target.has(SGEXDataComponents.CATALYST_SOURCE.get()), "source must remain in catalyst only");
        CompoundTag updatedTag = new CompoundTag();
        updatedTag.putString("source_mod_data", "used");
        target.set(DataComponents.CUSTOM_DATA, CustomData.of(updatedTag));
        ItemStack recovered = ReconstructionPayload.recoverCatalyst(target, catalyst);
        ItemStack recoveredSource = recovered.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                ItemContainerContents.EMPTY).copyOne();
        helper.assertTrue("used".equals(recoveredSource.get(DataComponents.CUSTOM_DATA).copyTag()
                .getString("source_mod_data")), "recovery restored stale data after equipment use");
        helper.succeed();
    }
    @GameTest(template = "empty")
    public static void realGearPartsSurviveReconstruction(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        ItemStack catalyst = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("sgex", "catalyst_meka_edge")));
        catalyst.set(DataComponents.CUSTOM_NAME, Component.literal("Original MekaTool"));
        MaterialInstance iron = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "iron")));
        MaterialInstance wood = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "wood")));
        ItemStack main = GearItemSets.SWORD.mainPart().create(iron);
        ItemStack rod = SgItems.ROD.get().create(wood);
        CraftingInput input = CraftingInput.of(3, 1, List.of(catalyst, main, rod));
        ReconstructionPartRecipe recipe = new ReconstructionPartRecipe(CraftingBookCategory.EQUIPMENT);
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "valid gear part assembly should match");
        ItemStack result = recipe.assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(GearData.getConstruction(result).parts().size() == 2, "gear parts were not retained");
        helper.assertTrue("Original MekaTool".equals(result.getHoverName().getString()), "catalyst name was lost");
        ItemStack recovered = result.getOrDefault(SGEXDataComponents.RECONSTRUCTION_CATALYST.get(),
                ItemContainerContents.EMPTY).copyOne();
        helper.assertTrue(ItemStack.isSameItem(recovered, catalyst), "catalyst was not retained for salvaging");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void slashbladePolicySurvivesConfigChanges(GameTestHelper helper) {
        if (!ModList.get().isLoaded("slashblade")) {
            helper.succeed();
            return;
        }
        ItemStack source = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("slashblade", "slashblade")));
        ItemStack blankCatalyst = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("sgex", "catalyst_slashblade")));
        CompoundTag data = new CompoundTag();
        data.putString("independent_blade_data", "preserved");
        source.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        boolean previous = SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get();
        try {
            ItemStack consumed = CatalystSmithingRecipe.buildCatalyst(source, blankCatalyst, true, true);
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(false);
            ItemStack recoveredFull = ReconstructionPayload.recoverCatalyst(source, consumed);
            helper.assertTrue(recoveredFull.getOrDefault(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get(), false),
                    "consuming catalyst must retain full policy after config changes");
            ItemStack recoveredSource = recoveredFull.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                    ItemContainerContents.EMPTY).copyOne();
            helper.assertTrue(!recoveredSource.isEmpty() && "preserved".equals(
                    recoveredSource.get(DataComponents.CUSTOM_DATA).copyTag().getString("independent_blade_data")),
                    "consuming catalyst must not lose captured source data");

            ItemStack appearanceOnly = CatalystSmithingRecipe.buildCatalyst(source, blankCatalyst, true, false);
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(true);
            ItemStack recoveredAppearance = ReconstructionPayload.recoverCatalyst(source, appearanceOnly);
            helper.assertTrue(!recoveredAppearance.getOrDefault(
                    SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get(), true),
                    "non-consuming catalyst must retain its limited policy");
            helper.assertTrue(!recoveredAppearance.has(SGEXDataComponents.CATALYST_SOURCE.get()),
                    "non-consuming catalyst must not gain a full source when config changes");
        } finally {
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fixedRecipesConstructRealGear(GameTestHelper helper) {
        String[][] items = {
                {"mekanism", "meka_edge"}, {"mekanism", "meka_tool"},
                {"slashblade", "reforged_slashblade"}, {"irons_spellbooks", "revival_spellbook"},
                {"tacz", "blitz_gun"}
        };
        for (String[] entry : items) {
            if (!ModList.get().isLoaded(entry[0])) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("sgex", entry[1]);
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "missing reconstructed item: " + id);
            ItemStack constructed = ReconstructionDefaults.construct(new ItemStack(BuiltInRegistries.ITEM.get(id)), List.of());
            helper.assertTrue(!constructed.isEmpty() && !GearData.getConstruction(constructed).parts().isEmpty(),
                    "fixed recipe must construct real material parts: " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void arcaneArmorCoreInheritsSameSlotSpellBonuses(GameTestHelper helper) {
        if (ModList.get().isLoaded("irons_spellbooks")) {
            checkArcaneArmorSource(helper, "irons_spellbooks:pyromancer_helmet");
        }
        if (ModList.get().isLoaded("allthewizardgear")) {
            checkArcaneArmorSource(helper, "allthewizardgear:unobtainium_mage_helmet");
        }
        if (ModList.get().isLoaded("fantasy_ending")) {
            checkArcaneArmorSource(helper, "fantasy_ending:nether_star_helmet");
            checkArcaneArmorSource(helper, "fantasy_ending:dream_shadow_helmet");
            checkFantasyEndingArmorSet(helper);
        }
        helper.succeed();
    }

    private static void checkArcaneArmorSource(GameTestHelper helper, String id) {
        ItemStack source = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        ItemStack core = forgeArcaneArmorCore(helper, source);

        ItemStack helmet = new ItemStack(GearItemSets.HELMET.gearItem());
        ItemStack boots = new ItemStack(GearItemSets.BOOTS.gearItem());
        helper.assertTrue(CoreHelper.installCore(boots, core, CoreInstallMode.PROGRESSION).isEmpty(),
                "A helmet core must reject boots");
        ItemStack installed = CoreHelper.installCore(helmet, core, CoreInstallMode.PROGRESSION).orElseThrow();
        var expected = source.getAttributeModifiers().modifiers().stream()
                .filter(entry -> entry.attribute().unwrapKey().orElseThrow().location().getNamespace().equals("irons_spellbooks"))
                .toList();
        helper.assertTrue(!expected.isEmpty(), "Source must provide real Iron's Spells attributes: " + id);
        helper.assertTrue(installed.getAttributeModifiers().modifiers().containsAll(expected),
                "Armor must inherit the source's spell bonuses: " + id);
        CoreHelper.removeCore(installed, ArcaneArmorCore.FAMILY).orElseThrow();
        helper.assertTrue(installed.getAttributeModifiers().modifiers().stream().noneMatch(expected::contains),
                "Removing the core must remove its spell bonuses");
    }

    @GameTest(template = "empty")
    public static void arcaneArmorCoreInheritsArsThreads(GameTestHelper helper) {
        if (ModList.get().isLoaded("ars_nouveau")) {
            checkArsArmor(helper, "ars_nouveau:arcanist_boots", false);
        }
        if (ModList.get().isLoaded("allthearcanistgear")) {
            checkArsArmor(helper, "allthearcanistgear:unobtainium_boots", true);
        }
        helper.succeed();
    }

    private static void checkArsArmor(GameTestHelper helper, String itemId, boolean arcanistGear) {
        ItemStack source = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId)));
        var component = DataComponentRegistry.ARMOR_PERKS.get();
        var holder = source.get(component).setPerks(List.of(MagicCapacityPerk.INSTANCE));
        source.set(component, holder);
        ItemStack core = forgeArcaneArmorCore(helper, source);
        ItemStack boots = new ItemStack(GearItemSets.BOOTS.gearItem());
        ItemStack converted = CoreHelper.installCore(boots, core, CoreInstallMode.PROGRESSION).orElseThrow();
        helper.assertTrue(holder.equals(converted.get(component))
                        && holder.getSlotsForTier(source).equals(holder.getSlotsForTier(converted)),
                "Arcane armor must preserve the installed thread and original slot layout: " + itemId);
        var mana = source.getAttributeModifiers().modifiers().stream()
                .filter(entry -> entry.attribute().equals(PerkAttributes.MAX_MANA)).map(entry -> entry.modifier()).toList();
        var convertedMana = converted.getAttributeModifiers().modifiers().stream()
                .filter(entry -> entry.attribute().equals(PerkAttributes.MAX_MANA)).map(entry -> entry.modifier()).toList();
        helper.assertTrue(!mana.isEmpty() && convertedMana.containsAll(mana),
                "Converted boots must inherit base and thread mana bonuses: " + itemId);
        if (arcanistGear) {
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemSlot(EquipmentSlot.FEET, converted);
            var fall = NeoForge.EVENT_BUS.post(new LivingFallEvent(player, 20, 1));
            helper.assertTrue(fall.isCanceled() || fall.getDamageMultiplier() == 0 || fall.getDistance() == 0,
                    "Arcanist fall protection must work on the converted boots");
        }
        converted.set(component, holder.setPerks(List.of()));
        var removal = CoreHelper.prepareCoreRemoval(converted).orElseThrow();
        ItemStack recovered = removal.removedCore().get(SGEXDataComponents.CATALYST_SOURCE.get()).copyOne();
        helper.assertTrue(recovered.get(component).getPerks().isEmpty() && !removal.updatedGear().has(component),
                "Core removal must recover the edited threads exactly once");
    }

    private static ItemStack forgeArcaneArmorCore(GameTestHelper helper, ItemStack source) {
        var level = helper.getLevel();
        helper.assertTrue(source.is(ArcaneArmorCore.SOURCES), "Magic armor must be a valid core source: " + source);
        SmithingRecipeInput extraction = new SmithingRecipeInput(
                new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()), source,
                new ItemStack(SGEXItems.RECONSTRUCTION_CORE.get()));
        ItemStack core = level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, extraction, level)
                .orElseThrow().value().assemble(extraction, level.registryAccess());
        helper.assertTrue(core.is(SGEXItems.ARCANE_ARMOR_CORE.get()), "Armor must forge into a magic armor core");
        return core;
    }

    private static void checkFantasyEndingArmorSet(GameTestHelper helper) {
        checkArcaneArmorSource(helper, "fantasy_ending:fantasy_ending_helmet");
        ItemStack source = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("fantasy_ending:fantasy_ending_helmet")));
        ItemStack core = forgeArcaneArmorCore(helper, source);
        ItemStack converted = CoreHelper.installCore(new ItemStack(GearItemSets.HELMET.gearItem()),
                core, CoreInstallMode.PROGRESSION).orElseThrow();
        var inheritedHealth = source.getAttributeModifiers().modifiers().stream()
                .filter(entry -> entry.attribute().equals(Attributes.MAX_HEALTH)).toList();
        helper.assertTrue(!inheritedHealth.isEmpty() && converted.getAttributeModifiers().modifiers().containsAll(inheritedHealth),
                "Fantasy Ending's additional max health must be inherited");

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.HEAD, converted);
        helper.assertTrue(FantasyEndingModule.countRunicShieldPieces(player) == 0,
                "A lone converted piece must not grant the full set bonus");
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse("fantasy_ending:fantasy_ending_chestplate"))));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse("fantasy_ending:fantasy_ending_leggings"))));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse("fantasy_ending:fantasy_ending_boots"))));
        helper.assertTrue(FantasyEndingModule.countRunicShieldPieces(player) == 4
                        && FantasyEndingModule.countLastStandPieces(player) == 4
                        && FantasyEndingModule.countArmorTraitPieces(player, "fantasy_ending_armor") == 4,
                "A complete mixed set must preserve Runic Shield, Last Stand, and cleansing");
        CoreHelper.removeCore(converted, ArcaneArmorCore.FAMILY).orElseThrow();
        helper.assertTrue(FantasyEndingModule.countRunicShieldPieces(player) == 0
                        && FantasyEndingModule.countLastStandPieces(player) == 0,
                "Removing the converted piece's core must break the set bonus");
    }

}
