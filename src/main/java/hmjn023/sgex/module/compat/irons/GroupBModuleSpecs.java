package hmjn023.sgex.module.compat.irons;

import hmjn023.sgex.module.SGEXModuleRegistry;
import net.neoforged.api.distmarker.Dist;

import java.util.List;
import java.util.Set;

/** Optional compat Group B ModuleSpec declarations. */
public final class GroupBModuleSpecs {
    public static final List<SGEXModuleRegistry.ModuleSpec> GROUP_B = List.of(
            spec("irons_spellbooks", "irons_spellbooks", null, "irons.IronsSpellbookModule"),
            spec("projecte", "projecte", null, "projecte.ProjectEModule"),
            spec("psi", "psi", null, "psi.PsiModule"),
            spec("slashblade", "slashblade", null, "slashblade.SlashBladeModule"),
            spec("tacz", "tacz", null, "tacz.TaCZModule"),
            spec("computercraft", "computercraft", null, "cctweaked.CCTweakedModule"),
            spec("jei", "jei", Dist.CLIENT, "jei.JEIModule"),
            spec("productivemetalworks", "productivemetalworks", null,
                    "productivemetalworks.ProductiveMetalworksModule"),
            spec("fantasy_ending", "fantasy_ending", null, "fantasyending.FantasyEndingModule")
    );

    private GroupBModuleSpecs() {
    }

    private static boolean registered;

    public static synchronized void registerAll() {
        if (registered) {
            return;
        }
        GROUP_B.forEach(SGEXModuleRegistry::register);
        registered = true;
    }

    private static SGEXModuleRegistry.ModuleSpec spec(String id, String requiredMod, Dist dist, String suffix) {
        return new SGEXModuleRegistry.ModuleSpec(
                id,
                Set.of(requiredMod),
                dist,
                "hmjn023.sgex.module.compat." + suffix
        );
    }
}
