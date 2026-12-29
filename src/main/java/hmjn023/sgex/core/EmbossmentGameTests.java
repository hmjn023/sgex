package hmjn023.sgex.core;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.item.SGEXItems;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.util.TraitHelper;

import java.util.List;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class EmbossmentGameTests {
    private EmbossmentGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(EmbossmentGameTests.class);
    }

    @GameTest(template = "empty")
    public static void embossmentCopiesAllTraitsAndReplacesPreviousPart(GameTestHelper helper) {
        ItemStack sword = sword("silentgear", "iron");
        ItemStack infinityBlade = GearItemSets.SWORD.mainPart().create(material("sgex", "infinity"));
        List<EmbossmentTraitData> sourceTraits = EmbossmentTraitData.extractAll(infinityBlade);
        helper.assertTrue(sourceTraits.size() >= 4, "Infinity blade must provide multiple traits for this test");
        SGEXEmbossmentInstallationRecipe recipe = new SGEXEmbossmentInstallationRecipe(CraftingBookCategory.MISC);
        CraftingInput inputs = CraftingInput.of(2, 2, List.of(sword, infinityBlade, new ItemStack(Items.DIAMOND),
                ItemStack.EMPTY));
        helper.assertTrue(recipe.matches(inputs, helper.getLevel()), "Multiple-trait source should match");
        ItemStack embossed = recipe.assemble(inputs, helper.getLevel().registryAccess());
        helper.assertTrue(CoreEffectHandlers.embossedTraits(embossed).equals(sourceTraits),
                "Core payload must retain every source trait");
        for (EmbossmentTraitData trait : sourceTraits) {
            helper.assertTrue(TraitHelper.getTraitLevel(embossed, DataResource.trait(trait.traitId())) >= trait.level(),
                    "Missing embossed trait: " + trait.traitId());
        }
        ItemStack replacement = new ItemStack(SGEXItems.EMBOSSMENT_CORE.get());
        new EmbossmentTraitData(id("sgex", "sassy"), 1).writeTo(replacement);
        ItemStack replaced = CoreHelper.installCore(embossed, replacement, CoreInstallMode.ALLOW_SAME_LEVEL_OVERWRITE)
                .orElseThrow();
        helper.assertTrue(CoreEffectHandlers.embossedTraits(replaced).size() == 1,
                "Overwriting embossment should remove all previous source traits");
        helper.assertTrue(TraitHelper.getTraitLevel(replaced, DataResource.trait(id("sgex", "cosmic_luck"))) == 0,
                "Old source trait must disappear after replacement");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void embossmentAddsLevelsAndReadsLegacyPayload(GameTestHelper helper) {
        ItemStack infinitySword = sword("sgex", "infinity");
        ResourceLocation luck = id("sgex", "cosmic_luck");
        int initial = TraitHelper.getTraitLevel(infinitySword, DataResource.trait(luck));
        helper.assertTrue(initial > 0, "Infinity sword should already have cosmic luck");
        ItemStack legacyCore = new ItemStack(SGEXItems.EMBOSSMENT_CORE.get());
        CompoundTag payload = new CompoundTag();
        payload.putString("trait", luck.toString());
        payload.putInt("level", 1);
        CompoundTag root = new CompoundTag();
        root.put("sgex_embossment", payload);
        legacyCore.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        helper.assertTrue(EmbossmentTraitData.readAll(legacyCore).size() == 1,
                "A pre-upgrade single-trait core must remain readable");
        ItemStack result = CoreHelper.installCore(infinitySword, legacyCore, CoreInstallMode.PROGRESSION).orElseThrow();
        int resultLevel = TraitHelper.getTraitLevel(result, DataResource.trait(luck));
        helper.assertTrue(resultLevel == initial + 1, "Existing and embossed levels must add once: " + resultLevel);
        helper.assertTrue(CoreEffectHandlers.effectiveTraitLevel(result, "cosmic_luck") == initial + 1,
                "Effective trait query must not add the embossed level a second time");
        helper.succeed();
    }

    private static ItemStack sword(String namespace, String name) {
        PartInstance blade = PartInstance.from(GearItemSets.SWORD.mainPart().create(material(namespace, name)));
        PartInstance rod = PartInstance.from(SgItems.ROD.get().create(material("silentgear", "wood")));
        return GearItemSets.SWORD.gearItem().construct(List.of(blade, rod));
    }

    private static MaterialInstance material(String namespace, String path) {
        return MaterialInstance.of(DataResource.material(id(namespace, path)));
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
