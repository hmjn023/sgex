package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.block.transmuter.FluidTransmuterBlockEntity;
import hmjn023.sgex.core.CoreDefinition;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.core.EmbossmentTraitData;
import hmjn023.sgex.core.SGEXCoreDefinitions;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.item.SGEXItems;
import hmjn023.sgex.module.compat.curios.ResonanceGauntletItem;
import hmjn023.sgex.module.compat.irons.RevivalSpellbookItem;
import hmjn023.sgex.module.compat.mekanism.MekaEdgeItem;
import hmjn023.sgex.module.compat.slashblade.ReforgedSlashBladeItem;
import hmjn023.sgex.recipe.CatalystSmithingRecipe;
import hmjn023.sgex.recipe.CoreInstallationRecipe;
import hmjn023.sgex.recipe.CoreRemovalRecipe;
import hmjn023.sgex.recipe.CoreSmithingRecipe;
import hmjn023.sgex.trait.SGEXMaterialTraitEffect;
import hmjn023.sgex.trait.SGEXTraitEventHandlers;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.api.traits.TraitActionContext;
import net.silentchaos512.gear.api.traits.TraitInstance;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.gear.trait.Trait;
import net.silentchaos512.gear.item.GearItemSet;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.setup.SgRegistries;
import net.silentchaos512.gear.setup.gear.GearProperties;
import net.silentchaos512.gear.setup.gear.GearTypes;
import net.silentchaos512.gear.util.GearData;
import net.silentchaos512.gear.util.TraitHelper;

import java.util.List;
import java.util.Optional;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class SGEXGameTests {
    private static final List<String> ALL_MATERIALS = List.of(
            "astral", "blazing", "chaotic", "crystal_matrix", "draconic", "draconium",
            "etheric", "infinity", "neutron", "od", "reconstruction", "wyvern"
    );

    private static final List<String> ALL_TRAITS = List.of(
            "afloat", "aftershock", "bedrock_breaker", "blazing_flame", "blazing_fortune",
            "condensing", "cosmic_luck", "cosmic_unbreakable", "deflection", "dense",
            "dragon_force", "dungeon_master", "incomparable", "lacerating", "mekanic",
            "omnipotence", "overcasting", "planetarium", "rebirth", "sassy",
            "skullfire", "soul_rending", "telescope", "transcendental", "unravel"
    );

    private static final List<String> REQUIRED_RECIPES = List.of(
            "core_smithing",
            "core_installation",
            "core_removal",
            "core/embossment_installation"
    );

    private SGEXGameTests() {
    }

    @SubscribeEvent
    public static void onRegisterGameTests(RegisterGameTestsEvent event) {
        event.register(SGEXGameTests.class);
    }

    @GameTest(template = "empty")
    public static void datapackAndRecipeLoading(GameTestHelper helper) {
        for (String matId : ALL_MATERIALS) {
            ResourceLocation id = sgexId(matId);
            helper.assertTrue(
                    SgRegistries.MATERIAL.containsKey(id) && SgRegistries.MATERIAL.get(id) != null,
                    "Missing SGEX material: " + id
            );
        }

        for (String traitId : ALL_TRAITS) {
            ResourceLocation id = sgexId(traitId);
            helper.assertTrue(
                    SgRegistries.TRAIT.containsKey(id) && SgRegistries.TRAIT.get(id) != null,
                    "Missing SGEX trait: " + id
            );
        }

        // Verify blazing harvest tier is diamond
        ItemStack blazingPickaxe = createGear(GearItemSets.PICKAXE, sgexId("blazing"));
        var harvestTier = GearData.getProperties(blazingPickaxe).get(GearProperties.HARVEST_TIER.get());
        helper.assertTrue(
                harvestTier != null && "diamond".equalsIgnoreCase(harvestTier.value().name()),
                "Blazing material should have Diamond harvest tier, got: " + harvestTier
        );

        // Verify chaotic trait level caps (soul_rending Lv.3, lacerating Lv.3)
        ItemStack chaoticSword = createGear(GearItemSets.SWORD, sgexId("chaotic"));
        int soulRending = TraitHelper.getTraitLevel(chaoticSword, DataResource.trait(sgexId("soul_rending")));
        int lacerating = TraitHelper.getTraitLevel(chaoticSword, DataResource.trait(sgexId("lacerating")));
        helper.assertTrue(soulRending == 3, "Chaotic soul_rending should be Lv.3, got: " + soulRending);
        helper.assertTrue(lacerating == 3, "Chaotic lacerating should be Lv.3, got: " + lacerating);

        // Verify recipes in RecipeManager
        RecipeManager recipeManager = helper.getLevel().getRecipeManager();
        for (String recipePath : REQUIRED_RECIPES) {
            ResourceLocation recipeId = sgexId(recipePath);
            Optional<RecipeHolder<?>> holder = recipeManager.byKey(recipeId);
            helper.assertTrue(holder.isPresent(), "Missing recipe in RecipeManager: " + recipeId);
        }

        // Verify catalyst_smithing serializer is registered
        helper.assertTrue(
                BuiltInRegistries.RECIPE_SERIALIZER.containsKey(sgexId("catalyst_smithing")),
                "Missing sgex:catalyst_smithing recipe serializer"
        );

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coreInstallOverwriteRemoveAndSmithing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack boots = createArmor(GearItemSets.BOOTS, ResourceLocation.fromNamespaceAndPath("silentgear", "iron"));

        // 1. Crafting table CoreInstallationRecipe: install embossment_core
        ItemStack emboss1 = new ItemStack(SGEXItems.EMBOSSMENT_CORE.get());
        new EmbossmentTraitData(sgexId("sassy"), 1).writeTo(emboss1);
        CoreInstallationRecipe installRecipe = new CoreInstallationRecipe(CraftingBookCategory.MISC);
        CraftingInput installInput = CraftingInput.of(2, 1, List.of(boots.copy(), emboss1.copy()));
        helper.assertTrue(installRecipe.matches(installInput, level), "CoreInstallationRecipe should match embossment_core");
        ItemStack afterEmboss1 = installRecipe.assemble(installInput, level.registryAccess());
        helper.assertTrue(
                CoreHelper.hasCore(afterEmboss1, SGEXCoreDefinitions.EMBOSSMENT_FAMILY),
                "Installed embossment_core should be present"
        );

        // 2. Same-level overwrite for embossment_core (allowOverwrite = true)
        ItemStack emboss2 = new ItemStack(SGEXItems.EMBOSSMENT_CORE.get());
        new EmbossmentTraitData(sgexId("cosmic_luck"), 1).writeTo(emboss2);
        ItemStack afterEmboss2 = CoreHelper.installCore(afterEmboss1, emboss2, CoreInstallMode.PROGRESSION)
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(!afterEmboss2.isEmpty(), "Should overwrite same-level embossment_core");
        helper.assertTrue(
                CoreEffectHandlers.embossedTrait(afterEmboss2)
                        .map(t -> t.traitId().equals(sgexId("cosmic_luck")))
                        .orElse(false),
                "Overwritten embossment trait should be cosmic_luck"
        );

        // 3. Smithing table CoreSmithingRecipe: install celestial_core (second distinct family on boots)
        ItemStack celestialCore = new ItemStack(SGEXItems.CELESTIAL_CORE.get());
        CoreSmithingRecipe smithingRecipe = new CoreSmithingRecipe();
        SmithingRecipeInput smithingInput = new SmithingRecipeInput(
                new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()),
                afterEmboss2.copy(),
                celestialCore.copy()
        );
        helper.assertTrue(smithingRecipe.matches(smithingInput, level), "CoreSmithingRecipe should match celestial_core");
        ItemStack withMultiple = smithingRecipe.assemble(smithingInput, level.registryAccess());
        helper.assertTrue(
                CoreHelper.getInstalledCores(withMultiple).entries().size() == 2,
                "Boots should hold 2 distinct core families (embossment + celestial)"
        );

        // 4. Progression upgrade via CoreAttachment (draconium Lv.1 -> wyvern Lv.2 -> draconic Lv.3)
        ItemStack sword = createGear(GearItemSets.SWORD, ResourceLocation.fromNamespaceAndPath("silentgear", "iron"));
        CoreAttachment draconiumAtt = attachmentFromDef("draconium_evolved_core");
        CoreAttachment wyvernAtt = attachmentFromDef("wyvern_evolved_core");
        CoreAttachment draconicAtt = attachmentFromDef("draconic_evolved_core");
        ItemStack prog1 = CoreHelper.installCore(sword, draconiumAtt, CoreInstallMode.PROGRESSION).orElse(ItemStack.EMPTY);
        ItemStack prog2 = CoreHelper.installCore(prog1, wyvernAtt, CoreInstallMode.PROGRESSION).orElse(ItemStack.EMPTY);
        ItemStack prog3 = CoreHelper.installCore(prog2, draconicAtt, CoreInstallMode.PROGRESSION).orElse(ItemStack.EMPTY);
        int evolvedLevel = CoreHelper.getInstalledCores(prog3).entries().stream()
                .filter(e -> e.familyId().equals(SGEXCoreDefinitions.EVOLVED_FAMILY))
                .mapToInt(e -> e.level())
                .findFirst()
                .orElse(0);
        helper.assertTrue(evolvedLevel == 3, "Evolved core progression should reach Lv.3, got: " + evolvedLevel);

        // 5. CoreRemovalRecipe removes removable core and returns it in remaining items
        CoreRemovalRecipe removalRecipe = new CoreRemovalRecipe(CraftingBookCategory.MISC);
        CraftingInput removalInput = CraftingInput.of(
                2,
                1,
                List.of(withMultiple.copy(), new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()))
        );
        helper.assertTrue(removalRecipe.matches(removalInput, level), "CoreRemovalRecipe should match removable cores");
        ItemStack removedResult = removalRecipe.assemble(removalInput, level.registryAccess());
        var remaining = removalRecipe.getRemainingItems(removalInput);
        helper.assertTrue(
                CoreHelper.getInstalledCores(removedResult).entries().size() == 1,
                "One removable core should be removed"
        );
        helper.assertTrue(!remaining.get(1).isEmpty(), "Removed core should be returned in remaining items");

        // 6. Non-removable cores on ordinary swords
        for (String nonRemovableId : List.of("overload_core", "override_core")) {
            ItemStack testGear = createGear(GearItemSets.SWORD, ResourceLocation.fromNamespaceAndPath("silentgear", "iron"));
            CoreAttachment attachment = attachmentFromDef(nonRemovableId);
            ItemStack installed = CoreHelper.installCore(testGear, attachment, CoreInstallMode.PROGRESSION)
                    .orElse(ItemStack.EMPTY);
            helper.assertTrue(!installed.isEmpty(), "Should install non-removable core: " + nonRemovableId);
            helper.assertTrue(
                    CoreHelper.prepareCoreRemoval(installed).isEmpty(),
                    "Non-removable core must not be removable: " + nonRemovableId
            );
            CraftingInput nonRemovableInput = CraftingInput.of(
                    2,
                    1,
                    List.of(installed, new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()))
            );
            helper.assertTrue(
                    !removalRecipe.matches(nonRemovableInput, level),
                    "CoreRemovalRecipe must reject non-removable core: " + nonRemovableId
            );
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void embossmentAndGearDataMixin(GameTestHelper helper) {
        ItemStack sword = createGear(GearItemSets.SWORD, ResourceLocation.fromNamespaceAndPath("silentgear", "iron"));
        DataResource<Trait> cosmicUnbreakable = DataResource.trait(sgexId("cosmic_unbreakable"));

        helper.assertTrue(
                TraitHelper.getTraitLevel(sword, cosmicUnbreakable) == 0,
                "Base iron sword should not have cosmic_unbreakable"
        );

        ItemStack embossCore = new ItemStack(SGEXItems.EMBOSSMENT_CORE.get());
        new EmbossmentTraitData(sgexId("cosmic_unbreakable"), 1).writeTo(embossCore);

        ItemStack embossedSword = CoreHelper.installCore(sword, embossCore, CoreInstallMode.PROGRESSION)
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(!embossedSword.isEmpty(), "Embossment core installation should succeed");

        int level = TraitHelper.getTraitLevel(embossedSword, cosmicUnbreakable);
        helper.assertTrue(
                level == 1,
                "GearDataMixin should expose embossed trait via TraitHelper.getTraitLevel, got: " + level
        );

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void workbenchOptionalParts(GameTestHelper helper) {
        var iron = ResourceLocation.parse("silentgear:iron");
        var pick = createGear(GearItemSets.PICKAXE, iron);
        var material = MaterialInstance.of(DataResource.material("diamond"));
        var tip = SgItems.TIP.get().create(material);
        var coating = SgItems.COATING.get().create(MaterialInstance.of(DataResource.material("gold")));
        GearData.addUpgradePart(pick, PartInstance.from(tip));
        GearData.addUpgradePart(pick, PartInstance.from(coating));
        GearData.recalculateGearData(pick, null);
        pick.setDamageValue(pick.getMaxDamage() / 2);
        var first = SalvagerChecks.extract(helper, pick, coating.getItem());
        helper.assertTrue(ItemStack.isSameItemSameComponents(first.output(), coating)
                && GearData.getConstruction(first.gear()).parts().size() == 3
                && first.gear().getDamageValue() > 0, "Lost coating data or repaired the tool");
        var second = SalvagerChecks.extract(helper, first.gear(), tip.getItem());
        helper.assertTrue(ItemStack.isSameItemSameComponents(second.output(), tip)
                && GearData.getConstruction(second.gear()).parts().size() == 2
                && hmjn023.sgex.util.GearExtraction.entries(second.gear()).isEmpty(),
                "Lost tip data or exposed structural parts");

        var leather = MaterialInstance.of(DataResource.material("leather"));
        var boots = createArmor(GearItemSets.BOOTS, iron);
        var lining = SgItems.LINING.get().create(leather);
        GearData.addUpgradePart(boots, PartInstance.from(lining));
        var unlined = SalvagerChecks.extract(helper, boots, lining.getItem());
        helper.assertTrue(ItemStack.isSameItemSameComponents(lining, unlined.output()), "Lost lining");
        var grip = SgItems.GRIP.get().create(leather);
        var binding = SgItems.BINDING.get().create(MaterialInstance.of(DataResource.material("string")));
        var tool = second.gear();
        GearData.addUpgradePart(tool, PartInstance.from(grip));
        GearData.addUpgradePart(tool, PartInstance.from(binding));
        var unbound = SalvagerChecks.extract(helper, tool, binding.getItem());
        var bare = SalvagerChecks.extract(helper, unbound.gear(), grip.getItem());
        helper.assertTrue(ItemStack.isSameItemSameComponents(binding, unbound.output())
                && ItemStack.isSameItemSameComponents(grip, bare.output())
                && GearData.getConstruction(bare.gear()).parts().size() == 2, "Grip or binding changed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void selectiveWorkbenchRecovery(GameTestHelper helper) {
        ItemStack boots = createArmor(GearItemSets.BOOTS, ResourceLocation.fromNamespaceAndPath("silentgear", "iron"));
        ItemStack celestialCore = new ItemStack(SGEXItems.CELESTIAL_CORE.get());
        boots = CoreHelper.installCore(boots, celestialCore, CoreInstallMode.PROGRESSION).orElseThrow();

        ItemStack embossCore = new ItemStack(SGEXItems.EMBOSSMENT_CORE.get());
        new EmbossmentTraitData(sgexId("sassy"), 1).writeTo(embossCore);
        boots = CoreHelper.installCore(boots, embossCore, CoreInstallMode.PROGRESSION).orElseThrow();

        SalvagerChecks.blocked(helper, boots);
        var first = SalvagerChecks.extract(helper, boots, embossCore.getItem());
        helper.assertTrue(EmbossmentTraitData.read(first.output()).orElseThrow().traitId().equals(sgexId("sassy"))
                        && CoreHelper.hasCore(first.gear(), sgexId("celestial")), "Wrong core or lost trait");
        var results = SalvagerChecks.extractThenSalvage(helper, first.gear());
        SalvagerChecks.one(helper, results, celestialCore.getItem());
        helper.assertTrue(results.size() == 2, "Duplicate core after removal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void catalystSmithingCustomDataPreservation(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CatalystSmithingRecipe recipe = new CatalystSmithingRecipe(
                Ingredient.of(SGEXItems.RECONSTRUCTION_TEMPLATE.get()),
                Ingredient.of(Items.NETHERITE_SWORD),
                Ingredient.of(SGEXItems.RECONSTRUCTION_CORE.get()),
                new ItemStack(SGEXItems.RECONSTRUCTION_CORE.get()),
                false
        );

        ItemStack base = new ItemStack(Items.NETHERITE_SWORD);
        CompoundTag customTag = new CompoundTag();
        customTag.putString("sgex_test_tag", "preserved");
        customTag.putInt("sgex_power", 42);
        base.set(DataComponents.CUSTOM_DATA, CustomData.of(customTag));

        SmithingRecipeInput input = new SmithingRecipeInput(
                new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()),
                base,
                new ItemStack(SGEXItems.RECONSTRUCTION_CORE.get())
        );

        helper.assertTrue(recipe.matches(input, level), "CatalystSmithingRecipe should match inputs");
        ItemStack result = recipe.assemble(input, level.registryAccess());
        helper.assertTrue(
                result.is(SGEXItems.RECONSTRUCTION_CORE.get()),
                "Assembled item should be reconstruction_core"
        );
        CustomData resultData = result.get(DataComponents.CUSTOM_DATA);
        helper.assertTrue(resultData != null, "Assembled catalyst should preserve CustomData");
        CompoundTag tag = resultData.copyTag();
        helper.assertTrue(
                "preserved".equals(tag.getString("sgex_test_tag")) && tag.getInt("sgex_power") == 42,
                "Assembled catalyst should retain exact custom tag values, got: " + tag
        );

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void traitEffectsAndRegistrations(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absolutePos(new BlockPos(2, 1, 2)).getCenter());

        // 1. cosmic_unbreakable -> 0 durability damage
        ItemStack infinitySword = createGear(GearItemSets.SWORD, sgexId("infinity"));
        SGEXMaterialTraitEffect unbreakableEffect = new SGEXMaterialTraitEffect(sgexId("cosmic_unbreakable"));
        int remainingDamage = unbreakableEffect.onDurabilityDamage(
                new TraitActionContext(player, TraitInstance.of(DataResource.trait(sgexId("cosmic_unbreakable")), 1), infinitySword),
                50
        );
        helper.assertTrue(remainingDamage == 0, "cosmic_unbreakable should reduce durability damage to 0");

        // TiCEX assigns a distinct Transcendental modifier to each hand and armor slot.
        SGEXMaterialTraitEffect transcendental = new SGEXMaterialTraitEffect(sgexId("transcendental"));
        var heldAttributes = net.minecraft.world.item.component.ItemAttributeModifiers.builder();
        transcendental.onGetAttributeModifiers(new TraitActionContext(player,
                TraitInstance.of(DataResource.trait(sgexId("transcendental")), 1), infinitySword), heldAttributes);
        var heldEntries = heldAttributes.build().modifiers();
        helper.assertTrue(heldEntries.stream().anyMatch(entry -> entry.slot() ==
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                        && heldEntries.stream().anyMatch(entry -> entry.slot() ==
                        net.minecraft.world.entity.EquipmentSlotGroup.OFFHAND),
                "Transcendental weapons must supply distinct mainhand and offhand damage reduction");
        helper.assertTrue(heldEntries.stream().map(entry -> entry.modifier().id()).distinct().count() == heldEntries.size(),
                "Transcendental slot modifiers must not share an id");

        // 2. transcendental is a material trait on infinity armor.
        player.setItemSlot(EquipmentSlot.HEAD, createArmor(GearItemSets.HELMET, sgexId("infinity")));
        player.setItemSlot(EquipmentSlot.CHEST, createArmor(GearItemSets.CHESTPLATE, sgexId("infinity")));
        player.setItemSlot(EquipmentSlot.LEGS, createArmor(GearItemSets.LEGGINGS, sgexId("infinity")));
        player.setItemSlot(EquipmentSlot.FEET, createArmor(GearItemSets.BOOTS, sgexId("infinity")));
        helper.assertTrue(
                SGEXTraitEventHandlers.hasFullTranscendental(player),
                "Player wearing 4 infinity armor pieces should have full transcendental"
        );

        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.setHealth(1.0F);
        var death = new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(
                player, level.damageSources().generic()
        );
        SGEXTraitEventHandlers.onLivingDeath(death);
        helper.assertTrue(death.isCanceled(), "one transcendental armor piece should cancel death");
        helper.assertTrue(player.getHealth() == player.getMaxHealth(), "transcendental should restore full health");

        // TiCEX's Blazing Flame supplies Fire Aspect to weapons, not armor fire immunity.
        SGEXMaterialTraitEffect blazingEffect = new SGEXMaterialTraitEffect(sgexId("blazing_flame"));
        float fireDamage = blazingEffect.onEntityIncomingDamage(
                ItemStack.EMPTY, 1, player, level.damageSources().inFire(), 2.0F, 5.0F
        );
        helper.assertTrue(fireDamage == 2.0F, "unchanged traits must preserve the accumulated damage");
        helper.assertTrue(SGEXTraitEventHandlers.telescopeProtectionScale(0.0F, 1.4F) == 1.0F,
                "Telescope must not reduce damage when there is no enchantment protection");
        float telescopeScale = SGEXTraitEventHandlers.telescopeProtectionScale(10.0F, 1.1F);
        helper.assertTrue(Math.abs(telescopeScale - 14.0F / 15.0F) < 0.0001F,
                "Telescope must scale protection points, not total incoming damage");

        // 4. afloat & dungeon_master fixed bonus
        Zombie target = new Zombie(EntityType.ZOMBIE, level);
        target.setPos(player.position());
        level.addFreshEntity(target);

        Boat boat = new Boat(level, player.getX(), player.getY(), player.getZ());
        level.addFreshEntity(boat);
        player.startRiding(boat, true);
        SGEXMaterialTraitEffect afloatEffect = new SGEXMaterialTraitEffect(sgexId("afloat"));
        float afloatDamage = afloatEffect.onAttackEntity(
                new TraitActionContext(player, TraitInstance.of(DataResource.trait(sgexId("afloat")), 2), infinitySword),
                target,
                10.0F
        );
        helper.assertTrue(
                afloatDamage == 15.0F,
                "afloat while riding should add +5.0 damage (total 15.0), got: " + afloatDamage
        );
        // Compare two hits under identical conditions, without independent Apothic critical rolls.
        BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse("apothic_attributes:crit_chance"))
                .map(player::getAttribute).ifPresent(attribute -> attribute.setBaseValue(0));
        // The native Silent Gear damage event must finish all weapon traits before
        // Deflection bypasses armor. Afloat's +5 must be applied exactly once.
        PartInstance ethericMain = PartInstance.from(GearItemSets.SWORD.mainPart().create(
                MaterialInstance.of(DataResource.material(sgexId("etheric")))));
        PartInstance odRod = PartInstance.from(SgItems.ROD.get().create(
                MaterialInstance.of(DataResource.material(sgexId("od")))));
        ItemStack combinedSword = GearItemSets.SWORD.gearItem().construct(List.of(ethericMain, odRod));
        player.setItemSlot(EquipmentSlot.MAINHAND, combinedSword);
        target.setHealth(20.0F);
        var probe = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(
                target, new net.neoforged.neoforge.common.damagesource.DamageContainer(
                        level.damageSources().playerAttack(player), 3.0F));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(probe);
        float finalAmount = probe.getAmount();
        helper.assertTrue(probe.isCanceled(), "Deflection should replace normal armor-reduced damage");
        helper.assertTrue(finalAmount >= 8.0F && Math.abs(target.getHealth() - (20.0F - finalAmount)) < 0.001F,
                "Deflection must apply the final modified incoming amount exactly once; amount="
                        + finalAmount + ", health=" + target.getHealth());
        target.setHealth(20.0F);
        target.hurt(level.damageSources().playerAttack(player), 3.0F);
        helper.assertTrue(Math.abs(target.getHealth() - (20.0F - finalAmount)) < 0.001F,
                "The actual melee damage path must match the completed trait calculation; amount="
                        + finalAmount + ", health=" + target.getHealth());
        player.stopRiding();

        // Place 3x3 stone roof above player for dungeon_master and wait a few ticks for light updates
        player.setPos(helper.absolutePos(new BlockPos(2, 1, 2)).getCenter());
        BlockPos playerBlockPos = player.blockPosition();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(playerBlockPos.offset(dx, 2, dz), Blocks.STONE.defaultBlockState(), 3);
            }
        }

        helper.runAfterDelay(5, () -> {
            helper.assertTrue(
                    !level.canSeeSky(playerBlockPos),
                    "Player under stone roof should not see sky at " + playerBlockPos
            );
            SGEXMaterialTraitEffect dungeonEffect = new SGEXMaterialTraitEffect(sgexId("dungeon_master"));
            float dungeonDamage = dungeonEffect.onAttackEntity(
                    new TraitActionContext(
                            player,
                            TraitInstance.of(DataResource.trait(sgexId("dungeon_master")), 2),
                            infinitySword
                    ),
                    target,
                    10.0F
            );
            helper.assertTrue(
                    dungeonDamage == 15.0F,
                    "dungeon_master under roof should add +5.0 damage (total 15.0), got: " + dungeonDamage
            );

            // 5. aftershock magic damage (must not crash or recurse)
            SGEXMaterialTraitEffect aftershockEffect = new SGEXMaterialTraitEffect(sgexId("aftershock"));
            float aftershockResult = aftershockEffect.onAttackEntity(
                    new TraitActionContext(
                            player,
                            TraitInstance.of(DataResource.trait(sgexId("aftershock")), 1),
                            infinitySword
                    ),
                    target,
                    6.0F
            );
            helper.assertTrue(aftershockResult == 6.0F, "aftershock should return base damage cleanly");

            // 6. rebirth, overcasting, incomparable, mekanic trait registrations
            for (String traitPath : List.of("rebirth", "overcasting", "incomparable", "mekanic")) {
                Trait trait = SgRegistries.TRAIT.get(sgexId(traitPath));
                helper.assertTrue(trait != null, "Trait should be registered: " + traitPath);
                helper.assertTrue(
                        trait.getEffects().stream().anyMatch(e -> e instanceof SGEXMaterialTraitEffect),
                        "Trait should use SGEXMaterialTraitEffect: " + traitPath
                );
            }

            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void fluidTransmuterBlockAndCapabilities(GameTestHelper helper) {
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, SGEXBlocks.FLUID_TRANSMUTER.get());

        BlockEntity be = helper.getBlockEntity(localPos);
        helper.assertTrue(
                be instanceof FluidTransmuterBlockEntity,
                "Placed fluid_transmuter should create FluidTransmuterBlockEntity"
        );

        BlockPos worldPos = helper.absolutePos(localPos);
        ServerLevel level = helper.getLevel();

        IEnergyStorage energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, worldPos, null);
        helper.assertTrue(energy != null, "FluidTransmuter should expose EnergyStorage capability");
        int received = energy.receiveEnergy(1000, false);
        helper.assertTrue(received > 0, "FluidTransmuter EnergyStorage should accept FE");

        IFluidHandler fluidHandler = level.getCapability(Capabilities.FluidHandler.BLOCK, worldPos, null);
        helper.assertTrue(fluidHandler != null, "FluidTransmuter should expose FluidHandler capability");
        int filled = fluidHandler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(filled >= 0, "FluidTransmuter FluidHandler.fill should execute without error");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void compatItemsInstantiationAndBasics(GameTestHelper helper) {
        // Verify compat item classes are present, loadable, and have valid constructors/modes
        // without instantiating new Item(...) after registry freeze.
        List<Class<?>> compatItemClasses = List.of(
                MekaEdgeItem.class,
                ReforgedSlashBladeItem.class,
                RevivalSpellbookItem.class,
                ResonanceGauntletItem.class
        );
        for (Class<?> clazz : compatItemClasses) {
            helper.assertTrue(
                    Item.class.isAssignableFrom(clazz),
                    "Compat class must extend Item: " + clazz.getName()
            );
        }

        // Verify MekaEdgeItem.Mode enum values and GearType compatibility
        helper.assertTrue(
                MekaEdgeItem.Mode.values().length > 0,
                "MekaEdgeItem.Mode should define at least one mode"
        );

        // If any compat items are registered (when optional mods are loaded), verify their ItemStacks
        for (String id : List.of(
                "meka_edge", "reforged_slashblade", "blitz_gun", "revival_spellbook",
                "resonance_gauntlet"
        )) {
            BuiltInRegistries.ITEM.getOptional(sgexId(id)).ifPresent(item -> {
                ItemStack stack = new ItemStack(item);
                helper.assertTrue(!stack.isEmpty(), "Registered compat item stack should not be empty: " + id);
            });
        }

        for (String id : List.of(
                "mekaplate_helmet", "mekaplate_chestplate", "mekaplate_leggings", "mekaplate_boots",
                "singular_gem_helmet", "singular_gem_chestplate", "singular_gem_leggings", "singular_gem_boots",
                "singular_gem_blueprint"
        )) {
            helper.assertTrue(!BuiltInRegistries.ITEM.containsKey(sgexId(id)),
                    "Removed dedicated armor or blueprint must not be registered: " + id);
        }

        helper.succeed();
    }

    private static CoreAttachment attachmentFromDef(String corePath) {
        CoreDefinition def = SGEXCoreDefinitions.get(sgexId(corePath)).orElseThrow();
        return new CoreAttachment(
                def.coreId(),
                def.familyId(),
                def.level(),
                def.removable(),
                def.recoverable(),
                def.allowOverwrite(),
                DataComponentPatch.EMPTY
        );
    }

    private static ResourceLocation sgexId(String path) {
        return ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
    }

    private static <I extends Item & GearItem> ItemStack createGear(GearItemSet<I> set, ResourceLocation materialId) {
        MaterialInstance mainMat = MaterialInstance.of(DataResource.material(materialId));
        ItemStack mainPartStack = set.mainPart().create(mainMat);
        PartInstance mainPart = PartInstance.from(mainPartStack);

        MaterialInstance rodMat = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "wood")
        ));
        ItemStack rodPartStack = SgItems.ROD.get().create(rodMat);
        PartInstance rodPart = PartInstance.from(rodPartStack);

        return set.gearItem().construct(List.of(mainPart, rodPart));
    }

    private static <I extends Item & GearItem> ItemStack createArmor(GearItemSet<I> set, ResourceLocation materialId) {
        MaterialInstance mainMat = MaterialInstance.of(DataResource.material(materialId));
        ItemStack mainPartStack = set.mainPart().create(mainMat);
        PartInstance mainPart = PartInstance.from(mainPartStack);
        return set.gearItem().construct(List.of(mainPart));
    }
}
