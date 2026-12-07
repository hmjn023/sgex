package hmjn023.sgex.module.compat.mekanism;

import hmjn023.sgex.module.SGEXModuleRegistry;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Optional compat Group A ModuleSpec declarations. */
public final class GroupAModuleSpecs {
    public static final List<SGEXModuleRegistry.ModuleSpec> GROUP_A = List.of(
            spec("mekanism", Set.of("mekanism"), "mekanism.MekanismModule"),
            spec("draconicevolution", Set.of("draconicevolution"), "draconicevolution.DraconicEvolutionModule"),
            spec("avaritia", Set.of("avaritia"), "avaritia.AvaritiaModule"),
            spec("botania", Set.of("botania"), "botania.BotaniaModule"),
            spec("apotheosis", Set.of("apotheosis"), "apotheosis.ApotheosisModule"),
            spec("ars_nouveau", Set.of("ars_nouveau"), "arsnouveau.ArsNouveauModule"),
            spec("create", Set.of("create"), "create.CreateModule"),
            spec("curios", Set.of("curios"), "curios.CuriosModule")
    );

    private static boolean registered;

    private GroupAModuleSpecs() {
    }

    private static SGEXModuleRegistry.ModuleSpec spec(String id, Set<String> requiredMods, String suffix) {
        return new SGEXModuleRegistry.ModuleSpec(
                id,
                new LinkedHashSet<>(requiredMods),
                null,
                "hmjn023.sgex.module.compat." + suffix
        );
    }

    public static synchronized void registerAll() {
        if (registered) {
            return;
        }
        GROUP_A.forEach(SGEXModuleRegistry::register);
        registered = true;
    }
}
