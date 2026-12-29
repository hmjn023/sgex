package hmjn023.sgex.module.compat.jei;

import hmjn023.sgex.client.screen.FluidTransmuterScreen;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Optional;

/** Exposes the displayed contents of both tanks to JEI's recipe/usage keys. */
final class FluidTransmuterGuiHandler implements IGuiContainerHandler<FluidTransmuterScreen> {
    @Override
    public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(
            IClickableIngredientFactory factory, FluidTransmuterScreen screen, double mouseX, double mouseY
    ) {
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();
        int x = (int) Math.floor(mouseX) - left;
        int y = (int) Math.floor(mouseY) - top;
        if (inside(x, y, FluidTransmuterScreen.INPUT_TANK_X, FluidTransmuterScreen.INPUT_TANK_Y,
                FluidTransmuterScreen.INPUT_TANK_WIDTH, FluidTransmuterScreen.INPUT_TANK_HEIGHT)) {
            return ingredient(factory, screen.getMenu().inputFluidId(), screen.getMenu().inputAmount(),
                    left + FluidTransmuterScreen.INPUT_TANK_X, top + FluidTransmuterScreen.INPUT_TANK_Y,
                    FluidTransmuterScreen.INPUT_TANK_WIDTH, FluidTransmuterScreen.INPUT_TANK_HEIGHT);
        }
        if (inside(x, y, FluidTransmuterScreen.OUTPUT_TANK_X, FluidTransmuterScreen.OUTPUT_TANK_Y,
                FluidTransmuterScreen.OUTPUT_TANK_WIDTH, FluidTransmuterScreen.OUTPUT_TANK_HEIGHT)) {
            return ingredient(factory, screen.getMenu().outputFluidId(), screen.getMenu().outputAmount(),
                    left + FluidTransmuterScreen.OUTPUT_TANK_X, top + FluidTransmuterScreen.OUTPUT_TANK_Y,
                    FluidTransmuterScreen.OUTPUT_TANK_WIDTH, FluidTransmuterScreen.OUTPUT_TANK_HEIGHT);
        }
        for (int i = 0; i < 6; i++) {
            int tankX = 75 + (i % 2) * 17;
            int tankY = 18 + (i / 2) * 16;
            if (inside(x, y, tankX, tankY, 15, 14)) {
                return ingredient(factory, screen.getMenu().neighborFluidId(i), screen.getMenu().neighborAmount(i),
                        left + tankX, top + tankY, 15, 14);
            }
        }
        return Optional.empty();
    }

    static boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private static Optional<? extends IClickableIngredient<?>> ingredient(
            IClickableIngredientFactory factory, int fluidId, int amount,
            int left, int top, int width, int height
    ) {
        Fluid fluid = fluidId < 0 ? Fluids.EMPTY : BuiltInRegistries.FLUID.byId(fluidId);
        if (fluid == null || fluid == Fluids.EMPTY || amount <= 0) {
            return Optional.empty();
        }
        return factory.createBuilder(NeoForgeTypes.FLUID_STACK, new FluidStack(fluid, amount))
                .buildWithArea(left, top, width, height);
    }
}
