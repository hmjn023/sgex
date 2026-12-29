package hmjn023.sgex.module.compat.mekanism;

import mekanism.api.gear.IModuleHelper;
import mekanism.api.gear.config.ModuleConfig;
import mekanism.api.gear.config.ModuleEnumConfig;
import mekanism.common.content.gear.Module;
import mekanism.common.content.gear.ModuleContainer;
import mekanism.common.util.StorageUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Mekanism-side operations for the optional CC:Tweaked equipment property API. */
public final class MekanicLuaBridge {
    private MekanicLuaBridge() {
    }

    /** Returns current and maximum Mekanism energy, in native units, or an empty array. */
    public static Object[] getEnergy(ItemStack stack) {
        var energy = StorageUtils.getEnergyContainer(stack, 0);
        return energy == null ? new Object[0] : new Object[]{energy.getEnergy(), energy.getMaxEnergy()};
    }

    /** Module registry ID -> config name -> value, using Lua-compatible scalar values. */
    public static Map<String, Object> getModuleData(ItemStack stack) {
        Map<String, Object> result = new LinkedHashMap<>();
        var container = IModuleHelper.INSTANCE.getModuleContainer(stack);
        if (container == null) return result;
        for (var entry : container.modules()) {
            if (!(entry instanceof Module<?> module)) continue;
            String name = module.getDataHolder().unwrapKey().map(key -> key.location().toString()).orElse(null);
            if (name == null) continue;
            Map<String, Object> properties = new LinkedHashMap<>();
            for (ModuleConfig<?> config : module.getConfigs()) {
                Object value = config.get();
                properties.put(config.name().getPath(), value instanceof Enum<?> choice ? choice.name() : value);
            }
            result.put(name, properties);
        }
        return result;
    }

    /** Call on the server thread; returns false for unknown or invalid values and detached items. */
    public static boolean setModuleData(ServerPlayer player, ItemStack stack, String moduleName,
            String configName, Object value) {
        return updateModuleData(player, stack, moduleName, configName, value, true);
    }

    /** Validate before enqueueing work; the setter repeats all checks on the server thread. */
    public static boolean canSetModuleData(ServerPlayer player, ItemStack stack, String moduleName,
            String configName, Object value) {
        return updateModuleData(player, stack, moduleName, configName, value, false);
    }

    private static boolean updateModuleData(ServerPlayer player, ItemStack stack, String moduleName,
            String configName, Object value, boolean apply) {
        if (stack.isEmpty() || player.level().isClientSide()) return false;
        boolean equipped = false;
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            if (player.getItemBySlot(slot) == stack) { equipped = true; break; }
        }
        if (!equipped) return false;
        var container = IModuleHelper.INSTANCE.getModuleContainer(stack);
        if (!(container instanceof ModuleContainer concrete)) return false;
        for (var entry : concrete.modules()) {
            if (!(entry instanceof Module<?> module)) continue;
            ResourceLocation id = module.getDataHolder().unwrapKey().map(key -> key.location()).orElse(null);
            if (id == null || !(id.toString().equals(moduleName) || id.getPath().equals(moduleName))) continue;
            for (ModuleConfig<?> config : module.getConfigs()) {
                if (!(config.name().toString().equals(configName) || config.name().getPath().equals(configName))
                        || config.isConfigDisabled()) continue;
                ModuleConfig<?> updated = withValue(config, value);
                if (updated == null) return false;
                if (apply) concrete.replaceModuleConfig(player.registryAccess(), stack, module.getDataHolder(), updated);
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ModuleConfig<?> withValue(ModuleConfig<?> config, Object value) {
        if (config instanceof ModuleEnumConfig<?> enumConfig) {
            int index = -1;
            if (value instanceof Number number) {
                index = number.intValue();
                if (number.doubleValue() != index) return null;
            } else if (value instanceof String name) {
                for (int i = 0; i < enumConfig.getEnumConstants().size(); i++) {
                    if (enumConfig.getEnumConstants().get(i).name().equalsIgnoreCase(name)) { index = i; break; }
                }
            }
            return index < 0 || index >= enumConfig.getEnumConstants().size() ? null : enumConfig.with(index);
        }
        Object current = config.get();
        if (current instanceof Boolean && value instanceof Boolean) return ((ModuleConfig) config).with(value);
        if (current instanceof Integer && value instanceof Number number) {
            int converted = number.intValue();
            return number.doubleValue() == converted ? ((ModuleConfig) config).with(converted) : null;
        }
        return null;
    }
}
