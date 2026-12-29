package hmjn023.sgex.module.compat.curios;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.reflect.Method;
import java.util.Map;

public final class CuriosModule implements SGEXModule {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, SGEX.MODID);

    public static final DeferredHolder<Item, Item> EXHAUSTED_GLOVE = ITEMS.register(
            "exhausted_glove",
            () -> new Item(new Item.Properties().stacksTo(1))
    );
    public static final DeferredHolder<Item, Item> RESONANCE_GAUNTLET = ITEMS.register(
            "resonance_gauntlet",
            () -> new ResonanceGauntletItem(new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> RESONANCE_GAUNTLET_BLUEPRINT = ITEMS.register(
            "resonance_gauntlet_blueprint",
            () -> new Item(new Item.Properties())
    );
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<HomingGearProjectile>>
            RESONANCE_PROJECTILE = ENTITY_TYPES.register(
                    "resonance_tool",
                    () -> net.minecraft.world.entity.EntityType.Builder
                            .<HomingGearProjectile>of(HomingGearProjectile::new, net.minecraft.world.entity.MobCategory.MISC)
                            .sized(0.35F, 0.35F)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .build("sgex:resonance_tool")
            );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        GroupACompatDataComponents.register(modEventBus);
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(CuriosModule::registerPayloads);
        neoForgeEventBus.addListener(CuriosModule::onLivingDeath);
        if (ModList.get().isLoaded("curios")) {
            CuriosApiBridge.register(modEventBus);
        }
    }

    @Override
    public void initializeClient(IEventBus modEventBus) {
        try {
            Class<?> hooks = Class.forName(
                    "hmjn023.sgex.module.compat.curios.CuriosClientHooks",
                    true,
                    CuriosModule.class.getClassLoader()
            );
            Method register = hooks.getMethod("register", IEventBus.class);
            register.invoke(null, modEventBus);
        } catch (ReflectiveOperationException | LinkageError exception) {
            throw new IllegalStateException("Could not initialize Curios client integration", exception);
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                LaunchGauntletPayload.TYPE,
                LaunchGauntletPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof Player player) {
                        ItemStack gauntlet = findGauntlet(player);
                        if (!gauntlet.isEmpty()) {
                            ResonanceGauntletItem.launchNextProjectile(player, gauntlet);
                        }
                    }
                })
        );
    }

    private static ItemStack findGauntlet(Player player) {
        for (ItemStack stack : player.getHandSlots()) {
            if (stack.getItem() instanceof ResonanceGauntletItem) {
                return stack;
            }
        }
        if (ModList.get().isLoaded("curios")) {
            return CuriosApiBridge.findEquippedGauntlet(player);
        }
        return ItemStack.EMPTY;
    }

    /** Returns equipped Silent Gear curios without linking Curios when it is absent. */
    public static Map<String, ItemStack> equippedGear(Player player) {
        return ModList.get().isLoaded("curios") ? CuriosApiBridge.equippedGear(player) : Map.of();
    }

    private static void onLivingDeath(LivingDeathEvent event) {
        var entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }
        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        boolean listed = SGEXConfig.GLOVE_DROP_BLACKLIST.get().contains(entityId);
        boolean allowed = SGEXConfig.GLOVE_DROP_BLACKLIST_AS_WHITELIST.get() ? listed : !listed;
        if (allowed && entity.level().getRandom().nextInt(3001) == 0) {
            ItemEntity drop = new ItemEntity(
                    entity.level(),
                    entity.getX(),
                    entity.getY(),
                    entity.getZ(),
                    new ItemStack(EXHAUSTED_GLOVE.get())
            );
            drop.setDefaultPickUpDelay();
            entity.level().addFreshEntity(drop);
        }
    }
}
