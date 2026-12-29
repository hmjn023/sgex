package hmjn023.sgex.module.compat.irons;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;
import java.util.List;

/** Bridges Iron's spell damage into Silent Gear's attack damage and attack traits. */
public final class IronsSpellbookModule implements SGEXModule {
    private static final String MOD_ID = "irons_spellbooks";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final ResourceLocation OVERCASTING_TRAIT = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "overcasting");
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
        return (float) Math.hypot(spellDamage, gearAttackDamage);
    }

    public static boolean isSpell(DamageSource source) {
        return ModList.get().isLoaded(MOD_ID) && IronsSpellbookApiBridge.isSpell(source);
    }

    public static boolean isSpellProjectile(net.minecraft.world.entity.Entity entity) {
        return ModList.get().isLoaded(MOD_ID) && IronsSpellbookApiBridge.isSpellProjectile(entity);
    }

    public static ItemStack equippedBook(Player player) {
        return ModList.get().isLoaded(MOD_ID) ? IronsSpellbookApiBridge.findOvercastingGear(player) : ItemStack.EMPTY;
    }

    public static ItemStack spellWeapon(Player player, DamageSource source) {
        return ModList.get().isLoaded(MOD_ID) ? IronsSpellbookApiBridge.spellWeapon(player, source) : ItemStack.EMPTY;
    }

    public static boolean isOvercastingHost(ItemStack stack) {
        return REVIVAL_SPELLBOOK.isBound() && stack.is(REVIVAL_SPELLBOOK.get());
    }

    public static List<String> getAllSpells(Player player) {
        return ModList.get().isLoaded(MOD_ID) ? IronsSpellbookApiBridge.getAllSpells(player) : List.of();
    }

    public static List<String> getAllSpells(ItemStack stack) {
        return ModList.get().isLoaded(MOD_ID) ? IronsSpellbookApiBridge.getAllSpells(stack) : List.of();
    }

    public static float getIronsMana(Player player) {
        return ModList.get().isLoaded(MOD_ID) ? IronsSpellbookApiBridge.getMana(player) : 0.0F;
    }

    public static String getIronsSpellName(Player player, int page) {
        return ModList.get().isLoaded(MOD_ID) ? IronsSpellbookApiBridge.getSpellName(player, page) : "";
    }

    public static String getIronsSpellName(ItemStack stack, int page) {
        return ModList.get().isLoaded(MOD_ID) ? IronsSpellbookApiBridge.getSpellName(stack, page) : "";
    }

    public static float getIronsSpellCooldown(Player player, int page) {
        return ModList.get().isLoaded(MOD_ID) ? IronsSpellbookApiBridge.getSpellCooldown(player, page) : 0.0F;
    }

    public static float getIronsSpellCooldown(Player player, ItemStack stack, int page) {
        return ModList.get().isLoaded(MOD_ID) ? IronsSpellbookApiBridge.getSpellCooldown(player, stack, page) : 0.0F;
    }

    public static boolean castIronsSpell(Player player, int page) {
        return ModList.get().isLoaded(MOD_ID) && IronsSpellbookApiBridge.castSpell(player, page);
    }

    public static boolean canCastIronsSpell(Player player, ItemStack stack, int page) {
        return ModList.get().isLoaded(MOD_ID) && IronsSpellbookApiBridge.canCastSpell(player, stack, page);
    }

    public static boolean castIronsSpell(Player player, ItemStack stack, int page) {
        return ModList.get().isLoaded(MOD_ID) && IronsSpellbookApiBridge.castSpell(player, stack, page);
    }
}
