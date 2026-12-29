package hmjn023.sgex.trait;

import hmjn023.sgex.SGEX;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gear.api.traits.TraitEffectType;
import net.silentchaos512.gear.setup.SgRegistries;

public final class SGEXTraits {
    private static final DeferredRegister<TraitEffectType<?>> EFFECT_TYPES = DeferredRegister.create(
            SgRegistries.TRAIT_EFFECT_TYPE_KEY,
            SGEX.MODID
    );

    public static final DeferredHolder<TraitEffectType<?>, TraitEffectType<SGEXMaterialTraitEffect>> MATERIAL_EFFECT =
            EFFECT_TYPES.register("material_effect", () -> new TraitEffectType<>(
                    SGEXMaterialTraitEffect.CODEC,
                    SGEXMaterialTraitEffect.STREAM_CODEC,
                    "SGEX material trait effect"
            ));

    private SGEXTraits() {
    }

    public static void register(IEventBus modEventBus) {
        EFFECT_TYPES.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(SGEXTraitEventHandlers::onCriticalHit);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SGEXTraitEventHandlers::captureCriticalHit);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SGEXTraitEventHandlers::onIncomingDeflection);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SGEXTraitEventHandlers::onTelescopeProtection);
        NeoForge.EVENT_BUS.addListener(SGEXTraitEventHandlers::onLivingDamagePost);
        NeoForge.EVENT_BUS.addListener(SGEXTraitEventHandlers::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(SGEXTraitEventHandlers::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(SGEXTraitEventHandlers::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(SGEXTraitEventHandlers::onProjectileImpact);
        NeoForge.EVENT_BUS.addListener(SGEXTraitEventHandlers::onLeftClickBlock);
        NeoForge.EVENT_BUS.addListener(SGEXTraitEventHandlers::onBreakSpeed);
    }
}
