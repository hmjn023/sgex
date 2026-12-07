package hmjn023.sgex.module.compat.jei;

import mezz.jei.api.runtime.IJeiRuntime;

import java.util.List;

/**
 * Direct JEI runtime bridge isolated from {@link JEIModule} so JEI remains optional at runtime.
 */
final class JeiRuntimeBridge {
    private JeiRuntimeBridge() {
    }

    static boolean showFluidTransmutationCategory(Object runtimeObject) {
        if (!(runtimeObject instanceof IJeiRuntime runtime)) {
            return false;
        }
        runtime.getRecipesGui().showTypes(List.of(FluidTransmutationCategory.RECIPE_TYPE));
        return true;
    }
}
