package hmjn023.sgex.recipe;

import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.common.perk.MagicCapacityPerk;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.compat.psi.PsiModule;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.silentchaos512.gear.gear.part.PartInstance;
import hmjn023.sgex.core.ArcaneArmorCore;
import hmjn023.sgex.gametest.SalvagerChecks;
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
        helper.assertTrue(SGEXRegistries.RECONSTRUCTION_SHAPELESS_SERIALIZER.isBound(),
                "part recipe serializer missing");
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
        ItemStack catalyst = CatalystSmithingRecipe.buildCatalyst(
                new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mekanism:meka_tool"))),
                new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("sgex:catalyst_meka_tool"))), false);
        var source = catalyst.get(SGEXDataComponents.CATALYST_SOURCE.get()).copyOne();
        source.set(DataComponents.CUSTOM_NAME, Component.literal("Original MekaTool"));
        catalyst = CatalystSmithingRecipe.buildCatalyst(source, new ItemStack(catalyst.getItem()), false);
        MaterialInstance iron = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "iron")));
        MaterialInstance wood = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "wood")));
        ItemStack main = GearItemSets.SWORD.mainPart().create(iron);
        ItemStack rod = SgItems.ROD.get().create(wood);
        CraftingInput input = CraftingInput.of(3, 1, List.of(catalyst, main, rod));
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value();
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
    public static void reconstructionPrerequisites(GameTestHelper helper) {
        var iron = MaterialInstance.of(DataResource.material("iron"));
        var blade = GearItemSets.SWORD.mainPart().create(iron);
        var rod = SgItems.ROD.get().create(MaterialInstance.of(DataResource.material("wood")));
        var sword = GearItemSets.SWORD.gearItem().construct(List.of(PartInstance.from(blade), PartInstance.from(rod)));
        var helmet = GearItemSets.HELMET.gearItem().construct(List.of(
                PartInstance.from(GearItemSets.HELMET.mainPart().create(iron))));
        if (ModList.get().isLoaded("draconicevolution")) {
            var first = stack("sgex:draconium_evolved_core");
            helper.assertTrue(craft(helper, helmet, first).isEmpty(), "Evolved helmet");
            var gear = sword;
            for (String tier : List.of("draconium", "wyvern", "draconic", "chaotic")) {
                var core = stack("sgex:" + tier + "_evolved_core");
                gear = craft(helper, gear, core);
                helper.assertTrue(!gear.isEmpty() && craft(helper, gear, core).isEmpty(), "Evolved tier " + tier);
            }
        }
        if (ModList.get().isLoaded("projecte")) {
            var dark = stack("sgex:dark_cluster_core");
            var red = stack("sgex:red_cluster_core");
            var upgraded = craft(helper, sword, dark);
            helper.assertTrue(craft(helper, sword, red).isEmpty() && craft(helper, upgraded, dark).isEmpty()
                    && !craft(helper, upgraded, red).isEmpty(), "Dark then Red Cluster required");
        }
        if (ModList.get().isLoaded("slashblade")) {
            for (String id : List.of("koshirae_core", "konpaku_core", "hidden_proud_core")) {
                helper.assertTrue(craft(helper, sword, stack("sgex:" + id)).isEmpty(), "Ordinary sword accepted " + id);
            }
        }
        if (ModList.get().isLoaded("mekanism")) {
            helper.assertTrue(craft(helper, helmet, stack("sgex:mekanic_core")).isEmpty(), "Generic armor bypass");
            var tool = CatalystSmithingRecipe.buildCatalyst(stack("mekanism:meka_tool"),
                    stack("sgex:catalyst_meka_tool"), false);
            helper.assertTrue(craft(helper, blade, tool).isEmpty(), "MekaEdge without rod");
            helper.assertTrue(craft(helper, blade, rod, stack("sgex:catalyst_meka_edge")).isEmpty(), "Cheap catalyst");
            var paxel = craft(helper, GearItemSets.PAXEL.mainPart().create(iron), rod, tool);
            helper.assertTrue(paxel.is(stack("sgex:meka_tool").getItem())
                    && GearData.getConstruction(paxel).parts().size() == 2, "Paxel parts missing");
            hmjn023.sgex.gametest.RealMekanismCompatChecks.verifyRebuilt(helper, paxel);
            hmjn023.sgex.gametest.RealMekanismCompatChecks.verifyRebuilt(helper, craft(helper, blade, rod, tool));
        }
        if (ModList.get().isLoaded("irons_spellbooks")) {
            var book = CatalystSmithingRecipe.buildCatalyst(stack("irons_spellbooks:wimpy_spell_book"),
                    stack("sgex:catalyst_irons_spellbook"), false);
            helper.assertTrue(craft(helper, stack("sgex:revival_spellbook_blueprint"), book, blade).isEmpty(),
                    "Spellbook without plate and binding");
            helper.assertTrue(craft(helper, sword, book).isEmpty() && craft(helper, helmet, book).isEmpty()
                    && CoreHelper.attachmentFor(book).isEmpty(), "Spellbook catalyst still installs as a core");
            var input = new SmithingRecipeInput(new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()), sword, book);
            helper.assertTrue(helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMITHING, input,
                    helper.getLevel()).isEmpty(), "Overcasting still installable via smithing");
            var old = new hmjn023.sgex.data.CoreAttachment(ResourceLocation.parse("sgex:catalyst_irons_spellbook"),
                    ResourceLocation.parse("sgex:overcasting"), 1, false, false, false, book.getComponentsPatch());
            var legacy = sword.copy();
            legacy.set(SGEXDataComponents.CORES.get(), new hmjn023.sgex.data.InstalledCores(List.of(old)));
            helper.assertTrue(net.silentchaos512.gear.util.TraitHelper.getTraitLevel(legacy,
                    DataResource.trait(old.familyId())) == 0 && !CoreHelper.hasCore(legacy, old.familyId()),
                    "Retired Overcasting still active");
            helper.assertTrue(!hmjn023.sgex.util.GearExtraction.blocksSalvage(legacy)
                            && hmjn023.sgex.util.GearExtraction.entries(legacy).isEmpty(),
                    "Retired catalyst must not require a workbench");
            var outputs = SalvagerChecks.extractThenSalvage(helper, legacy);
            helper.assertTrue(outputs.size() == 3 && ItemStack.isSameItemSameComponents(book,
                    SalvagerChecks.one(helper, outputs, book.getItem())), "Legacy catalyst lost or duplicated");
        }
        if (ModList.get().isLoaded("curios")) {
            var ingot = new ItemStack(Items.IRON_INGOT);
            var glove = craft(helper, ingot, ingot, ingot, ingot, stack("sgex:exhausted_glove"),
                    ingot, ingot, ingot, ingot);
            helper.assertTrue(glove.is(stack("sgex:resonance_gauntlet").getItem())
                    && GearData.getConstruction(glove).parts().getFirst().getMaterials().contains(iron),
                    "Gauntlet lost its material");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void workbenchRecipe(GameTestHelper helper) {
        var iron = new ItemStack(Items.IRON_INGOT);
        var copper = new ItemStack(Items.COPPER_INGOT);
        var base = new ItemStack(Items.POLISHED_DEEPSLATE);
        var bench = craft(helper, iron, new ItemStack(Items.SHEARS), iron,
                copper, new ItemStack(Items.CRAFTING_TABLE), copper, base, ItemStack.EMPTY, base);
        helper.assertTrue(bench.is(stack("sgex:gear_workbench").getItem()), "Workbench is not craftable");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void workbenchRepeatedCores(GameTestHelper helper) {
        var iron = MaterialInstance.of(DataResource.material("iron"));
        var armor = GearItemSets.HELMET.gearItem().construct(List.of(
                PartInstance.from(GearItemSets.HELMET.mainPart().create(iron))));
        var sword = GearItemSets.SWORD.gearItem().construct(List.of(
                PartInstance.from(GearItemSets.SWORD.mainPart().create(iron))));
        if (ModList.get().isLoaded("botania")) repeat(helper, armor, "nectar_core", 4);
        if (ModList.get().isLoaded("avaritia")) repeat(helper, sword, "eternity_core", 3);
        if (ModList.get().isLoaded("fantasy_ending")) {
            repeat(helper, sword, "fantasy_ending_damage_core", 5);
            var crowded = repeat(helper, sword, "fade_power_core", 5);
            if (ModList.get().isLoaded("psi") && ModList.get().isLoaded("avaritia")) {
                for (String id : List.of("sgex:fantasy_ending_damage_core", "sgex:eternity_core",
                        "sgex:psionizing_radiation_core", "psi:cad_socket_basic")) {
                    int levels = switch (id) {
                        case "sgex:eternity_core" -> 3;
                        case "sgex:psionizing_radiation_core" -> 1;
                        default -> 5;
                    };
                    for (int i = 0; i < levels; i++) {
                        crowded = CoreHelper.installCore(crowded, stack(id), CoreInstallMode.PROGRESSION).orElseThrow();
                    }
                }
                var recovered = SalvagerChecks.extractThenSalvage(helper, crowded);
                helper.assertTrue(recovered.size() == 20, "Workbench lost parts beyond 18 outputs");
            }
        }
        if (ModList.get().isLoaded("ars_nouveau")) {
            var threaded = repeat(helper, armor, "alterative_core", 3);
            var holder = new com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder().setTier(2);
            threaded.set(DataComponentRegistry.ARMOR_PERKS.get(), holder.setPerks(List.of(MagicCapacityPerk.INSTANCE)));
            helper.assertTrue(CoreHelper.prepareCoreRemoval(threaded).isEmpty(), "Threaded core was removable");
            var outputs = SalvagerChecks.extractThenSalvage(helper, threaded);
            SalvagerChecks.one(helper, outputs, stack("ars_nouveau:thread_magic_capacity").getItem());
            helper.assertTrue(outputs.size() == 5, "Unexpected Alterative salvage");
        }
        helper.succeed();
    }

    private static ItemStack repeat(GameTestHelper helper, ItemStack gear, String id, int count) {
        var core = stack("sgex:" + id);
        for (int i = 0; i < count; i++) {
            gear = CoreHelper.installCore(gear, core, CoreInstallMode.PROGRESSION).orElseThrow();
        }
        var outputs = SalvagerChecks.extractThenSalvage(helper, gear);
        helper.assertTrue(outputs.stream().filter(out -> out.is(core.getItem())).mapToInt(ItemStack::getCount).sum()
                == count && outputs.size() == count + 1, "Wrong recovery count for " + id);
        var rest = gear;
        for (int i = 0; i < count; i++) {
            var removal = CoreHelper.prepareCoreRemoval(rest).orElseThrow();
            helper.assertTrue(removal.removedCore().getCount() == 1, "Invalid template return " + id);
            rest = removal.updatedGear();
        }
        helper.assertTrue(CoreHelper.prepareCoreRemoval(rest).isEmpty(), "Extra level " + id);
        return gear;
    }

    @GameTest(template = "empty")
    public static void socketProgression(GameTestHelper helper) {
        if (ModList.get().isLoaded("psi")) {
            var gear = new ItemStack(GearItemSets.HELMET.gearItem());
            var socket = stack("psi:cad_socket_basic");
            helper.assertTrue(craft(helper, gear, socket).isEmpty(), "Socket without prerequisite");
            gear = craft(helper, gear, stack("sgex:psionizing_radiation_core"));
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            for (int count = 1; count <= 6; count++) {
                helper.assertTrue(PsiModule.socketCount(gear) == count, "Wrong socket count " + count);
                if (count == 6) {
                    var remaining = gear;
                    for (int slots = 5; slots > 0; slots--) {
                        var removal = CoreHelper.prepareCoreRemoval(remaining).orElseThrow();
                        remaining = removal.updatedGear();
                        helper.assertTrue(removal.removedCore().is(socket.getItem())
                                && removal.removedCore().getCount() == 1 && PsiModule.socketCount(remaining) == slots,
                                "Return one non-stackable extension per template before the Psi core");
                    }
                }
                var event = new AnvilUpdateEvent(gear, socket, "", 0, player);
                NeoForge.EVENT_BUS.post(event);
                gear = craft(helper, gear, socket);
                helper.assertTrue(ItemStack.isSameItemSameComponents(gear, event.getOutput()), "Socket paths differ");
            }
            helper.assertTrue(gear.isEmpty(), "Seventh socket");
        }
        helper.succeed();
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow());
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... items) {
        int width = Math.min(3, items.length);
        var input = CraftingInput.of(width, items.length / width, List.of(items));
        var level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty")
    public static void arcaneArmorCoreInheritsSameSlotSpellBonuses(GameTestHelper helper) {
        var blank = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("sgex:arcane_armor_core")));
        var helmet = new ItemStack(GearItemSets.HELMET.gearItem());
        helper.assertTrue(CoreHelper.installCore(helmet, blank, CoreInstallMode.PROGRESSION).isEmpty(),
                "An arcane armor core without a source must be rejected safely");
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
        var iron = MaterialInstance.of(DataResource.material("iron"));
        var plates = GearItemSets.BOOTS.mainPart().create(iron);
        ItemStack boots = GearItemSets.BOOTS.gearItem().construct(List.of(PartInstance.from(plates)));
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
        var outputs = SalvagerChecks.extractThenSalvage(helper, converted);
        SalvagerChecks.one(helper, outputs, plates.getItem());
        var returned = SalvagerChecks.one(helper, outputs, core.getItem());
        var rebuilt = CoreHelper.installCore(boots, returned, CoreInstallMode.PROGRESSION).orElseThrow();
        helper.assertTrue(outputs.size() == 2 && holder.equals(rebuilt.get(component)),
                "Thread changed during salvage and reinstallation");
        converted.set(component, holder.setPerks(List.of()));
        var cleared = SalvagerChecks.one(helper, SalvagerChecks.extractThenSalvage(helper, converted), core.getItem());
        helper.assertTrue(cleared.get(SGEXDataComponents.CATALYST_SOURCE.get()).copyOne()
                .get(component).getPerks().isEmpty(), "Removed thread reappeared after salvage");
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
