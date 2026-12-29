// SPDX-License-Identifier: GPL-3.0-only
// Integration based on TicEXArsModule (LGPL-3.0-only), (c) 2025, 2026 Moffy.
// Adapted for Silent Gear by hmjn023, 2026-12-30. See THIRD_PARTY_NOTICES.md.

package hmjn023.sgex.mixin.arsnouveau;

import hmjn023.sgex.mixin.CompatMixinPlugin;
import net.neoforged.fml.loading.FMLLoader;

public final class ArsNouveauMixinPlugin extends CompatMixinPlugin {
    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return super.shouldApplyMixin(targetClassName, mixinClassName)
                && (!mixinClassName.endsWith(".ArcanistArmorEventsMixin")
                        || FMLLoader.getLoadingModList().getModFileById("allthearcanistgear") != null);
    }

    @Override
    protected String requiredModId() {
        return "ars_nouveau";
    }
}
