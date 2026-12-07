package hmjn023.sgex.module.compat.irons;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

/** Bridges Iron's spell damage into Silent Gear's attack/magic damage and attack traits. */
public final class IronsSpellbookModule implements SGEXModule {
    private static final String MOD_ID = "irons_spellbooks";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> REVIVAL_SPELLBOOK = ITEMS.register(
            "revival_spellbook",
            () -> ModList.get().isLoaded(MOD_ID)
                    ? IronsSpellbookApiBridge.createRevivalSpellbook(new Item.Properties())
                    : new RevivalSpellbookItem(new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> REVIVAL_SPELLBOOK_BLUEPRINT =
            ITEMS.register("revival_spellbook_blueprint", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> CATALYST_IRONS_SPELLBOOK =
            ITEMS.register("catalyst_irons_spellbook", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final SGEXModuleRegistry.ModuleSpec SPEC = new SGEXModuleRegistry.ModuleSpec(
            MOD_ID, Set.of(MOD_ID), null, IronsSpellbookModule.class.getName()
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        ITEMS.register(modEventBus);
        if (ModList.get().isLoaded(MOD_ID)) {
            IronsSpellbookApiBridge.initialize(modEventBus, neoForgeEventBus);
        }
    }

    public static float combineOvercastingDamage(float spellDamage, double gearAttackDamage, double gearMagicDamage) {
        if (!Float.isFinite(spellDamage) || spellDamage < 0.0F) {
            return spellDamage;
        }
        double gearDamage = Math.max(0.0D, gearAttackDamage) + Math.max(0.0D, gearMagicDamage);
        return (float) Math.hypot(spellDamage, gearDamage);
    }

    static boolean isOvercastingHost(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == REVIVAL_SPELLBOOK.get() || stack.getItem() instanceof RevivalSpellbookItem) {
            return true;
        }
        return CoreHelper.isSilentGearItem(stack)
                && CoreEffectHandlers.effectiveTraitLevel(stack, "overcasting") > 0;
    }
}
