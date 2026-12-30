package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import net.minecraft.core.registries.BuiltInRegistries;
import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.core.EmbossmentTraitData;
import hmjn023.sgex.core.SGEXEmbossmentInstallationRecipe;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.item.SGEXItems;
import hmjn023.sgex.module.compat.apotheosis.ApotheosisModule;
import hmjn023.sgex.module.compat.botania.BotaniaModule;
import hmjn023.sgex.module.compat.cctweaked.CCTweakedModule;
import hmjn023.sgex.module.compat.create.CreateModule;
import hmjn023.sgex.module.compat.curios.CuriosModule;
import hmjn023.sgex.module.compat.curios.HomingGearProjectile;
import hmjn023.sgex.module.compat.curios.ResonanceGauntletItem;
import hmjn023.sgex.module.compat.draconicevolution.DraconicEvolutionModule;
import hmjn023.sgex.module.compat.fantasyending.FantasyEndingModule;
import hmjn023.sgex.module.compat.irons.IronsSpellbookModule;
import hmjn023.sgex.module.compat.mekanism.MekaEdgeItem;
import hmjn023.sgex.module.compat.mekanism.MekanismModule;
import hmjn023.sgex.module.compat.projecte.ProjectEModule;
import hmjn023.sgex.module.compat.slashblade.SlashBladeModule;
import hmjn023.sgex.module.compat.tacz.TaCZModule;
import hmjn023.sgex.recipe.CoreInstallationRecipe;
import hmjn023.sgex.recipe.CoreRemovalRecipe;
import hmjn023.sgex.recipe.CoreSmithingRecipe;
import hmjn023.sgex.recipe.CatalystSmithingRecipe;
import hmjn023.sgex.util.CoreHelper;
import io.redspace.ironsspellbooks.api.events.SpellDamageEvent;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.setup.gear.GearProperties;
import net.silentchaos512.gear.util.GearData;
import net.silentchaos512.gear.util.TraitHelper;

import java.util.Collections;
import java.util.List;

/**
 * End-to-end GameTests for actual crafting, combinations, and runtime gameplay functionality
 * across core SGEX mechanics and all compat modules.
 */
@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class SGEXIntegrationGameTests {
    private SGEXIntegrationGameTests() {
    }

    private static final class HealTrackingPlayer extends Player {
        private final java.util.List<Float> requestedHealing = new java.util.ArrayList<>();

        private HealTrackingPlayer(ServerLevel level) {
            super(level, BlockPos.ZERO, 0.0F,
                    new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "sgex-will-test"));
        }

        @Override
        public void heal(float amount) {
            requestedHealing.add(amount);
            super.heal(amount);
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }

        @Override
        public boolean isLocalPlayer() {
            return true;
        }
    }

    @SubscribeEvent
    public static void onRegisterGameTests(RegisterGameTestsEvent event) {
        event.register(SGEXIntegrationGameTests.class);
    }

    private static ResourceLocation sgexId(String path) {
        return ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
    }

    private static ItemStack buildSword(String matPath) {
        MaterialInstance mainMat = MaterialInstance.of(DataResource.material(sgexId(matPath)));
        PartInstance mainPart = PartInstance.from(GearItemSets.SWORD.mainPart().create(mainMat));
        MaterialInstance rodMat = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "wood")));
        PartInstance rodPart = PartInstance.from(SgItems.ROD.get().create(rodMat));
        return GearItemSets.SWORD.gearItem().construct(List.of(mainPart, rodPart));
    }

    private static ItemStack buildBoots(String matPath) {
        MaterialInstance mainMat = MaterialInstance.of(DataResource.material(sgexId(matPath)));
        PartInstance mainPart = PartInstance.from(GearItemSets.BOOTS.mainPart().create(mainMat));
        return GearItemSets.BOOTS.gearItem().construct(List.of(mainPart));
    }

    private static ItemStack buildHelmet(String matPath) {
        MaterialInstance mainMat = MaterialInstance.of(DataResource.material(sgexId(matPath)));
        PartInstance mainPart = PartInstance.from(GearItemSets.HELMET.mainPart().create(mainMat));
        return GearItemSets.HELMET.gearItem().construct(List.of(mainPart));
    }

    private static ItemStack buildChestplate(String matPath) {
        MaterialInstance mainMat = MaterialInstance.of(DataResource.material(sgexId(matPath)));
        PartInstance mainPart = PartInstance.from(GearItemSets.CHESTPLATE.mainPart().create(mainMat));
        return GearItemSets.CHESTPLATE.gearItem().construct(List.of(mainPart));
    }

    /** 1. Actual crafting recipes: template duplication, alloy blocks/ingots, core install/remove */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void craftingCoreAndTemplateAssembly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var rm = level.getRecipeManager();
        var access = level.registryAccess();

        // 1a. Template duplication recipe (center = silentgear:azure_electrum_ingot per recipe spec)
        Item azureElectrum = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("silentgear", "azure_electrum_ingot"));
        CraftingInput dupInput = CraftingInput.of(3, 3, List.of(
                new ItemStack(Items.DIAMOND), new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()), new ItemStack(Items.DIAMOND),
                new ItemStack(Items.DIAMOND), new ItemStack(azureElectrum), new ItemStack(Items.DIAMOND),
                new ItemStack(Items.DIAMOND), new ItemStack(Items.DIAMOND), new ItemStack(Items.DIAMOND)
        ));
        var dupRecipe = rm.getRecipeFor(RecipeType.CRAFTING, dupInput, level);
        helper.assertTrue(dupRecipe.isPresent(), "Reconstruction template duplication recipe should match");
        ItemStack dupOut = dupRecipe.get().value().assemble(dupInput, access);
        helper.assertTrue(dupOut.is(SGEXItems.RECONSTRUCTION_TEMPLATE.get()) && dupOut.getCount() == 2,
                "Template duplication should yield 2 templates, got: " + dupOut);

        // 1b. Etheric ingot -> block -> 9 ingots round-trip
        CraftingInput blockInput = CraftingInput.of(3, 3, Collections.nCopies(9, new ItemStack(SGEXItems.ETHERIC_INGOT.get())));
        var blockRecipe = rm.getRecipeFor(RecipeType.CRAFTING, blockInput, level);
        helper.assertTrue(blockRecipe.isPresent(), "Etheric block recipe should match");
        ItemStack ethericBlock = blockRecipe.get().value().assemble(blockInput, access);
        helper.assertTrue(ethericBlock.is(SGEXBlocks.ETHERIC_BLOCK.asItem()), "Should craft etheric_block");

        CraftingInput backInput = CraftingInput.of(1, 1, List.of(ethericBlock));
        var backRecipe = rm.getRecipeFor(RecipeType.CRAFTING, backInput, level);
        helper.assertTrue(backRecipe.isPresent(), "Etheric ingots_from_block recipe should match");
        ItemStack backIngots = backRecipe.get().value().assemble(backInput, access);
        helper.assertTrue(backIngots.is(SGEXItems.ETHERIC_INGOT.get()) && backIngots.getCount() == 9,
                "Should unpack back to 9 etheric ingots");

        // 1c. CoreInstallationRecipe + CoreRemovalRecipe via crafting grid (celestial_core is boots-only per spec)
        ItemStack boots = buildBoots("astral");
        CoreInstallationRecipe installRecipe = new CoreInstallationRecipe(CraftingBookCategory.MISC);
        CraftingInput installInput = CraftingInput.of(2, 1, List.of(boots, new ItemStack(SGEXItems.CELESTIAL_CORE.get())));
        helper.assertTrue(installRecipe.matches(installInput, level), "CoreInstallationRecipe should match boots + celestial_core");
        ItemStack installed = installRecipe.assemble(installInput, access);
        helper.assertTrue(CoreHelper.hasCore(installed, sgexId("celestial")),
                "Assembled boots should contain celestial core");

        CoreRemovalRecipe removalRecipe = new CoreRemovalRecipe(CraftingBookCategory.MISC);
        CraftingInput removeInput = CraftingInput.of(2, 1, List.of(installed, new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get())));
        helper.assertTrue(removalRecipe.matches(removeInput, level), "CoreRemovalRecipe should match");
        ItemStack stripped = removalRecipe.assemble(removeInput, access);
        helper.assertTrue(!CoreHelper.hasCore(stripped, sgexId("celestial")),
                "Removed boots should no longer have celestial core");
        var remaining = removalRecipe.getRemainingItems(removeInput);
        helper.assertTrue(remaining.stream().anyMatch(s -> s.is(SGEXItems.CELESTIAL_CORE.get())),
                "CoreRemovalRecipe should return removed celestial_core in remaining items");

        helper.succeed();
    }

    /** 2. Smithing progression (Draconium -> Chaotic) + Embossment crafting combo */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void smithingCoreAndEmbossmentCombo(GameTestHelper helper) {
        if (!ModList.get().isLoaded("draconicevolution")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        var access = level.registryAccess();

        ItemStack sword = buildSword("etheric");
        CoreSmithingRecipe smithing = new CoreSmithingRecipe();

        // Step 1: Install Draconium Evolved Core (Lv 1) via Smithing Table
        SmithingRecipeInput step1 = new SmithingRecipeInput(
                new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()),
                sword,
                new ItemStack(DraconicEvolutionModule.DRACONIUM_EVOLVED_CORE.get())
        );
        helper.assertTrue(smithing.matches(step1, level), "Smithing should accept Draconium Evolved Core");
        ItemStack lv1 = smithing.assemble(step1, access);

        // Step 2: Skipping directly Lv.1 -> Lv.4 must be rejected; sequential Lv.1 -> Lv.2 -> Lv.3 -> Lv.4 must succeed
        SmithingRecipeInput skipInput = new SmithingRecipeInput(
                new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()),
                lv1,
                new ItemStack(DraconicEvolutionModule.CHAOTIC_EVOLVED_CORE.get())
        );
        helper.assertTrue(!smithing.matches(skipInput, level), "Smithing should reject skipping tiers Lv.1 -> Lv.4");

        SmithingRecipeInput step2 = new SmithingRecipeInput(
                new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()),
                lv1,
                new ItemStack(DraconicEvolutionModule.WYVERN_EVOLVED_CORE.get())
        );
        helper.assertTrue(smithing.matches(step2, level), "Smithing should allow Lv.1 -> Lv.2 Wyvern");
        ItemStack lv2 = smithing.assemble(step2, access);

        SmithingRecipeInput step3 = new SmithingRecipeInput(
                new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()),
                lv2,
                new ItemStack(DraconicEvolutionModule.DRACONIC_EVOLVED_CORE.get())
        );
        helper.assertTrue(smithing.matches(step3, level), "Smithing should allow Lv.2 -> Lv.3 Draconic");
        ItemStack lv3 = smithing.assemble(step3, access);

        SmithingRecipeInput step4 = new SmithingRecipeInput(
                new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()),
                lv3,
                new ItemStack(DraconicEvolutionModule.CHAOTIC_EVOLVED_CORE.get())
        );
        helper.assertTrue(smithing.matches(step4, level), "Smithing should allow Lv.3 -> Lv.4 Chaotic");
        ItemStack lv4 = smithing.assemble(step4, access);
        int evolvedLevel = CoreHelper.getInstalledCores(lv4).entries().stream()
                .filter(c -> c.familyId().getPath().equals("evolved"))
                .mapToInt(c -> c.level())
                .max()
                .orElse(0);
        helper.assertTrue(evolvedLevel == 4, "Evolved core should be upgraded to Lv.4, got: " + evolvedLevel);

        // Step 3: Embossment crafting combo (sword + embossment_core + diamond + infinity sword blade part with traits)
        ItemStack bladePart = GearItemSets.SWORD.mainPart().create(MaterialInstance.of(DataResource.material(sgexId("infinity"))));
        SGEXEmbossmentInstallationRecipe embossRecipe = new SGEXEmbossmentInstallationRecipe(CraftingBookCategory.MISC);
        CraftingInput embossInput = CraftingInput.of(2, 2, List.of(
                lv4,
                new ItemStack(SGEXItems.EMBOSSMENT_CORE.get()),
                new ItemStack(Items.DIAMOND),
                bladePart
        ));
        helper.assertTrue(embossRecipe.matches(embossInput, level), "Embossment crafting combo should match");
        ItemStack embossed = embossRecipe.assemble(embossInput, access);
        helper.assertTrue(CoreHelper.hasCore(embossed, sgexId("embossment")),
                "Embossed sword should have embossment core");
        int embossedLevel = net.silentchaos512.gear.util.TraitHelper.getTraitLevel(embossed, DataResource.trait(sgexId("omnipotence")));
        helper.assertTrue(embossedLevel > 0,
                "GearDataMixin should expose embossed infinity trait via TraitHelper, got: " + embossedLevel);

        helper.succeed();
    }

    /** 3. Apotheosis: Overload (conflicting enchants), Override (over-cap enchant), non-removable rule */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void apotheosisAnvilOverloadAndOverride(GameTestHelper helper) {
        if (!ModList.get().isLoaded("apotheosis")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var enchantRegistry = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var sharpness = enchantRegistry.getHolderOrThrow(Enchantments.SHARPNESS);
        var smite = enchantRegistry.getHolderOrThrow(Enchantments.SMITE);

        ItemStack sword = buildSword("astral");
        sword = CoreHelper.installCore(sword, new ItemStack(ApotheosisModule.OVERLOAD_CORE.get()), CoreInstallMode.PROGRESSION).orElseThrow();
        sword = CoreHelper.installCore(sword, new ItemStack(ApotheosisModule.OVERRIDE_CORE.get()), CoreInstallMode.PROGRESSION).orElseThrow();
        sword.enchant(sharpness, 5);

        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        stored.set(smite, 5);
        stored.set(sharpness, 10);
        book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());

        AnvilUpdateEvent anvilEvent = new AnvilUpdateEvent(sword, book, "", 0, player);
        NeoForge.EVENT_BUS.post(anvilEvent);
        ItemStack out = anvilEvent.getOutput();
        helper.assertTrue(!out.isEmpty(), "Apotheosis AnvilUpdateEvent should produce enchanted output");
        helper.assertTrue(out.getEnchantmentLevel(smite) == 5,
                "Overload core should allow conflicting Smite V alongside Sharpness, got: " + out.getEnchantmentLevel(smite));
        helper.assertTrue(out.getEnchantmentLevel(sharpness) == 11,
                "Override core should combine Sharpness V + X to XI, got: " + out.getEnchantmentLevel(sharpness));

        ItemStack weakerBook = new ItemStack(Items.ENCHANTED_BOOK);
        weakerBook.enchant(sharpness, 5);
        AnvilUpdateEvent downgrade = new AnvilUpdateEvent(out.copy(), weakerBook, "", 0, player);
        NeoForge.EVENT_BUS.post(downgrade);
        helper.assertTrue(downgrade.getOutput().isEmpty(), "Override must not downgrade Sharpness XI with V");

        ItemStack overrideOnly = buildSword("astral");
        overrideOnly = CoreHelper.installCore(overrideOnly, new ItemStack(ApotheosisModule.OVERRIDE_CORE.get()),
                CoreInstallMode.PROGRESSION).orElseThrow();
        AnvilUpdateEvent missingEnchantment = new AnvilUpdateEvent(overrideOnly, book, "", 0, player);
        NeoForge.EVENT_BUS.post(missingEnchantment);
        helper.assertTrue(missingEnchantment.getOutput().isEmpty(),
                "Override must not add an enchantment that has not already reached the maximum");

        // Use a compatible sword without Smite so the vanilla fallback can actually apply Sharpness.
        overrideOnly.enchant(sharpness, 11);
        var menu = new net.minecraft.world.inventory.AnvilMenu(1, player.getInventory());
        menu.getSlot(0).set(overrideOnly);
        menu.getSlot(1).set(weakerBook.copy());
        var preview = menu.getSlot(2).getItem();
        helper.assertTrue(preview.isEmpty() || preview.getEnchantmentLevel(sharpness) == 11,
                "Vanilla fallback lowered Sharpness XI to " + preview.getEnchantmentLevel(sharpness));
        var unbreaking = enchantRegistry.getHolderOrThrow(Enchantments.UNBREAKING);
        weakerBook.enchant(unbreaking, 1);
        menu.getSlot(1).set(weakerBook);
        preview = menu.getSlot(2).getItem();
        helper.assertTrue(preview.getEnchantmentLevel(sharpness) == 11
                        && preview.getEnchantmentLevel(unbreaking) == 1,
                "Anvil must keep Sharpness XI and apply the compatible book entry");

        helper.assertTrue(CoreHelper.prepareCoreRemoval(out).isEmpty(),
                "Overload & Override cores must not be removable");

        helper.succeed();
    }

    /** 4. Mekanism: Mekanic Core FE capability, MekaEdge mode switch + FE durability, Radiation Shielding */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void mekanismMekanicCoreAndMekaEdgeFunction(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // 4a. Mekanic Core on SGear chestplate -> FE storage capability
        ItemStack chest = buildChestplate("od");
        chest = CoreHelper.installCore(chest, new ItemStack(MekanismModule.CATALYST_MEKAPLATE_CHESTPLATE.get()),
                CoreInstallMode.PROGRESSION).orElseThrow();
        var chestEnergy = chest.getCapability(Capabilities.EnergyStorage.ITEM);
        helper.assertTrue(chestEnergy != null, "SGear armor with Mekanic Core should expose FE capability");
        int received = chestEnergy.receiveEnergy(100_000, false);
        helper.assertTrue(received > 0 && chestEnergy.getEnergyStored() > 0, "Mekanic Core armor should store FE");

        // 4b. Legacy SGEX mode data is inert; MekaEdge uses Mekanism's tool behavior.
        ItemStack mekaEdge = new ItemStack(MekanismModule.MEKA_EDGE.get());
        var edgeEnergy = mekaEdge.getCapability(Capabilities.EnergyStorage.ITEM);
        helper.assertTrue(edgeEnergy != null, "MekaEdge should expose FE capability");
        edgeEnergy.receiveEnergy(50_000, false);
        MekaEdgeItem.Mode initialMode = MekaEdgeItem.getMode(mekaEdge);
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, mekaEdge);
        mekaEdge.getItem().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(MekaEdgeItem.getMode(mekaEdge) == initialMode,
                "Shift-use must not activate the removed SGEX-only mode");
        float speed = mekaEdge.getDestroySpeed(Blocks.STONE.defaultBlockState());
        float nativeSpeed = mekanism.common.registries.MekanismItems.MEKA_TOOL.get()
                .getDestroySpeed(mekaEdge, Blocks.STONE.defaultBlockState());
        helper.assertTrue(Math.abs(speed - nativeSpeed) < 0.001F,
                "MekaEdge mining speed must use native Mekanism behavior, got: " + speed);

        int energyBefore = edgeEnergy.getEnergyStored();
        int remainingDmg = mekaEdge.getItem().damageItem(mekaEdge, 5, player, item -> {});
        helper.assertTrue(remainingDmg == 0 && edgeEnergy.getEnergyStored() == energyBefore,
                "Mekanic must prevent durability damage without a separate FE charge");

        // 4c. Radiation shielding is proportional to each protected armor slot.
        ItemStack radChest = CoreHelper.installCore(
                buildChestplate("od"),
                new ItemStack(MekanismModule.RADIATION_SHIELDING_CORE.get()),
                CoreInstallMode.PROGRESSION
        ).orElseThrow();
        player.setItemSlot(EquipmentSlot.CHEST, radChest);
        var radType = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC);
        DamageSource customRad = new DamageSource(radType) {
            @Override
            public String getMsgId() {
                return "mekanism.radiation";
            }
        };
        var radEvent = new net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre(player, new DamageContainer(customRad, 20.0F));
        NeoForge.EVENT_BUS.post(radEvent);
        helper.assertTrue(radEvent.getNewDamage() > 0.0F,
                "A single radiation-shielding piece must not cancel all radiation damage");
        ItemStack leggings = GearItemSets.LEGGINGS.gearItem().construct(List.of(PartInstance.from(
                GearItemSets.LEGGINGS.mainPart().create(MaterialInstance.of(DataResource.material(sgexId("od")))))));
        List<ItemStack> pieces = List.of(buildHelmet("od"), buildChestplate("od"), leggings, buildBoots("od"));
        List<net.minecraft.world.item.ArmorItem.Type> slots = List.of(net.minecraft.world.item.ArmorItem.Type.HELMET,
                net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, net.minecraft.world.item.ArmorItem.Type.LEGGINGS,
                net.minecraft.world.item.ArmorItem.Type.BOOTS);
        for (int i = 0; i < pieces.size(); i++) {
            ItemStack protectedPiece = CoreHelper.installCore(pieces.get(i),
                    new ItemStack(MekanismModule.RADIATION_SHIELDING_CORE.get()),
                    CoreInstallMode.PROGRESSION).orElseThrow();
            var shielding = mekanism.common.capabilities.Capabilities.RADIATION_SHIELDING.getCapability(protectedPiece, null);
            double expected = mekanism.common.item.gear.ItemHazmatSuitArmor.getShieldingByArmor(slots.get(i));
            helper.assertTrue(shielding != null && Math.abs(shielding.getRadiationShielding() - expected) < 0.00001,
                    "Radiation shielding must use the native Hazmat coefficient for " + slots.get(i));
        }

        helper.succeed();
    }

    /** 5. Draconic Evolution: tiered OP/FE capacity. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void draconicEvolvedAndAvaritiaCombos(GameTestHelper helper) {
        if (!ModList.get().isLoaded("draconicevolution")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        ItemStack dracSword = CoreHelper.installCore(
                buildSword("draconium"),
                new ItemStack(DraconicEvolutionModule.DRACONIUM_EVOLVED_CORE.get()),
                CoreInstallMode.PROGRESSION
        ).orElseThrow();
        ItemStack chaoticSword = buildSword("chaotic");
        chaoticSword = CoreHelper.installCore(chaoticSword, new ItemStack(DraconicEvolutionModule.DRACONIUM_EVOLVED_CORE.get()), CoreInstallMode.PROGRESSION).orElseThrow();
        chaoticSword = CoreHelper.installCore(chaoticSword, new ItemStack(DraconicEvolutionModule.WYVERN_EVOLVED_CORE.get()), CoreInstallMode.PROGRESSION).orElseThrow();
        chaoticSword = CoreHelper.installCore(chaoticSword, new ItemStack(DraconicEvolutionModule.DRACONIC_EVOLVED_CORE.get()), CoreInstallMode.PROGRESSION).orElseThrow();
        chaoticSword = CoreHelper.installCore(chaoticSword, new ItemStack(DraconicEvolutionModule.CHAOTIC_EVOLVED_CORE.get()), CoreInstallMode.PROGRESSION).orElseThrow();

        var dracEnergy = dracSword.getCapability(Capabilities.EnergyStorage.ITEM);
        var chaoticEnergy = chaoticSword.getCapability(Capabilities.EnergyStorage.ITEM);
        helper.assertTrue(dracEnergy != null && chaoticEnergy != null, "Evolved cores should expose EnergyStorage");
        helper.assertTrue(chaoticEnergy.getMaxEnergyStored() > dracEnergy.getMaxEnergyStored(),
                "Chaotic evolved capacity should exceed Draconium capacity");

        helper.succeed();
    }

    /** Avaritia's own profile must exercise Omnipotence even when DE is absent. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void avaritiaOmnipotenceCombat(GameTestHelper helper) {
        if (!ModList.get().isLoaded("avaritia")) {
            helper.succeed();
            return;
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack infinitySword = buildSword("infinity");
        player.setItemInHand(InteractionHand.MAIN_HAND, infinitySword);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        // Omnipotence runs after an actual melee hit, not while an incoming event is merely posted.
        player.attack(zombie);
        helper.assertTrue(!zombie.isAlive(),
                "Infinity sword with Omnipotence should kill the zombie after a melee hit");

        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void avaritiaMaterialRecipesAndTags(GameTestHelper helper) {
        if (!ModList.get().isLoaded("avaritia")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        String[] materials = {"blazing", "crystal_matrix", "neutron", "infinity"};
        String[] itemIds = {"blaze_cube", "crystal_matrix_ingot", "neutron_ingot", "infinity_ingot"};
        String[] tags = {"blazing", "crystal_matrix", "neutronium", "infinity"};
        for (int i = 0; i < materials.length; i++) {
            ResourceLocation itemId = ResourceLocation.fromNamespaceAndPath("avaritia", itemIds[i]);
            helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(itemId),
                    "Avaritia material item must exist: " + itemId);
            ItemStack item = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId));
            var tag = net.minecraft.tags.ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "ingots/" + tags[i]));
            helper.assertTrue(item.is(tag), "SGear material ingredient tag must include " + itemId);
            ResourceLocation recipeId = sgexId("compat/avaritia/molten_" + materials[i] + "_bucket");
            var recipe = level.getRecipeManager().byKey(recipeId);
            helper.assertTrue(recipe.isPresent(), "Avaritia bucket recipe must load: " + recipeId);
            ItemStack bucket = new ItemStack(i == 0 || i == 3 ? Items.LAVA_BUCKET : Items.WATER_BUCKET);
            CraftingInput input = CraftingInput.of(2, 1, List.of(item, bucket));
            helper.assertTrue(recipe.orElseThrow().value() instanceof net.minecraft.world.item.crafting.CraftingRecipe crafting
                            && crafting.matches(input, level),
                    "Avaritia bucket recipe must accept its actual item: " + recipeId);
        }
        helper.succeed();
    }

    /** 6. Botania, Create (Cardboard stealth), and ProjectE (Singular Gem 4-piece abilities) */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void botaniaCreateAndProjectEAbilities(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // 6a. Create stealth requires four enhanced armor pieces and no active flight.
        if (ModList.get().isLoaded("create")) {
            MaterialInstance mat = MaterialInstance.of(DataResource.material(sgexId("astral")));
            ItemStack legs = GearItemSets.LEGGINGS.gearItem().construct(List.of(
                    PartInstance.from(GearItemSets.LEGGINGS.mainPart().create(mat))));
            player.setPose(net.minecraft.world.entity.Pose.CROUCHING);
            player.getAbilities().flying = false;
            player.setItemSlot(EquipmentSlot.CHEST, CoreHelper.installCore(
                    buildChestplate("astral"), new ItemStack(CreateModule.CARDBOARD_CORE.get()),
                    CoreInstallMode.PROGRESSION).orElseThrow());
            helper.assertTrue(!CreateModule.hasCardboardStealth(player),
                    "One cardboard core must not activate stealth");
            helper.assertTrue(!nativeCreateStealth(player),
                    "Create's stealth handler must reject one cardboard core");
            ItemStack[] otherPieces = { buildHelmet("astral"), legs, buildBoots("astral") };
            EquipmentSlot[] slots = { EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET };
            for (int i = 0; i < slots.length; i++) {
                player.setItemSlot(slots[i], CoreHelper.installCore(otherPieces[i],
                        new ItemStack(CreateModule.CARDBOARD_CORE.get()), CoreInstallMode.PROGRESSION).orElseThrow());
            }
            helper.assertTrue(CreateModule.hasCardboardStealth(player), "Full set should activate stealth");
            helper.assertTrue(nativeCreateStealth(player),
                    "Create's stealth handler must recognize all four cardboard cores");
            player.getAbilities().flying = true;
            helper.assertTrue(!CreateModule.hasCardboardStealth(player), "Flying should disable stealth");
            helper.assertTrue(!nativeCreateStealth(player), "Create's stealth handler must reject flying");
            player.getAbilities().flying = false;
        }

        // 6b. Botania Verac core install check (ancient wills are helmet-only per spec)
        if (ModList.get().isLoaded("botania")) {
            ItemStack botaniaHelm = CoreHelper.installCore(
                    buildHelmet("etheric"),
                    new ItemStack(BotaniaModule.VERAC_CORE.get()),
                    CoreInstallMode.PROGRESSION
            ).orElseThrow();
            helper.assertTrue(CoreHelper.hasCore(botaniaHelm, sgexId("verac")),
                    "Verac core should install on SGear helmet");
            botaniaHelm = CoreHelper.installCore(botaniaHelm, new ItemStack(BotaniaModule.GUTHAN_CORE.get()),
                    CoreInstallMode.PROGRESSION).orElseThrow();
            helper.assertTrue(CoreHelper.hasCore(botaniaHelm, sgexId("guthan")),
                    "Guthan core should remain installed alongside Verac");
            HealTrackingPlayer willPlayer = new HealTrackingPlayer(level);
            willPlayer.setItemSlot(EquipmentSlot.HEAD, botaniaHelm);
            willPlayer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            willPlayer.setHealth(10.0F);
            Zombie willTarget = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 2));
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.CriticalHitEvent(
                    willPlayer, willTarget, 1.5F, true));
            LivingIncomingDamageEvent willDamage = new LivingIncomingDamageEvent(willTarget,
                    new DamageContainer(level.damageSources().playerAttack(willPlayer), 8.0F));
            NeoForge.EVENT_BUS.post(willDamage);
            helper.assertTrue(willDamage.isCanceled(), "Verac must replace the original attack");
            float expectedHealing = willDamage.getAmount() * 0.25F;
            helper.assertTrue(willPlayer.requestedHealing.stream()
                            .anyMatch(amount -> Math.abs(amount - expectedHealing) < 0.0001F),
                    "Guthan must request one quarter of the incoming damage (incoming=" + willDamage.getAmount()
                            + ", requested=" + willPlayer.requestedHealing + ")");
            helper.assertTrue(willPlayer.getMainHandItem().getDamageValue() == 1,
                    "Verac must consume one weapon durability");
        }

        // 6c. ProjectE abilities attach to ordinary Silent Gear armor.
        if (ModList.get().isLoaded("projecte")) {
            MaterialInstance mat = MaterialInstance.of(DataResource.material(sgexId("astral")));
            ItemStack legs = GearItemSets.LEGGINGS.gearItem().construct(List.of(
                    PartInstance.from(GearItemSets.LEGGINGS.mainPart().create(mat))));
            ItemStack[] armor = {buildHelmet("astral"), buildChestplate("astral"), legs, buildBoots("astral")};
            ItemStack[] cores = {new ItemStack(ProjectEModule.ABYSSAL_CORE.get()),
                    new ItemStack(ProjectEModule.INFERNAL_CORE.get()), new ItemStack(ProjectEModule.GRAVITY_CORE.get()),
                    new ItemStack(ProjectEModule.HURRICANE_CORE.get())};
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) {
                player.setItemSlot(slots[i], CoreHelper.installCore(armor[i], cores[i],
                        CoreInstallMode.PROGRESSION).orElseThrow());
                helper.assertTrue(ProjectEModule.hasActiveAbility(player, slots[i]),
                        "Gem Core must grant its ability to ordinary Silent Gear armor: " + slots[i]);
            }
            LivingFallEvent fallEvent = new LivingFallEvent(player, 25.0F, 1.0F);
            NeoForge.EVENT_BUS.post(fallEvent);
            helper.assertTrue(fallEvent.isCanceled() || fallEvent.getDistance() == 0.0F,
                    "Hurricane Core should negate fall damage");
        }

        helper.succeed();
    }

    private static boolean nativeCreateStealth(Player player) {
        try {
            Class<?> handler = Class.forName("com.simibubi.create.content.equipment.armor.CardboardArmorHandler");
            return (boolean) handler.getMethod("testForStealth", net.minecraft.world.entity.Entity.class)
                    .invoke(null, player);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not invoke Create's cardboard stealth handler", exception);
        }
    }

    /** 7. SlashBlade, TaCZ, Iron's Spells, and CC:Tweaked snapshot runtime checks */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void slashbladeTaczIronsAndCCFunctions(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        if (ModList.get().isLoaded("slashblade")) {
            ItemStack blade = new ItemStack(SlashBladeModule.REFORGED_SLASHBLADE.get());
            helper.assertTrue(CoreHelper.isSilentGearItem(blade), "Reforged SlashBlade should be a GearItem");
        }
        if (ModList.get().isLoaded("tacz")) {
            ItemStack gun = new ItemStack(TaCZModule.BLITZ_GUN.get());
            helper.assertTrue(CoreHelper.isSilentGearItem(gun), "Blitz Gun should be a GearItem");
            helper.assertTrue(
                    com.tacz.guns.api.item.IGun.getIGunOrNull(gun) != null,
                    "Blitz Gun must be recognized by TaCZ as a gun"
            );
            var nativeGun = com.tacz.guns.api.item.IGun.getIGunOrNull(gun);
            var gunId = ResourceLocation.fromNamespaceAndPath("tacz", "ak47");
            nativeGun.setGunId(gun, gunId);
            nativeGun.setCurrentAmmoCount(gun, 7);
            helper.assertTrue(gunId.equals(nativeGun.getGunId(gun)), "Blitz Gun must retain its TaCZ gun ID");
            helper.assertTrue(nativeGun.getCurrentAmmoCount(gun) == 7, "Blitz Gun must retain its TaCZ ammo");
        }
        if (ModList.get().isLoaded("irons_spellbooks")) {
            ItemStack book = new ItemStack(IronsSpellbookModule.REVIVAL_SPELLBOOK.get());
            helper.assertTrue(CoreHelper.isSilentGearItem(book), "Revival Spellbook should be a GearItem");
            helper.assertTrue(IronsSpellbookModule.combineOvercastingDamage(3.0F, 4.0D, 100.0D) == 5.0F,
                    "Overcasting should use attack damage without adding the magic damage stat");
        }

        if (ModList.get().isLoaded("computercraft")) {
            ItemStack modemChest = CoreHelper.installCore(
                    buildChestplate("astral"),
                    new ItemStack(CCTweakedModule.MODEM_CORE.get()),
                    CoreInstallMode.PROGRESSION
            ).orElseThrow();
            player.setItemSlot(EquipmentSlot.CHEST, modemChest);
            CompoundTag snap = CCTweakedModule.snapshot(player);
            helper.assertTrue(snap.getBoolean("modem_core"), "CC:Tweaked snapshot should detect installed modem_core");
            helper.assertTrue(!snap.getList("cores", 10).isEmpty(), "CC:Tweaked snapshot should list installed cores");
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void revivalSpellbookOvercastingUsesMaterialAttackDamage(GameTestHelper helper) {
        if (ModList.get().isLoaded("irons_spellbooks")) {
            IronsOvercastingCheck.verify(helper);
        }
        helper.succeed();
    }

    private static final class IronsOvercastingCheck {
        private static void verify(GameTestHelper helper) {
            ServerLevel level = helper.getLevel();
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            Zombie target = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
            var overcasting = DataResource.trait(IronsSpellbookModule.OVERCASTING_TRAIT);
            ItemStack existingBook = new ItemStack(IronsSpellbookModule.REVIVAL_SPELLBOOK.get());
            helper.assertTrue(TraitHelper.getTraitLevel(existingBook, overcasting) == 1,
                    "Revival Spellbooks saved without the trait must also get Overcasting");

            MaterialInstance binding = MaterialInstance.of(DataResource.material("string"));
            var source = new ItemStack(BuiltInRegistries.ITEM.get(
                    ResourceLocation.parse("irons_spellbooks:wimpy_spell_book")));
            var catalyst = CatalystSmithingRecipe.buildCatalyst(source,
                    new ItemStack(IronsSpellbookModule.CATALYST_IRONS_SPELLBOOK.get()), false);
            float previousDamage = 10.0F;
            for (String material : List.of("iron", "diamond")) {
                MaterialInstance mainMaterial = MaterialInstance.of(DataResource.material(material));
                ItemStack main = GearItemSets.SHIELD.mainPart().create(mainMaterial);
                CraftingInput input = CraftingInput.of(2, 2, List.of(
                        new ItemStack(IronsSpellbookModule.REVIVAL_SPELLBOOK_BLUEPRINT.get()),
                        catalyst.copy(), main, SgItems.BINDING.get().create(binding)));
                var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                        .orElseThrow().value();
                helper.assertTrue(recipe.matches(input, level), "Revival Spellbook parts must be craftable: " + material);
                ItemStack book = recipe.assemble(input, level.registryAccess());
                helper.assertTrue(TraitHelper.getTraitLevel(book, overcasting) == 1,
                        "Crafted Revival Spellbook must have Overcasting I: " + material);
                var direct = SalvagerChecks.direct(helper, book);
                var restored = SalvagerChecks.one(helper, direct, catalyst.getItem());
                helper.assertTrue(restored.get(hmjn023.sgex.registry.SGEXDataComponents.CATALYST_SOURCE.get())
                        .copyOne().is(source.getItem()), "Lost original spellbook during direct salvage");
                Utils.setPlayerSpellbookStack(player, book);
                ItemStack equipped = Utils.getPlayerSpellbookStack(player);
                helper.assertTrue(equipped != null && ItemStack.isSameItemSameComponents(book, equipped),
                        "Revival Spellbook must be equipped in the spellbook slot");

                float attackDamage = GearData.getProperties(book).getNumber(GearProperties.ATTACK_DAMAGE, 0.0F);
                SpellDamageEvent event = new SpellDamageEvent(target, 10.0F,
                        SpellDamageSource.source(player, SpellRegistry.MAGIC_MISSILE_SPELL.get()));
                NeoForge.EVENT_BUS.post(event);
                helper.assertTrue(Math.abs(event.getAmount() - Math.hypot(10.0F, attackDamage)) < 0.0001D,
                        "Spell damage must include the equipped book's attack damage: " + material);
                helper.assertTrue(event.getAmount() > previousDamage,
                        "A stronger book material must increase spell damage: " + material);
                previousDamage = event.getAmount();
            }
        }
    }

    /** 8. Curios Resonance Gauntlet: store SGear sword -> launch HomingGearProjectile -> real damage on Zombie */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void curiosResonanceGauntletAndProjectile(GameTestHelper helper) {
        if (!ModList.get().isLoaded("curios")) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        ItemStack gauntlet = new ItemStack(CuriosModule.RESONANCE_GAUNTLET.get());
        ItemStack sword = buildSword("draconic");

        player.setItemInHand(InteractionHand.MAIN_HAND, gauntlet);
        player.setItemInHand(InteractionHand.OFF_HAND, sword);
        gauntlet.getItem().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getOffhandItem().isEmpty(), "Storing SGear sword should consume offhand stack");
        helper.assertTrue(!ResonanceGauntletItem.contents(gauntlet).isEmpty(), "Gauntlet should hold stored sword");

        boolean launched = ResonanceGauntletItem.launchNextProjectile(player, gauntlet);
        helper.assertTrue(launched, "Gauntlet should launch HomingGearProjectile");

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        float hpBefore = zombie.getHealth();
        HomingGearProjectile proj = new HomingGearProjectile(level, player, sword);
        proj.setPos(zombie.getX(), zombie.getY() + 1.0, zombie.getZ());
        level.addFreshEntity(proj);
        try {
            var hitMethod = HomingGearProjectile.class.getDeclaredMethod("onHitEntity", EntityHitResult.class);
            hitMethod.setAccessible(true);
            hitMethod.invoke(proj, new EntityHitResult(zombie));
        } catch (ReflectiveOperationException e) {
            helper.fail("Failed invoking HomingGearProjectile.onHitEntity: " + e);
            return;
        }
        helper.assertTrue(zombie.getHealth() < hpBefore || !zombie.isAlive(),
                "HomingGearProjectile hit should damage Zombie using stored SGear sword");

        helper.succeed();
    }

    /** 9. Fantasy Ending / Fantasy Construct: staged Runic Shield, Last Stand, FE Damage & Fade Power */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fantasyEndingProfilesAndCores(GameTestHelper helper) {
        var shield1 = FantasyEndingModule.runicShieldProfile(1, 128.0D);
        var shield4 = FantasyEndingModule.runicShieldProfile(4, 128.0D);
        helper.assertTrue(shield1.active() && shield1.damageResistance() == 32.0F && !shield1.restoresHealthDelta(),
                "1-piece Runic Shield should grant 32 resistance without delta restore");
        helper.assertTrue(shield4.active() && shield4.damageResistance() == 128.0F && shield4.restoresHealthDelta(),
                "4-piece Runic Shield should grant 128 resistance with delta restore");

        var stand1 = FantasyEndingModule.lastStandProfile(1);
        var stand4 = FantasyEndingModule.lastStandProfile(4);
        helper.assertTrue(stand1.active() && stand1.cooldownTicks() == 400 && !stand1.cleanseDebuffs(),
                "1-piece Last Stand should activate with 20s cooldown");
        helper.assertTrue(stand4.active() && stand4.cooldownTicks() == 0 && stand4.cleanseDebuffs(),
                "4-piece Last Stand should activate with no cooldown and debuff cleanse");

        float feDmg = FantasyEndingModule.computeFantasyEndingDamage(3, 20.0F, 1000.0F, 1.0F, 1.0D);
        float fadeDelta = FantasyEndingModule.computeFadePowerDelta(3, 20.0F, 1000.0F, 1.0F, 1.0D);
        helper.assertTrue(feDmg > 25.0F, "FantasyEnding Damage should scale with level and target HP, got: " + feDmg);
        helper.assertTrue(fadeDelta > 15.0F, "Fade Power should scale with level and target HP, got: " + fadeDelta);

        if (ModList.get().isLoaded("fantasy_ending")) {
            ItemStack sword = buildSword("fantasy_ending");
            helper.assertTrue(FantasyEndingModule.effectiveFantasyEndingDamageLevel(sword) >= 2,
                    "Fantasy Ending sword should have innate FantasyEnding Damage trait");
            helper.assertTrue(FantasyEndingModule.effectiveFadePowerLevel(sword) >= 1,
                    "Fantasy Ending sword should have innate Fade Power trait");

            ItemStack upgraded = CoreHelper.installCore(
                    sword,
                    new ItemStack(FantasyEndingModule.FANTASY_ENDING_DAMAGE_CORE.get()),
                    CoreInstallMode.PROGRESSION
            ).orElseThrow();
            helper.assertTrue(
                    FantasyEndingModule.effectiveFantasyEndingDamageLevel(upgraded)
                            > FantasyEndingModule.effectiveFantasyEndingDamageLevel(sword),
                    "Installing FantasyEnding Damage Core should stack with innate material trait"
            );

            ItemStack armor = CoreHelper.installCore(
                    buildChestplate("etheric"),
                    new ItemStack(FantasyEndingModule.RUNIC_SHIELD_CORE.get()),
                    CoreInstallMode.PROGRESSION
            ).orElseThrow();
            armor = CoreHelper.installCore(
                    armor,
                    new ItemStack(FantasyEndingModule.LAST_STAND_CORE.get()),
                    CoreInstallMode.PROGRESSION
            ).orElseThrow();
            helper.assertTrue(FantasyEndingModule.hasRunicShield(armor),
                    "Runic Shield Core should enable Runic Shield on any SGear armor");
            helper.assertTrue(FantasyEndingModule.hasLastStand(armor),
                    "Last Stand Core should enable Last Stand on any SGear armor");
        }

        helper.succeed();
    }
}
