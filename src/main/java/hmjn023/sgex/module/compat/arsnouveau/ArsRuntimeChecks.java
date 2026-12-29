package hmjn023.sgex.module.compat.arsnouveau;

import com.hollingsworth.arsnouveau.api.registry.SpellCasterRegistry;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput;
import com.hollingsworth.arsnouveau.common.crafting.recipes.SpellWriteRecipe;
import com.hollingsworth.arsnouveau.common.items.data.ReactiveCasterData;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectHarm;
import com.hollingsworth.arsnouveau.common.spell.method.MethodTouch;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameType;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;

import java.util.List;

/** Loaded only after Ars Nouveau has been detected. */
public final class ArsRuntimeChecks {
    private ArsRuntimeChecks() {
    }

    public static void verifySpellWrite(GameTestHelper helper) {
        var level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MaterialInstance iron = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "iron")));
        MaterialInstance wood = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "wood")));
        ItemStack sword = GearItemSets.SWORD.gearItem().construct(List.of(
                PartInstance.from(GearItemSets.SWORD.mainPart().create(iron)),
                PartInstance.from(SgItems.ROD.get().create(wood))));
        ItemStack reactiveSword = CoreHelper.installCore(sword, new ItemStack(ArsNouveauModule.REACTIVE_CORE.get()),
                CoreInstallMode.PROGRESSION).orElseThrow();
        ItemStack parchment = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("ars_nouveau", "spell_parchment")));
        Spell spell = new Spell(MethodTouch.INSTANCE, EffectHarm.INSTANCE);
        var caster = SpellCasterRegistry.from(parchment).setSpell(spell);
        caster.saveToStack(parchment);
        SpellWriteRecipe recipe = new SpellWriteRecipe(List.of(Ingredient.of(parchment.getItem())), 0);
        ApparatusRecipeInput input = new ApparatusRecipeInput(reactiveSword, List.of(parchment), player);
        helper.assertTrue(recipe.matches(input, level, player),
                "Ars spell-writing recipe must accept a Reactive Core as the reactive enchantment");
        ItemStack output = recipe.assemble(input, level.registryAccess());
        ReactiveCasterData result = output.get(DataComponentRegistry.REACTIVE_CASTER.get());
        helper.assertTrue(result != null && result.getSpell().equals(spell),
                "Ars recipe must preserve the written spell on the output gear");
        helper.assertTrue(ArsNouveauModule.hasReactive(output), "Ars recipe must preserve the Reactive Core");
        ApparatusRecipeInput ordinary = new ApparatusRecipeInput(sword, List.of(parchment), player);
        helper.assertTrue(!recipe.matches(ordinary, level, player),
                "Ars recipe must reject ordinary unenchanted gear without a Reactive Core");
    }
}
