package hmjn023.sgex.module.compat.cctweaked;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.lua.ILuaFunction;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import dan200.computercraft.api.pocket.AbstractPocketUpgrade;
import dan200.computercraft.api.pocket.IPocketAccess;
import dan200.computercraft.api.pocket.IPocketUpgrade;
import dan200.computercraft.api.upgrades.UpgradeType;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.compat.irons.IronsSpellbookModule;
import hmjn023.sgex.module.compat.arsnouveau.ArsNouveauModule;
import hmjn023.sgex.module.compat.avaritia.AvaritiaModule;
import hmjn023.sgex.module.compat.curios.CuriosModule;
import hmjn023.sgex.module.compat.curios.ResonanceGauntletItem;
import hmjn023.sgex.module.compat.draconicevolution.DraconicEvolutionModule;
import hmjn023.sgex.module.compat.mekanism.MekanicLuaBridge;
import hmjn023.sgex.module.compat.projecte.ProjectEModule;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.setup.gear.GearTypes;
import hmjn023.sgex.module.compat.psi.PsiModule;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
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

    static void dispatchEvent(Player player, String eventName, Object... details) {
        Object[] args;
        Map<String, Object> playerMap = entityMap(player);
        playerMap.put("getProperties", (ILuaFunction) arguments -> MethodResult.of(equipmentProperties(player)));
        playerMap.put("getProps", playerMap.get("getProperties"));
        if (eventName.equals("player_attack")) {
            args = new Object[]{playerMap, details.length > 0 && details[0] instanceof Entity entity
                    ? entityMap(entity) : Map.of()};
        } else if (eventName.equals("player_hurt")) {
            args = new Object[]{details.length > 0 && details[0] instanceof Entity entity
                    ? entityMap(entity) : Map.of(), playerMap};
        } else if (details.length > 0 && details[0] instanceof String detail) {
            args = new Object[]{playerMap, detail};
        } else {
            args = new Object[]{playerMap};
        }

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

    /** TiCEX exposes per-equipment Lua property tables, rather than one flat feature map. */
    private static Map<String, Object> equipmentProperties(Player player) {
        Map<String, Object> equipment = new LinkedHashMap<>();
        Map<String, ItemStack> equipped = new LinkedHashMap<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            equipped.put(slot.getName(), player.getItemBySlot(slot));
        }
        equipped.putAll(CuriosModule.equippedGear(player));
        for (var equippedEntry : equipped.entrySet()) {
            ItemStack stack = equippedEntry.getValue();
            Map<String, Object> properties = new LinkedHashMap<>();
            if (CoreEffectHandlers.effectiveTraitLevel(stack, "deflection") > 0) {
                properties.put("isEnabled", (ILuaFunction) args ->
                        MethodResult.of(CCTweakedModule.isFeatureEnabled(player, "deflection")));
                properties.put("setEnabled", (ILuaFunction) args -> {
                    boolean enabled = args.getBoolean(0);
                    player.getServer().execute(() -> CCTweakedModule.setFeatureEnabled(player, "deflection", enabled));
                    return MethodResult.of();
                });
            }
            if (PsiModule.hasPsiCore(stack)) {
                properties.put("getPsiAmount", (ILuaFunction) args -> MethodResult.of(PsiModule.getPsiAmount(player)));
                properties.put("getAutoSpelling", (ILuaFunction) args ->
                        MethodResult.of(PsiModule.isAutoCastingEnabled(player, stack)));
                properties.put("setAutoSpelling", (ILuaFunction) args -> {
                    boolean enabled = args.getBoolean(0);
                    player.getServer().execute(() -> PsiModule.setAutoCastingEnabled(stack, enabled));
                    return MethodResult.of();
                });
                properties.put("castPsiSpell", (ILuaFunction) args -> {
                    player.getServer().execute(() -> PsiModule.castSpell(player, stack));
                    return MethodResult.of(true);
                });
            }
            if (CoreEffectHandlers.effectiveTraitLevel(stack, "overcasting") > 0) {
                properties.put("getAllSpells", (ILuaFunction) args ->
                        MethodResult.of(IronsSpellbookModule.getAllSpells(stack)));
                properties.put("getIronsMana", (ILuaFunction) args ->
                        MethodResult.of(IronsSpellbookModule.getIronsMana(player)));
                properties.put("getIronsSpellName", (ILuaFunction) args ->
                        MethodResult.of(IronsSpellbookModule.getIronsSpellName(stack, args.getInt(0))));
                properties.put("getIronsSpellCooldown", (ILuaFunction) args ->
                        MethodResult.of(IronsSpellbookModule.getIronsSpellCooldown(player, stack, args.getInt(0))));
                properties.put("castIronsSpell", (ILuaFunction) args -> {
                    int page = args.getInt(0);
                    if (!IronsSpellbookModule.canCastIronsSpell(player, stack, page)) {
                        return MethodResult.of(false);
                    }
                    player.getServer().execute(() -> IronsSpellbookModule.castIronsSpell(player, stack, page));
                    return MethodResult.of(true);
                });
            }
            if (ArsNouveauModule.hasReactive(stack)) {
                properties.put("castArsSpell", (ILuaFunction) args -> {
                    player.getServer().execute(() -> ArsNouveauModule.castReactiveSpell(player, stack));
                    return MethodResult.of(true);
                });
            }
            if (ModList.get().isLoaded("projecte") && stack.getItem() instanceof GearItem gear
                    && gear.getGearType().matches(GearTypes.HELMET.get())
                    && (ProjectEModule.hasRebuiltAbility(stack, EquipmentSlot.HEAD)
                    || CoreHelper.hasCore(stack, ResourceLocation.fromNamespaceAndPath("sgex", "abyssal")))) {
                properties.put("isNightVisionEnabled", (ILuaFunction) args ->
                        MethodResult.of(ProjectEModule.isNightVisionEnabled(stack)));
                properties.put("setNightVision", (ILuaFunction) args -> {
                    boolean enabled = args.getBoolean(0);
                    player.getServer().execute(() -> ProjectEModule.setNightVisionEnabled(stack, enabled));
                    return MethodResult.of(true);
                });
            }
            if (ModList.get().isLoaded("projecte") && stack.getItem() instanceof GearItem gear
                    && gear.getGearType().matches(GearTypes.BOOTS.get())
                    && (ProjectEModule.hasRebuiltAbility(stack, EquipmentSlot.FEET)
                    || CoreHelper.hasCore(stack, ResourceLocation.fromNamespaceAndPath("sgex", "hurricane")))) {
                properties.put("isStepAssistEnabled", (ILuaFunction) args ->
                        MethodResult.of(ProjectEModule.isStepAssistEnabled(stack)));
                properties.put("setStepAssist", (ILuaFunction) args -> {
                    boolean enabled = args.getBoolean(0);
                    player.getServer().execute(() -> ProjectEModule.setStepAssistEnabled(stack, enabled));
                    return MethodResult.of(true);
                });
            }
            if (stack.getItem() instanceof ResonanceGauntletItem) {
                properties.put("shootTool", (ILuaFunction) args -> {
                    player.getServer().execute(() -> ResonanceGauntletItem.launchNextProjectile(player, stack, false));
                    return MethodResult.of(true);
                });
            }
            if (CoreEffectHandlers.effectiveTraitLevel(stack, "omnipotence") > 0) {
                properties.put("setSlaughterAll", (ILuaFunction) args -> {
                    boolean enabled = args.getBoolean(0);
                    player.getServer().execute(() -> AvaritiaModule.setSlaughterAll(stack, enabled));
                    return MethodResult.of(true);
                });
                properties.put("annihilate", (ILuaFunction) args -> {
                    player.getServer().execute(() -> AvaritiaModule.annihilate(player, stack));
                    return MethodResult.of();
                });
            }
            if (ModList.get().isLoaded("draconicevolution")
                    && CoreHelper.hasCore(stack, ResourceLocation.fromNamespaceAndPath("sgex", "evolved"))) {
                properties.put("getOPAmount", (ILuaFunction) args -> {
                    long[] energy = DraconicEvolutionModule.getOPAmount(stack);
                    return energy.length == 2 ? MethodResult.of(energy[0], energy[1]) : MethodResult.of();
                });
                properties.put("getDraconicModuleData", (ILuaFunction) args ->
                        MethodResult.of(DraconicEvolutionModule.getDraconicModuleData(stack)));
                properties.put("setDraconicModuleData", (ILuaFunction) args -> {
                    String name = args.getString(0);
                    Object value = args.get(1);
                    if (!DraconicEvolutionModule.canSetDraconicModuleData(stack, name, value)) {
                        return MethodResult.of(false);
                    }
                    player.getServer().execute(() -> DraconicEvolutionModule.setDraconicModuleData(stack, name, value));
                    return MethodResult.of(true);
                });
            }
            if (ModList.get().isLoaded("mekanism")
                    && (CoreHelper.hasCore(stack, ResourceLocation.fromNamespaceAndPath("sgex", "mekanic"))
                    || CoreEffectHandlers.effectiveTraitLevel(stack, "mekanic") > 0)) {
                ILuaFunction getData = args -> MethodResult.of(MekanicLuaBridge.getModuleData(stack));
                ILuaFunction setData = args -> {
                    String moduleName = args.getString(0);
                    String configName = args.getString(1);
                    Object value = args.get(2);
                    if (!(player instanceof ServerPlayer serverPlayer)
                            || !MekanicLuaBridge.canSetModuleData(serverPlayer, stack, moduleName, configName, value)) {
                        return MethodResult.of(false);
                    }
                    player.getServer().execute(() ->
                            MekanicLuaBridge.setModuleData(serverPlayer, stack, moduleName, configName, value));
                    return MethodResult.of(true);
                };
                properties.put("getMekanismEnergy", (ILuaFunction) args -> MethodResult.of(MekanicLuaBridge.getEnergy(stack)));
                properties.put("getModuleProps", getData);
                properties.put("getMekanicModuleData", getData);
                properties.put("setConfigValue", setData);
                properties.put("setMekanicModuleData", setData);
            }
            equipment.put(equippedEntry.getKey(), properties);
        }
        return equipment;
    }

    private static Map<String, Object> entityMap(Entity entity) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", entity.getDisplayName().getString());
        result.put("uuid", entity.getUUID().toString());
        result.put("pos", new Object[]{entity.getX(), entity.getY(), entity.getZ()});
        if (entity instanceof LivingEntity living) {
            result.put("health", living.getHealth());
            result.put("maxHealth", living.getMaxHealth());
            result.put("isFallFlying", living.isFallFlying());
        }
        if (entity instanceof Player player) {
            result.put("isFlying", player.getAbilities().flying);
        }
        result.put("persistentData", entity.getPersistentData().hashCode());
        result.put("getPersistentData", (ILuaFunction) arguments ->
                MethodResult.of(entity.getPersistentData().toString()));
        return result;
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
