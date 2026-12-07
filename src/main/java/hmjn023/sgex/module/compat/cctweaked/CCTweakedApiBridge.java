package hmjn023.sgex.module.compat.cctweaked;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import dan200.computercraft.api.pocket.AbstractPocketUpgrade;
import dan200.computercraft.api.pocket.IPocketAccess;
import dan200.computercraft.api.pocket.IPocketUpgrade;
import dan200.computercraft.api.upgrades.UpgradeType;
import hmjn023.sgex.SGEX;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Direct CC:Tweaked 1.21.1 API integration isolated from core classes so CC:Tweaked remains optional at runtime.
 */
final class CCTweakedApiBridge {
    private static final DeferredRegister<UpgradeType<? extends IPocketUpgrade>> POCKET_UPGRADES =
            DeferredRegister.create(IPocketUpgrade.typeRegistry(), SGEX.MODID);

    public static final DeferredHolder<UpgradeType<? extends IPocketUpgrade>, UpgradeType<ModemPocketUpgrade>>
            MODEM_POCKET_UPGRADE = POCKET_UPGRADES.register(
                    "modem",
                    () -> UpgradeType.simpleWithCustomItem(ModemPocketUpgrade::new)
            );

    private static final Set<ModemCorePeripheral> ATTACHED_PERIPHERALS = ConcurrentHashMap.newKeySet();

    private CCTweakedApiBridge() {
    }

    static void register(IEventBus modEventBus) {
        POCKET_UPGRADES.register(modEventBus);
        modEventBus.addListener(CCTweakedApiBridge::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Touch PeripheralCapability.get() during capability registration so CC:Tweaked peripheral capability is bound.
        PeripheralCapability.get();
    }

    static void registerPeripheral(ModemCorePeripheral peripheral) {
        ATTACHED_PERIPHERALS.add(peripheral);
    }

    static void unregisterPeripheral(ModemCorePeripheral peripheral) {
        ATTACHED_PERIPHERALS.remove(peripheral);
    }

    static void dispatchEvent(Player player, String eventName, String detail) {
        Object[] args = detail.isEmpty()
                ? new Object[]{player.getGameProfile().getName()}
                : new Object[]{player.getGameProfile().getName(), detail};

        Set<Integer> notifiedComputerIds = new HashSet<>();
        UUID targetId = player.getUUID();
        for (ModemCorePeripheral peripheral : ATTACHED_PERIPHERALS) {
            if (targetId.equals(peripheral.playerId())) {
                peripheral.queueEvent(eventName, args, notifiedComputerIds);
            }
        }

        if (player.level() instanceof ServerLevel serverLevel) {
            queueEventToInventoryPocketComputers(player, serverLevel, eventName, args, notifiedComputerIds);
        }
    }

    private static void queueEventToInventoryPocketComputers(
            Player player,
            ServerLevel serverLevel,
            String eventName,
            Object[] args,
            Set<Integer> notifiedComputerIds
    ) {
        try {
            ClassLoader loader = CCTweakedApiBridge.class.getClassLoader();
            Class<?> pocketItemClass = Class.forName(
                    "dan200.computercraft.shared.pocket.items.PocketComputerItem", false, loader
            );
            Method getServerComputer = pocketItemClass.getMethod("getServerComputer", ServerLevel.class, ItemStack.class);
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (!pocketItemClass.isInstance(stack.getItem())) {
                    continue;
                }
                Object serverComputer = getServerComputer.invoke(null, serverLevel, stack);
                if (serverComputer == null) {
                    continue;
                }
                Method getId = serverComputer.getClass().getMethod("getID");
                int id = (Integer) getId.invoke(serverComputer);
                if (!notifiedComputerIds.add(id)) {
                    continue;
                }
                Method queueEvent = serverComputer.getClass().getMethod("queueEvent", String.class, Object[].class);
                queueEvent.invoke(serverComputer, eventName, args);
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Fallback reflection is best-effort for un-upgraded pocket computers.
        }
    }

    public static final class ModemPocketUpgrade extends AbstractPocketUpgrade {
        public ModemPocketUpgrade(ItemStack stack) {
            super("upgrade.sgex.modem.adjective", stack);
        }

        @Override
        public UpgradeType<? extends IPocketUpgrade> getType() {
            return MODEM_POCKET_UPGRADE.get();
        }

        @Override
        public IPeripheral createPeripheral(IPocketAccess pocket) {
            return new ModemCorePeripheral(pocket);
        }

        @Override
        public void update(IPocketAccess pocket, IPeripheral peripheral) {
            if (peripheral instanceof ModemCorePeripheral modem) {
                modem.refreshPlayerRegistration();
            }
        }
    }
}
