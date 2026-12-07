package hmjn023.sgex.module.compat.tacz;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

/** Combines TaCZ bullet and gunstock melee damage with SGear attack stats, crits, and traits. */
public final class TaCZModule implements SGEXModule {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> BLITZ_GUN =
            ITEMS.register("blitz_gun", () -> new BlitzGunItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> BLITZ_GUN_BLUEPRINT =
            ITEMS.register("blitz_gun_blueprint", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> CATALYST_KINETIC_GUN =
            ITEMS.register("catalyst_kinetic_gun", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final SGEXModuleRegistry.ModuleSpec SPEC = new SGEXModuleRegistry.ModuleSpec(
            "tacz", Set.of("tacz"), null, TaCZModule.class.getName()
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        ITEMS.register(modEventBus);
        neoForgeEventBus.addListener(TaCZModule::onGunDamage);
    }

    public static float combineDamage(float gunDamage, double gearAttackDamage) {
        if (!Float.isFinite(gunDamage) || gunDamage < 0.0F) {
            return gunDamage;
        }
        return (float) Math.hypot(gunDamage, Math.max(0.0D, gearAttackDamage));
    }

    private static void onGunDamage(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (!CoreHelper.isSilentGearItem(held)) {
            return;
        }
        boolean isTaczProjectile = CompatReflection.matchesModSource(event.getSource(), "tacz");
        boolean isGunstockMelee = event.getSource().getDirectEntity() == player
                && held.getItem() instanceof BlitzGunItem;
        if (!isTaczProjectile && !isGunstockMelee) {
            return;
        }
        double gearDamage = CompatReflection.gearAttackDamage(held);
        float combined = combineDamage(event.getNewDamage(), gearDamage);
        float finalDamage = CompatReflection.applyGearAttack(player, held, event.getEntity(), combined, false);
        event.setNewDamage(finalDamage);
    }
}
