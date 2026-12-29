package hmjn023.sgex.util;

import net.minecraft.resources.ResourceLocation;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;

/** Maps the original shader-bearing materials, separately for each rendered gear part. */
public final class MaterialShaderSelector {
    private MaterialShaderSelector() {}

    /** -1 means Cosmic, 1-4 the four Draconic Evolution materials, 0 no overlay. */
    public static int visualFor(PartInstance part) {
        if (part == null || !part.isValid()) return 0;
        int tier = 0;
        for (MaterialInstance material : part.getMaterials()) {
            ResourceLocation id = material.getId();
            if (id.getPath().equals("infinity")
                    && (id.getNamespace().equals("sgex") || id.getNamespace().equals("sakuratinker"))) return -1;
            if (!id.getNamespace().equals("sgex")) continue;
            tier = Math.max(tier, switch (id.getPath()) {
                case "draconium" -> 1;
                case "wyvern" -> 2;
                case "draconic" -> 3;
                case "chaotic" -> 4;
                default -> 0;
            });
        }
        return tier;
    }
}
