package hmjn023.sgex.module.compat.productivemetalworks;

import net.minecraft.core.HolderLookup;

/** Implemented by the optional casting-table mixin. */
public interface CastingSafety {
    void sgex$discardUncommittedIfStopped();
    void sgex$beginTick(HolderLookup.Provider registries);
    void sgex$endTick(HolderLookup.Provider registries);
    void sgex$validateSourceWhileCooling(HolderLookup.Provider registries);
}
