package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.client.screen.FluidTransmuterScreen;
import hmjn023.sgex.recipe.CatalystSmithingRecipe;
import hmjn023.sgex.recipe.ReconstructionRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

@JeiPlugin
public final class SGEXJeiPlugin implements IModPlugin {
    private List<ItemStack> weaponExamples = List.of();
    private static final ResourceLocation PLUGIN_UID =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        weaponExamples = ReconstructionExtension.examples();
        registration.addExtraItemStacks(weaponExamples);
    }

    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registration) {
        registration.getCraftingCategory().addExtension(ReconstructionRecipe.class,
                new ReconstructionExtension(weaponExamples));
        registration.getSmithingCategory().addExtension(CatalystSmithingRecipe.class,
                new CatalystExtension(weaponExamples));
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new ExtractionCategory(registration.getJeiHelpers().getGuiHelper()),
                new FluidTransmutationCategory(registration.getJeiHelpers().getGuiHelper())
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ReconstructionExtension.registerParts(registration);
        var extractions = new ExtractionExamples();
        new CoreRecipeExamples(extractions).register(registration);
        registration.addRecipes(ExtractionCategory.TYPE, extractions.build());
        net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("sgex:exhausted_glove"))
                .ifPresent(glove -> registration.addItemStackInfo(new ItemStack(glove),
                        net.minecraft.network.chat.Component.translatable("tooltip.sgex.glove_drop")));
        ReconstructionExtension.registerKoshirae(registration, weaponExamples);
        registration.addRecipes(
                FluidTransmutationCategory.RECIPE_TYPE,
                JEIModule.fluidTransmutationRecipes()
        );
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(SGEXBlocks.GEAR_WORKBENCH.get(), ExtractionCategory.TYPE);
        registration.addRecipeCatalyst(
                SGEXBlocks.FLUID_TRANSMUTER.get(),
                FluidTransmutationCategory.RECIPE_TYPE
        );
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(FluidTransmuterScreen.class, new FluidTransmuterGuiHandler());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        JEIModule.bindRuntime(jeiRuntime);
    }

    @Override
    public void onRuntimeUnavailable() {
        JEIModule.bindRuntime(null);
    }
}
