package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.module.compat.slashblade.SlashBladeModule;
import hmjn023.sgex.recipe.CatalystSmithingRecipe;
import hmjn023.sgex.registry.SGEXDataComponents;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.recipe.category.extensions.vanilla.smithing.ISmithingCategoryExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;

final class CatalystExtension implements ISmithingCategoryExtension<CatalystSmithingRecipe> {
    private final List<ItemStack> sources;

    CatalystExtension(List<ItemStack> examples) {
        sources = new java.util.ArrayList<>();
        if (net.neoforged.fml.ModList.get().isLoaded("slashblade")) {
            var blade = SlashBladeModule.exampleSource(Minecraft.getInstance().level.registryAccess());
            if (!blade.isEmpty()) sources.add(blade);
        }
        examples.stream()
                .map(stack -> stack.getOrDefault(SGEXDataComponents.RECONSTRUCTION_CATALYST.get(),
                        ItemContainerContents.EMPTY).copyOne())
                .map(stack -> stack.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                        ItemContainerContents.EMPTY).copyOne())
                .filter(stack -> !stack.isEmpty()).forEach(sources::add);
    }

    @Override
    public <T extends IIngredientAcceptor<T>> void setTemplate(CatalystSmithingRecipe recipe, T slot) {
        slot.addIngredients(recipe.templateIngredient());
    }

    @Override
    public <T extends IIngredientAcceptor<T>> void setBase(CatalystSmithingRecipe recipe, T slot) {
        sources.stream().filter(recipe.baseIngredient()).findFirst().ifPresentOrElse(slot::addItemStack,
                () -> slot.addIngredients(recipe.baseIngredient()));
    }

    @Override
    public <T extends IIngredientAcceptor<T>> void setAddition(CatalystSmithingRecipe recipe, T slot) {
        slot.addIngredients(recipe.additionIngredient());
    }

    @Override
    public <T extends IIngredientAcceptor<T>> void setOutput(CatalystSmithingRecipe recipe, T slot) {
        slot.addItemStack(recipe.getResultItem(Minecraft.getInstance().level.registryAccess()));
    }
}
