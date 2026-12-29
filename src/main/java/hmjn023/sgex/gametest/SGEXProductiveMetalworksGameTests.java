package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.module.compat.productivemetalworks.CatalystCastingBridge;
import hmjn023.sgex.module.compat.productivemetalworks.ProductiveMetalworksModule;
import hmjn023.sgex.registry.SGEXDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Exercises the actual optional PMW recipe class, rather than a stand-in recipe. */
@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class SGEXProductiveMetalworksGameTests {
    private SGEXProductiveMetalworksGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(SGEXProductiveMetalworksGameTests.class);
    }

    private record ExpectedRecipe(String path, String type, String... requiredMods) {
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void allEligibleMetalworksRecipesAreLoaded(GameTestHelper helper) {
        if (!ModList.get().isLoaded("productivemetalworks")) {
            helper.succeed();
            return;
        }
        ExpectedRecipe[] expected = {
                new ExpectedRecipe("alloying/astral", "fluid_alloying"),
                new ExpectedRecipe("alloying/etheric", "fluid_alloying"),
                new ExpectedRecipe("alloying/od", "fluid_alloying"),
                new ExpectedRecipe("casting/astral_block", "block_casting"),
                new ExpectedRecipe("casting/astral_ingot", "item_casting"),
                new ExpectedRecipe("casting/catalyst_meka_bow", "item_casting", "mekanism", "mekaweapons"),
                new ExpectedRecipe("casting/catalyst_meka_tana", "item_casting", "mekanism", "mekaweapons"),
                new ExpectedRecipe("casting/catalyst_meka_tool", "item_casting", "mekanism"),
                new ExpectedRecipe("casting/catalyst_mekasuit_bodyarmor", "item_casting", "mekanism"),
                new ExpectedRecipe("casting/catalyst_mekasuit_boots", "item_casting", "mekanism"),
                new ExpectedRecipe("casting/catalyst_mekasuit_helmet", "item_casting", "mekanism"),
                new ExpectedRecipe("casting/catalyst_mekasuit_pants", "item_casting", "mekanism"),
                new ExpectedRecipe("casting/chaotic_crystal", "item_casting", "draconicevolution"),
                new ExpectedRecipe("casting/draconic_crystal", "item_casting", "draconicevolution"),
                new ExpectedRecipe("casting/draconium_crystal", "item_casting", "draconicevolution"),
                new ExpectedRecipe("casting/etheric_block", "block_casting"),
                new ExpectedRecipe("casting/etheric_ingot", "item_casting"),
                new ExpectedRecipe("casting/irons_spellbook_catalyst", "item_casting", "irons_spellbooks"),
                new ExpectedRecipe("casting/od_block", "block_casting"),
                new ExpectedRecipe("casting/od_ingot", "item_casting"),
                new ExpectedRecipe("casting/projecte_gem_chest_catalyst", "item_casting", "projecte"),
                new ExpectedRecipe("casting/projecte_gem_feet_catalyst", "item_casting", "projecte"),
                new ExpectedRecipe("casting/projecte_gem_head_catalyst", "item_casting", "projecte"),
                new ExpectedRecipe("casting/projecte_gem_legs_catalyst", "item_casting", "projecte"),
                new ExpectedRecipe("casting/resonance_gauntlet", "item_casting", "curios"),
                new ExpectedRecipe("casting/slashblade_catalyst", "item_casting", "slashblade"),
                new ExpectedRecipe("casting/tacz_kinetic_gun_catalyst", "item_casting", "tacz"),
                new ExpectedRecipe("casting/wyvern_crystal", "item_casting", "draconicevolution"),
                new ExpectedRecipe("melting/reconstruction_core", "item_melting")
        };
        var manager = helper.getLevel().getRecipeManager();
        for (ExpectedRecipe entry : expected) {
            boolean eligible = java.util.Arrays.stream(entry.requiredMods()).allMatch(ModList.get()::isLoaded);
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("sgex",
                    "compat/productivemetalworks/" + entry.path());
            var loaded = manager.byKey(id);
            helper.assertTrue(loaded.isPresent() == eligible,
                    id + (eligible ? " must load when its optional mods are present" : " must be absent without its mods"));
            if (eligible && loaded.isPresent()) {
                ResourceLocation expectedType = ResourceLocation.fromNamespaceAndPath("productivemetalworks", entry.type());
                helper.assertTrue(expectedType.equals(BuiltInRegistries.RECIPE_TYPE.getKey(loaded.orElseThrow().value().getType())),
                        id + " must have recipe type " + expectedType);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void catalystCastingKeepsEachSourceIndependent(GameTestHelper helper) throws Exception {
        if (!ModList.get().isLoaded("productivemetalworks")) {
            helper.succeed();
            return;
        }
        if (ModList.get().isLoaded("curios")) {
            var cast = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("sgex:exhausted_glove")));
            var id = ResourceLocation.parse("sgex:compat/productivemetalworks/casting/resonance_gauntlet");
            var recipe = helper.getLevel().getRecipeManager().byKey(id).orElseThrow().value();
            var ingredient = (SizedFluidIngredient) recipe.getClass().getField("fluid").get(recipe);
            var adapted = CatalystCastingBridge.adapt(recipe, cast, ingredient.getFluids()[0]);
            var glove = (ItemStack) recipe.getClass().getField("result").get(adapted);
            var parts = net.silentchaos512.gear.util.GearData.getConstruction(glove).parts();
            helper.assertTrue(parts.getFirst().getPrimaryMaterial().getId()
                            .equals(ResourceLocation.parse("silentgear:iron")),
                    "Casting must retain iron on the gauntlet");
        }
        Item catalyst = null;
        for (String id : new String[]{"catalyst_gem_head", "catalyst_meka_tool", "catalyst_kinetic_gun"}) {
            ResourceLocation key = ResourceLocation.fromNamespaceAndPath("sgex", id);
            if (BuiltInRegistries.ITEM.containsKey(key)) {
                catalyst = BuiltInRegistries.ITEM.get(key);
                break;
            }
        }
        if (catalyst == null) {
            helper.succeed();
            return;
        }
        var molten = ProductiveMetalworksModule.MOLTEN_RECONSTRUCTION_CORE.get();
        FluidStack fluid = new FluidStack(molten, 1000);
        Class<?> type = Class.forName("cy.jdkdigital.productivemetalworks.recipe.ItemCastingRecipe");
        ItemStack template = new ItemStack(catalyst);
        Object original = type.getConstructor(Ingredient.class, SizedFluidIngredient.class, ItemStack.class, boolean.class)
                .newInstance(Ingredient.of(Items.DIAMOND_SWORD), SizedFluidIngredient.of(molten, 1000), template, true);
        ItemStack first = new ItemStack(Items.DIAMOND_SWORD);
        first.set(DataComponents.CUSTOM_NAME, Component.literal("first cast"));
        ItemStack second = new ItemStack(Items.DIAMOND_SWORD);
        second.set(DataComponents.CUSTOM_NAME, Component.literal("second cast"));

        Object result1 = CatalystCastingBridge.adapt(original, first, fluid);
        Object result2 = CatalystCastingBridge.adapt(original, second, fluid);
        helper.assertTrue(result1 != null && result2 != null && result1 != original && result2 != original,
                "Each casting must use an independent recipe result");
        ItemStack output1 = (ItemStack) type.getField("result").get(result1);
        ItemStack output2 = (ItemStack) type.getField("result").get(result2);
        ItemStack saved1 = output1.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                ItemContainerContents.EMPTY).copyOne();
        ItemStack saved2 = output2.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                ItemContainerContents.EMPTY).copyOne();
        helper.assertTrue(Component.literal("first cast").equals(saved1.get(DataComponents.CUSTOM_NAME)),
                "First catalyst must retain its original item's name");
        helper.assertTrue(Component.literal("second cast").equals(saved2.get(DataComponents.CUSTOM_NAME)),
                "Second catalyst must retain its own original item's name");
        helper.assertTrue(!template.has(SGEXDataComponents.CATALYST_SOURCE.get()),
                "The cached PMW recipe template must not be mutated");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void slashbladeCastingFollowsConsumptionSetting(GameTestHelper helper) throws Exception {
        if (!ModList.get().isLoaded("productivemetalworks") || !ModList.get().isLoaded("slashblade")) {
            helper.succeed();
            return;
        }
        ResourceLocation bladeId = ResourceLocation.fromNamespaceAndPath("slashblade", "slashblade");
        ResourceLocation catalystId = ResourceLocation.fromNamespaceAndPath("sgex", "catalyst_slashblade");
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(bladeId) && BuiltInRegistries.ITEM.containsKey(catalystId),
                "SlashBlade and catalyst items must be registered");
        ItemStack blade = new ItemStack(BuiltInRegistries.ITEM.get(bladeId));
        ItemStack catalyst = new ItemStack(BuiltInRegistries.ITEM.get(catalystId));
        var molten = ProductiveMetalworksModule.MOLTEN_RECONSTRUCTION_CORE.get();
        FluidStack fluid = new FluidStack(molten, 1000);
        Class<?> type = Class.forName("cy.jdkdigital.productivemetalworks.recipe.ItemCastingRecipe");
        Object template = type.getConstructor(Ingredient.class, SizedFluidIngredient.class, ItemStack.class, boolean.class)
                .newInstance(Ingredient.of(blade), SizedFluidIngredient.of(molten, 1000), catalyst, false);
        boolean previous = SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get();
        try {
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(false);
            Object preserved = CatalystCastingBridge.adapt(template, blade, fluid);
            helper.assertTrue(preserved != null && !type.getField("consumeCast").getBoolean(preserved),
                    "The source blade must be retained when consumption is disabled");
            Object staged = CatalystCastingBridge.adapt(template, blade, fluid, ItemStack.EMPTY,
                    helper.getLevel().registryAccess());
            ItemStack stagedOutput = ((ItemStack) type.getField("result").get(staged)).copy();
            helper.assertTrue(!stagedOutput.has(SGEXDataComponents.CATALYST_SOURCE.get()),
                    "A non-consuming pending cast must not contain a copy of the source blade");
            ItemStackHandler stagedCast = new ItemStackHandler(1);
            ItemStackHandler stagedResult = new ItemStackHandler(1);
            // Verify the fingerprint is stable across the same NBT round trip as world save/load.
            ItemStack reloadedBlade = ItemStack.parse(helper.getLevel().registryAccess(),
                    blade.save(helper.getLevel().registryAccess())).orElseThrow();
            ItemStack reloadedOutput = ItemStack.parse(helper.getLevel().registryAccess(),
                    stagedOutput.save(helper.getLevel().registryAccess())).orElseThrow();
            stagedCast.setStackInSlot(0, reloadedBlade);
            stagedResult.setStackInSlot(0, reloadedOutput);
            helper.assertTrue(!CatalystCastingBridge.discardChangedSource(stagedCast, stagedResult,
                    helper.getLevel().registryAccess()), "A reloaded unchanged blade must resume its cast");
            stagedCast.setStackInSlot(0, ItemStack.EMPTY);
            helper.assertTrue(CatalystCastingBridge.discardChangedSource(stagedCast, stagedResult,
                    helper.getLevel().registryAccess()), "Removing the original blade must cancel the pending output");
            helper.assertTrue(stagedResult.getStackInSlot(0).isEmpty(), "Removed input must not leave a free catalyst");
            ItemStack differentBlade = reloadedBlade.copy();
            differentBlade.set(DataComponents.CUSTOM_NAME, Component.literal("different blade"));
            stagedCast.setStackInSlot(0, differentBlade);
            stagedResult.setStackInSlot(0, reloadedOutput.copy());
            helper.assertTrue(CatalystCastingBridge.discardChangedSource(stagedCast, stagedResult,
                    helper.getLevel().registryAccess()), "A changed blade must cancel the pending output");
            stagedCast.setStackInSlot(0, ItemStack.EMPTY);
            stagedResult.setStackInSlot(0, reloadedOutput.copy());
            helper.assertTrue(CatalystCastingBridge.discardUncommitted(stagedCast, stagedResult),
                    "Reloading a stopped non-consuming cast without its blade must discard the pending output");
            stagedCast.setStackInSlot(0, reloadedBlade);
            stagedResult.setStackInSlot(0, reloadedOutput.copy());
            CatalystCastingBridge.finishPending(stagedCast, stagedResult, helper.getLevel().registryAccess(), false);
            helper.assertTrue(stagedResult.getStackInSlot(0).isEmpty(), "A failed cast must not leave a free catalyst");
            stagedResult.setStackInSlot(0, reloadedOutput.copy());
            CatalystCastingBridge.finishPending(stagedCast, stagedResult, helper.getLevel().registryAccess(), true);
            ItemStack complete = stagedResult.getStackInSlot(0);
            helper.assertTrue(!complete.isEmpty() && !complete.has(SGEXDataComponents.CATALYST_SOURCE.get()),
                    "A successful non-consuming cast must retain the blade without copying it into the output");
            helper.assertTrue(!complete.getOrDefault(DataComponents.CUSTOM_DATA,
                    net.minecraft.world.item.component.CustomData.EMPTY).copyTag().contains("sgex:pending_cast_fingerprint"),
                    "A completed catalyst must not retain a pending-cast marker");
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(true);
            Object consumed = CatalystCastingBridge.adapt(template, blade, fluid);
            helper.assertTrue(consumed != null && type.getField("consumeCast").getBoolean(consumed),
                    "The source blade must be consumed when consumption is enabled");
            ItemStack output = (ItemStack) type.getField("result").get(consumed);
            helper.assertTrue(!output.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                    ItemContainerContents.EMPTY).copyOne().isEmpty(),
                    "A consumed source blade must be preserved in the catalyst payload");
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(false);
            Object completed = CatalystCastingBridge.adapt(template, blade, fluid, output);
            helper.assertTrue(completed != null && type.getField("consumeCast").getBoolean(completed),
                    "Changing settings during cooling must not preserve a blade already captured by the output");
            ItemStack preservedOutput = (ItemStack) type.getField("result").get(preserved);
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(true);
            Object completedPreserved = CatalystCastingBridge.adapt(template, blade, fluid, preservedOutput);
            helper.assertTrue(completedPreserved != null && !type.getField("consumeCast").getBoolean(completedPreserved),
                    "Changing settings during cooling must not consume a blade whose output only captured appearance");
        } finally {
            SGEXConfig.SHOULD_CONSUME_SLASHBLADE.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void interruptedCastNeverKeepsBothSourceAndOutput(GameTestHelper helper) throws Exception {
        if (!ModList.get().isLoaded("productivemetalworks")) {
            helper.succeed();
            return;
        }
        Item catalyst = null;
        for (String id : new String[]{"catalyst_gem_head", "catalyst_meka_tool", "catalyst_kinetic_gun"}) {
            ResourceLocation key = ResourceLocation.fromNamespaceAndPath("sgex", id);
            if (BuiltInRegistries.ITEM.containsKey(key)) {
                catalyst = BuiltInRegistries.ITEM.get(key);
                break;
            }
        }
        if (catalyst == null) {
            helper.succeed();
            return;
        }
        ResourceLocation tableId = ResourceLocation.fromNamespaceAndPath("productivemetalworks", "casting_table");
        helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(tableId), "PMW casting table must be registered");
        BlockPos localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, BuiltInRegistries.BLOCK.get(tableId).defaultBlockState());
        BlockPos pos = helper.absolutePos(localPos);
        Object table = helper.getBlockEntity(localPos);
        Class<?> tableClass = Class.forName("cy.jdkdigital.productivemetalworks.common.block.entity.CastingBlockEntity");
        ItemStackHandler cast = (ItemStackHandler) tableClass.getField("castInv").get(table);
        ItemStackHandler output = (ItemStackHandler) tableClass.getMethod("getItemHandler").invoke(table);
        ItemStack source = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack pending = hmjn023.sgex.recipe.CatalystSmithingRecipe.buildCatalyst(
                source, new ItemStack(catalyst), false);
        cast.setStackInSlot(0, source.copy());
        output.setStackInSlot(0, pending.copy());
        tableClass.getField("coolingTime").setInt(table, 1);
        // An interrupted cycle: on the final tick there is no fluid, so PMW cannot commit the cast.
        tableClass.getMethod("serverTick", Level.class, BlockPos.class, BlockState.class, tableClass)
                .invoke(null, helper.getLevel(), pos, helper.getLevel().getBlockState(pos), table);
        helper.assertTrue(!cast.getStackInSlot(0).isEmpty(), "Interrupted casting must retain the source");
        helper.assertTrue(output.getStackInSlot(0).isEmpty(), "Interrupted casting must discard the uncommitted output");

        // External intervention must not allow the original snapshot to consume a different input.
        ItemStack replacement = source.copy();
        replacement.set(DataComponents.CUSTOM_NAME, Component.literal("replacement input"));
        cast.setStackInSlot(0, replacement);
        output.setStackInSlot(0, pending.copy());
        tableClass.getField("coolingTime").setInt(table, 1);
        tableClass.getMethod("serverTick", Level.class, BlockPos.class, BlockState.class, tableClass)
                .invoke(null, helper.getLevel(), pos, helper.getLevel().getBlockState(pos), table);
        helper.assertTrue(output.getStackInSlot(0).isEmpty(), "Changing the cast must cancel its old pending output");
        helper.assertTrue(Component.literal("replacement input").equals(cast.getStackInSlot(0).get(DataComponents.CUSTOM_NAME)),
                "Changing the cast must not consume the replacement input");

        // Saving a valid in-progress cast must preserve both locked inventories for resumption.
        cast.setStackInSlot(0, source.copy());
        output.setStackInSlot(0, pending.copy());
        tableClass.getField("coolingTime").setInt(table, 7);
        CompoundTag inProgress = new CompoundTag();
        tableClass.getMethod("savePacketNBT", CompoundTag.class, HolderLookup.Provider.class)
                .invoke(table, inProgress, helper.getLevel().registryAccess());
        Object resumed = tableClass.getConstructor(BlockPos.class, BlockState.class)
                .newInstance(pos, helper.getLevel().getBlockState(pos));
        tableClass.getMethod("loadPacketNBT", CompoundTag.class, HolderLookup.Provider.class)
                .invoke(resumed, inProgress, helper.getLevel().registryAccess());
        ItemStackHandler resumedCast = (ItemStackHandler) tableClass.getField("castInv").get(resumed);
        ItemStackHandler resumedOutput = (ItemStackHandler) tableClass.getMethod("getItemHandler").invoke(resumed);
        helper.assertTrue(tableClass.getField("coolingTime").getInt(resumed) == 7,
                "A saved valid cast should resume cooling");
        helper.assertTrue(!resumedCast.getStackInSlot(0).isEmpty() && !resumedOutput.getStackInSlot(0).isEmpty(),
                "A saved valid cast must retain its locked source and pending output");

        // A world saved in the invalid stopped state must be repaired during loading too.
        tableClass.getField("coolingTime").setInt(table, 0);
        CompoundTag saved = new CompoundTag();
        tableClass.getMethod("savePacketNBT", CompoundTag.class, HolderLookup.Provider.class)
                .invoke(table, saved, helper.getLevel().registryAccess());
        Object restored = tableClass.getConstructor(BlockPos.class, BlockState.class)
                .newInstance(pos, helper.getLevel().getBlockState(pos));
        tableClass.getMethod("loadPacketNBT", CompoundTag.class, HolderLookup.Provider.class)
                .invoke(restored, saved, helper.getLevel().registryAccess());
        ItemStackHandler restoredCast = (ItemStackHandler) tableClass.getField("castInv").get(restored);
        ItemStackHandler restoredOutput = (ItemStackHandler) tableClass.getMethod("getItemHandler").invoke(restored);
        helper.assertTrue(!restoredCast.getStackInSlot(0).isEmpty(), "Reload must retain the source");
        helper.assertTrue(restoredOutput.getStackInSlot(0).isEmpty(), "Reload must discard an invalid pending output");

        // A completed consuming cast has no source left, so its catalyst must remain extractable.
        restoredCast.setStackInSlot(0, ItemStack.EMPTY);
        restoredOutput.setStackInSlot(0, pending.copy());
        helper.assertTrue(!CatalystCastingBridge.discardUncommitted(restoredCast, restoredOutput),
                "Committed outputs must not be discarded");
        helper.assertTrue(!restoredOutput.getStackInSlot(0).isEmpty(), "Committed output must survive cleanup");

        // PMW itself keeps the cast and suppresses output drops if the table is broken while cooling.
        tableClass.getField("coolingTime").setInt(table, 10);
        helper.getLevel().destroyBlock(pos, false);
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2.0D));
        Item selectedCatalyst = catalyst;
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Items.DIAMOND_SWORD)),
                "Breaking the cooling table must return the source");
        helper.assertTrue(drops.stream().noneMatch(drop -> drop.getItem().is(selectedCatalyst)),
                "Breaking the cooling table must not drop its uncommitted catalyst");
        helper.succeed();
    }
}
