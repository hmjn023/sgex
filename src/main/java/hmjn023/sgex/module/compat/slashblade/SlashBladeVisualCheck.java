package hmjn023.sgex.module.compat.slashblade;

import hmjn023.sgex.recipe.CatalystSmithingRecipe;
import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import mods.flammpfeil.slashblade.registry.slashblade.SlashBladeDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.setup.SgItems;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;

import java.util.List;

/** Compare a named source and its crafted counterpart in adjacent hotbar slots. */
public final class SlashBladeVisualCheck {
    private SlashBladeVisualCheck() {}

    public static void equipPair(ServerPlayer player) {
        var level = player.serverLevel();
        var source = level.registryAccess().registryOrThrow(SlashBladeDefinition.REGISTRY_KEY)
                .getOptional(ResourceLocation.parse("slashblade:yamato")).orElseThrow()
                .getBlade(level.registryAccess());
        var catalyst = CatalystSmithingRecipe.buildCatalyst(source,
                new ItemStack(SlashBladeModule.CATALYST_SLASHBLADE.get()), true);
        var main = MaterialInstance.of(DataResource.material(ResourceLocation.parse("sgex:etheric")));
        var rod = MaterialInstance.of(DataResource.material(ResourceLocation.parse("sgex:od")));
        var wood = MaterialInstance.of(DataResource.material(ResourceLocation.parse("silentgear:wood")));
        var input = CraftingInput.of(3, 1, List.of(SlashBladeModule.SLASHBLADE_BLADE.get().create(main),
                SlashBladeModule.SLASHBLADE_SAYA.get().create(rod), SgItems.ROD.get().create(wood)));
        var fresh = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .orElseThrow().value().assemble(input, level.registryAccess());
        var rebuilt = SlashBladeModule.applyKoshirae(
                SlashBladeModule.bewitchedExample(fresh, level.registryAccess()), catalyst);
        var original = BladeStateAccess.of(source).orElseThrow();
        var restored = BladeStateAccess.of(rebuilt).orElseThrow();
        if (original.getModel().isEmpty() || !original.getModel().equals(restored.getModel())
                || !original.getTexture().equals(restored.getTexture())) {
            throw new IllegalStateException("Reconstruction lost the named blade appearance");
        }
        player.getInventory().setItem(0, source);
        player.getInventory().setItem(1, rebuilt);
    }
}
