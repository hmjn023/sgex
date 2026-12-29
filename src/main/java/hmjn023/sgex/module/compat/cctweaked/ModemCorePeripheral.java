package hmjn023.sgex.module.compat.cctweaked;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.pocket.IPocketAccess;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.module.compat.irons.IronsSpellbookModule;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * CC:Tweaked peripheral exposing SGEX Modem Core status, installed cores, and feature toggles to Lua.
 */
public final class ModemCorePeripheral implements IPeripheral {
    public static final String PERIPHERAL_TYPE = "sgex_modem";

    private final Supplier<@Nullable Player> playerSupplier;
    private final Set<IComputerAccess> attachedComputers = ConcurrentHashMap.newKeySet();
    private volatile @Nullable UUID lastPlayerId;

    public ModemCorePeripheral(IPocketAccess pocket) {
        this(() -> pocket.getEntity() instanceof Player player ? player : null);
    }

    public ModemCorePeripheral(Supplier<@Nullable Player> playerSupplier) {
        this.playerSupplier = playerSupplier;
        Player player = playerSupplier.get();
        this.lastPlayerId = player == null ? null : player.getUUID();
    }

    @Override
    public String getType() {
        return PERIPHERAL_TYPE;
    }

    @Override
    public void attach(IComputerAccess computer) {
        attachedComputers.add(computer);
        refreshPlayerRegistration();
        CCTweakedApiBridge.registerPeripheral(this);
    }

    @Override
    public void detach(IComputerAccess computer) {
        attachedComputers.remove(computer);
        if (attachedComputers.isEmpty()) {
            CCTweakedApiBridge.unregisterPeripheral(this);
        }
    }

    @Override
    public @Nullable Object getTarget() {
        return playerSupplier.get();
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ModemCorePeripheral otherModem)) {
            return false;
        }
        Player selfPlayer = playerSupplier.get();
        Player otherPlayer = otherModem.playerSupplier.get();
        if (selfPlayer == null || otherPlayer == null) {
            return false;
        }
        return selfPlayer.getUUID().equals(otherPlayer.getUUID());
    }

    @Nullable UUID playerId() {
        Player player = playerSupplier.get();
        if (player != null) {
            lastPlayerId = player.getUUID();
        }
        return lastPlayerId;
    }

    void refreshPlayerRegistration() {
        Player player = playerSupplier.get();
        if (player != null) {
            UUID currentId = player.getUUID();
            if (!currentId.equals(lastPlayerId)) {
                lastPlayerId = currentId;
                CCTweakedApiBridge.registerPeripheral(this);
            }
        }
    }

    void queueEvent(String eventName, Object[] args, Set<Integer> notifiedComputerIds) {
        for (IComputerAccess computer : attachedComputers) {
            notifiedComputerIds.add(computer.getID());
            computer.queueEvent(eventName, args);
        }
    }

    @LuaFunction(mainThread = true)
    public Map<String, Object> getPlayerStatus() throws LuaException {
        Player player = requirePlayer();
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("player", player.getGameProfile().getName());
        status.put("uuid", player.getUUID().toString());
        status.put("health", (double) player.getHealth());
        status.put("maxHealth", (double) player.getMaxHealth());
        status.put("foodLevel", player.getFoodData().getFoodLevel());
        status.put("saturation", (double) player.getFoodData().getSaturationLevel());
        status.put("onGround", player.onGround());
        status.put("x", player.getX());
        status.put("y", player.getY());
        status.put("z", player.getZ());
        status.put("dimension", player.level().dimension().location().toString());
        status.put("modemActive", CCTweakedModule.modemEnabled(player));
        return status;
    }

    @LuaFunction(mainThread = true)
    public List<Map<String, Object>> getInstalledCores() throws LuaException {
        Player player = requirePlayer();
        List<Map<String, Object>> cores = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            for (CoreAttachment core : CoreHelper.getInstalledCores(stack).entries()) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("slot", slot);
                entry.put("id", core.coreId().toString());
                entry.put("family", core.familyId().toString());
                entry.put("level", core.level());
                cores.add(entry);
            }
        }
        return cores;
    }

    @LuaFunction(mainThread = true)
    public boolean isModemActive() {
        Player player = playerSupplier.get();
        return player != null && CCTweakedModule.modemEnabled(player);
    }

    @LuaFunction(mainThread = true)
    public Map<String, Object> getFeatureStates() throws LuaException {
        return CCTweakedModule.featureStates(requirePlayer());
    }

    @LuaFunction(mainThread = true)
    public boolean setFeatureEnabled(String feature, boolean enabled) throws LuaException {
        return CCTweakedModule.setFeatureEnabled(requirePlayer(), feature, enabled);
    }

    @LuaFunction(mainThread = true)
    public List<String> getAllSpells() throws LuaException {
        return IronsSpellbookModule.getAllSpells(requirePlayer());
    }

    @LuaFunction(mainThread = true)
    public float getIronsMana() throws LuaException {
        return IronsSpellbookModule.getIronsMana(requirePlayer());
    }

    @LuaFunction(mainThread = true)
    public String getIronsSpellName(int page) throws LuaException {
        return IronsSpellbookModule.getIronsSpellName(requirePlayer(), page);
    }

    @LuaFunction(mainThread = true)
    public float getIronsSpellCooldown(int page) throws LuaException {
        return IronsSpellbookModule.getIronsSpellCooldown(requirePlayer(), page);
    }

    @LuaFunction(mainThread = true)
    public boolean castIronsSpell(int page) throws LuaException {
        return IronsSpellbookModule.castIronsSpell(requirePlayer(), page);
    }

    private Player requirePlayer() throws LuaException {
        Player player = playerSupplier.get();
        if (player == null) {
            throw new LuaException("Modem core peripheral is not attached to a player");
        }
        return player;
    }
}
