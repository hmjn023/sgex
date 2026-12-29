package hmjn023.sgex.module.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.client.screen.FluidTransmuterScreen;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class SGEXJeiPlugin implements IModPlugin {
    private static final ResourceLocation PLUGIN_UID =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new FluidTransmutationCategory(registration.getJeiHelpers().getGuiHelper())
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(
                FluidTransmutationCategory.RECIPE_TYPE,
                JEIModule.fluidTransmutationRecipes()
        );
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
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
