package hmjn023.sgex.gametest;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.IArguments;
import dan200.computercraft.api.lua.ILuaFunction;
import dan200.computercraft.api.peripheral.IComputerAccess;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.module.compat.cctweaked.CCTweakedModule;
import hmjn023.sgex.module.compat.cctweaked.ModemCorePeripheral;
import hmjn023.sgex.module.compat.projecte.ProjectEModule;
import hmjn023.sgex.util.CoreHelper;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.api.capabilities.item.IExtraFunction;
import moze_intel.projecte.api.capabilities.item.IItemCharge;
import moze_intel.projecte.api.capabilities.item.IModeChanger;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.item.GearItemSet;
import net.silentchaos512.gear.setup.GearItemSets;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class RealProjectECCTweakedChecks {
    private RealProjectECCTweakedChecks() {
    }

    private static <I extends Item & GearItem> ItemStack createArmor(GearItemSet<I> set) {
        MaterialInstance material = MaterialInstance.of(
                DataResource.material(ResourceLocation.fromNamespaceAndPath("silentgear", "iron"))
        );
        return set.gearItem().construct(List.of(PartInstance.from(set.mainPart().create(material))));
    }

    private static ItemStack withCore(ItemStack armor, Item core) {
        return CoreHelper.installCore(armor, new ItemStack(core), CoreInstallMode.PROGRESSION).orElseThrow();
    }

    private static IArguments arguments(Object... values) {
        return new IArguments() {
            @Override public int count() { return values.length; }
            @Override public Object get(int index) { return index < values.length ? values[index] : null; }
            @Override public String getType(int index) { return get(index) instanceof Boolean ? "boolean" : "nil"; }
            @Override public IArguments drop(int count) {
                return arguments(java.util.Arrays.copyOfRange(values, Math.min(count, values.length), values.length));
            }
        };
    }

    public static void runProjectE(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        ItemStack plainHelmet = createArmor(GearItemSets.HELMET);
        helper.assertTrue(plainHelmet.getCapability(PECapabilities.EXTRA_FUNCTION_ITEM_CAPABILITY) == null,
                "Armor without a Gem Core must not expose ProjectE extra functions");
        helper.assertTrue(plainHelmet.getCapability(PECapabilities.MODE_CHANGER_ITEM_CAPABILITY) == null,
                "Armor without a Gem Core must not expose ProjectE modes");
        helper.assertTrue(plainHelmet.getCapability(PECapabilities.CHARGE_ITEM_CAPABILITY) == null,
                "Armor without a Gem Core must not expose ProjectE charges");
        ItemStack helmet = withCore(plainHelmet, ProjectEModule.ABYSSAL_CORE.get());
        ItemStack chest = withCore(createArmor(GearItemSets.CHESTPLATE), ProjectEModule.INFERNAL_CORE.get());
        ItemStack legs = withCore(createArmor(GearItemSets.LEGGINGS), ProjectEModule.GRAVITY_CORE.get());
        ItemStack boots = withCore(createArmor(GearItemSets.BOOTS), ProjectEModule.HURRICANE_CORE.get());

        for (ItemStack piece : List.of(helmet, chest, legs, boots)) {
            helper.assertTrue(
                    piece.getCapability(PECapabilities.EXTRA_FUNCTION_ITEM_CAPABILITY) != null,
                    "Armor with a Gem Core must expose PECapabilities.EXTRA_FUNCTION_ITEM_CAPABILITY"
            );
            helper.assertTrue(
                    piece.getCapability(PECapabilities.MODE_CHANGER_ITEM_CAPABILITY) != null,
                    "Armor with a Gem Core must expose PECapabilities.MODE_CHANGER_ITEM_CAPABILITY"
            );
            helper.assertTrue(
                    piece.getCapability(PECapabilities.CHARGE_ITEM_CAPABILITY) != null,
                    "Armor with a Gem Core must expose PECapabilities.CHARGE_ITEM_CAPABILITY"
            );
        }

        IModeChanger<?> helmetMode = helmet.getCapability(PECapabilities.MODE_CHANGER_ITEM_CAPABILITY);
        helper.assertTrue(Boolean.TRUE.equals(helmetMode.getMode(helmet)), "Initial mode must be active (true)");
        helper.assertTrue(
                helmetMode.changeMode(player, helmet, InteractionHand.MAIN_HAND),
                "changeMode should succeed"
        );
        helper.assertTrue(Boolean.FALSE.equals(helmetMode.getMode(helmet)), "Mode should toggle to false");
        helmetMode.changeMode(player, helmet, InteractionHand.MAIN_HAND);
        helper.assertTrue(Boolean.TRUE.equals(helmetMode.getMode(helmet)), "Mode should toggle back to true");

        IItemCharge helmetCharge = helmet.getCapability(PECapabilities.CHARGE_ITEM_CAPABILITY);
        helper.assertTrue(helmetCharge.getNumCharges(helmet) == 3, "Singular Gem max charges must be 3");
        helper.assertTrue(helmetCharge.getCharge(helmet) == 0, "Initial charge must be 0");
        helper.assertTrue(
                helmetCharge.changeCharge(player, helmet, InteractionHand.MAIN_HAND),
                "changeCharge should succeed"
        );
        helper.assertTrue(helmetCharge.getCharge(helmet) == 1, "Charge should increment to 1");

        IExtraFunction helmetExtra = helmet.getCapability(PECapabilities.EXTRA_FUNCTION_ITEM_CAPABILITY);
        helper.assertTrue(
                helmetExtra.doExtraFunction(player, helmet, InteractionHand.MAIN_HAND),
                "Helmet extra function (night vision toggle) should succeed"
        );
        IExtraFunction bootsExtra = boots.getCapability(PECapabilities.EXTRA_FUNCTION_ITEM_CAPABILITY);
        helper.assertTrue(
                bootsExtra.doExtraFunction(player, boots, InteractionHand.MAIN_HAND),
                "Boots extra function (step assist toggle) should succeed"
        );

        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        // ProjectE's dedicated helmet key operates on equipped SGEX armor too.
        helper.assertTrue(ProjectEModule.toggleArmorFunction(player, EquipmentSlot.HEAD),
                "Helmet toggle should work on equipped gear");
        helper.assertTrue(!hmjn023.sgex.module.compat.irons.CompatReflection.getCustomBoolean(
                helmet, "projecte", "night_vision", false), "Second toggle should disable night vision");
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        EntityInvulnerabilityCheckEvent fireCheckActive = new EntityInvulnerabilityCheckEvent(
                player,
                player.damageSources().inFire(),
                false
        );
        NeoForge.EVENT_BUS.post(fireCheckActive);
        helper.assertTrue(
                !fireCheckActive.isInvulnerable(),
                "Reconstructed infernal must not add fire invulnerability absent from TiCEX"
        );
        IModeChanger<?> chestMode = chest.getCapability(PECapabilities.MODE_CHANGER_ITEM_CAPABILITY);
        chestMode.changeMode(player, chest, InteractionHand.MAIN_HAND);
        EntityInvulnerabilityCheckEvent fireCheckStandby = new EntityInvulnerabilityCheckEvent(
                player,
                player.damageSources().inFire(),
                false
        );
        NeoForge.EVENT_BUS.post(fireCheckStandby);
        helper.assertTrue(
                !fireCheckStandby.isInvulnerable(),
                "Equipped chestplate with standby mode must not grant fire invulnerability"
        );
    }

    public static void runCCTweaked(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        MaterialInstance mainMat = MaterialInstance.of(
                DataResource.material(ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "astral"))
        );
        PartInstance mainPart = PartInstance.from(GearItemSets.CHESTPLATE.mainPart().create(mainMat));
        ItemStack baseChest = GearItemSets.CHESTPLATE.gearItem().construct(List.of(mainPart));
        ItemStack modemChest = CoreHelper.installCore(
                baseChest,
                new ItemStack(CCTweakedModule.MODEM_CORE.get()),
                CoreInstallMode.PROGRESSION
        ).orElseThrow();
        player.setItemSlot(EquipmentSlot.CHEST, modemChest);

        ModemCorePeripheral peripheral = new ModemCorePeripheral(() -> player);
        helper.assertTrue(
                ModemCorePeripheral.PERIPHERAL_TYPE.equals(peripheral.getType()),
                "Peripheral type must be sgex_modem"
        );
        helper.assertTrue(peripheral.getTarget() == player, "Peripheral target must be the bound player");
        helper.assertTrue(peripheral.isModemActive(), "Modem must be active when modem_core is equipped");

        List<String> receivedEvents = new ArrayList<>();
        List<Object[]> receivedArguments = new ArrayList<>();
        IComputerAccess mockComputer = (IComputerAccess) Proxy.newProxyInstance(
                IComputerAccess.class.getClassLoader(),
                new Class<?>[]{IComputerAccess.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getID" -> {
                            return 42;
                        }
                        case "getAttachmentName" -> {
                            return "sgex_modem";
                        }
                        case "queueEvent" -> {
                            if (args != null && args.length > 0 && args[0] instanceof String eventName) {
                                receivedEvents.add(eventName);
                                receivedArguments.add((Object[]) args[1]);
                            }
                            return null;
                        }
                        default -> {
                            Class<?> returnType = method.getReturnType();
                            if (returnType == boolean.class) {
                                return false;
                            }
                            if (returnType == int.class) {
                                return 0;
                            }
                            return null;
                        }
                    }
                }
        );

        peripheral.attach(mockComputer);
        try {
            Map<String, Object> status = peripheral.getPlayerStatus();
            helper.assertTrue(
                    player.getGameProfile().getName().equals(status.get("player")),
                    "getPlayerStatus must return player name"
            );
            helper.assertTrue(
                    Boolean.TRUE.equals(status.get("modemActive")),
                    "getPlayerStatus must report modemActive=true"
            );

            List<Map<String, Object>> cores = peripheral.getInstalledCores();
            helper.assertTrue(
                    cores.stream().anyMatch(entry ->
                            "sgex:modem_core".equals(entry.get("id")) && "sgex:modem".equals(entry.get("family"))),
                    "getInstalledCores must include sgex:modem_core (family sgex:modem)"
            );

            Map<String, Object> features = peripheral.getFeatureStates();
            helper.assertTrue(!features.isEmpty(), "getFeatureStates must return monitored feature map");
            helper.assertTrue(
                    peripheral.setFeatureEnabled("reactive", false),
                    "setFeatureEnabled should succeed when modem_core is equipped"
            );
            helper.assertTrue(!CCTweakedModule.isFeatureEnabled(player, "reactive"),
                    "Disabling a feature must change the value seen by its handlers");
            helper.assertTrue(
                    peripheral.setFeatureEnabled("reactive", true),
                    "setFeatureEnabled should re-enable feature"
            );

            if (ModList.get().isLoaded("projecte")) {
                player.setItemSlot(EquipmentSlot.HEAD,
                        withCore(createArmor(GearItemSets.HELMET), ProjectEModule.ABYSSAL_CORE.get()));
                player.setItemSlot(EquipmentSlot.FEET,
                        withCore(createArmor(GearItemSets.BOOTS), ProjectEModule.HURRICANE_CORE.get()));
            }
            if (ModList.get().isLoaded("curios")) {
                player.setItemSlot(EquipmentSlot.MAINHAND,
                        new ItemStack(hmjn023.sgex.module.compat.curios.CuriosModule.RESONANCE_GAUNTLET.get()));
            }
            if (ModList.get().isLoaded("mekanism")) {
                ItemStack withMekanic = CoreHelper.installCore(modemChest,
                        new ItemStack(hmjn023.sgex.module.compat.mekanism.MekanismModule
                                .CATALYST_MEKAPLATE_CHESTPLATE.get()),
                        CoreInstallMode.PROGRESSION).orElseThrow();
                player.setItemSlot(EquipmentSlot.CHEST, withMekanic);
            }
            NeoForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(player));
            helper.assertTrue(
                    receivedEvents.contains("player_jump"),
                    "Attached computer must receive player_jump event via IComputerAccess.queueEvent"
            );
            int jumpIndex = receivedEvents.indexOf("player_jump");
            helper.assertTrue(receivedArguments.get(jumpIndex).length == 1
                            && receivedArguments.get(jumpIndex)[0] instanceof Map<?, ?>,
                    "player_jump must provide the TiCEX player data table");
            Map<?, ?> playerTable = (Map<?, ?>) receivedArguments.get(jumpIndex)[0];
            ILuaFunction getProps = (ILuaFunction) playerTable.get("getProps");
            helper.assertTrue(getProps != null, "player table must expose legacy getProps");
            Map<?, ?> equipment = (Map<?, ?>) getProps.call(arguments()).getResult()[0];
            if (ModList.get().isLoaded("projecte")) {
                Map<?, ?> headProperties = (Map<?, ?>) equipment.get("head");
                Map<?, ?> footProperties = (Map<?, ?>) equipment.get("feet");
                helper.assertTrue(headProperties.get("setNightVision") instanceof ILuaFunction,
                        "ProjectE helmet must expose setNightVision");
                helper.assertTrue(footProperties.get("setStepAssist") instanceof ILuaFunction,
                        "ProjectE boots must expose setStepAssist");
                ((ILuaFunction) headProperties.get("setNightVision")).call(arguments(true));
                helper.assertTrue(ProjectEModule.isNightVisionEnabled(player.getItemBySlot(EquipmentSlot.HEAD)),
                        "setNightVision must change equipped helmet state");
                ((ILuaFunction) footProperties.get("setStepAssist")).call(arguments(true));
                helper.assertTrue(ProjectEModule.isStepAssistEnabled(player.getItemBySlot(EquipmentSlot.FEET)),
                        "setStepAssist must change equipped boots state");
            }
            if (ModList.get().isLoaded("curios")) {
                Map<?, ?> mainHand = (Map<?, ?>) equipment.get("mainhand");
                helper.assertTrue(mainHand.get("shootTool") instanceof ILuaFunction,
                        "Resonance Gauntlet must expose shootTool");
            }
            if (ModList.get().isLoaded("mekanism")) {
                Map<?, ?> chestProperties = (Map<?, ?>) equipment.get("chest");
                helper.assertTrue(chestProperties.get("getMekanismEnergy") instanceof ILuaFunction,
                        "Mekanic gear must expose getMekanismEnergy");
                helper.assertTrue(chestProperties.get("getModuleProps") instanceof ILuaFunction,
                        "Mekanic gear must expose getModuleProps");
                Object[] result = ((ILuaFunction) chestProperties.get("getModuleProps")).call(arguments()).getResult();
                helper.assertTrue(result.length == 1 && result[0] instanceof Map<?, ?>,
                        "Mekanism module properties must return a Lua-compatible map");
            }
        } catch (LuaException e) {
            throw new RuntimeException("Unexpected LuaException in ModemCorePeripheral check", e);
        } finally {
            peripheral.detach(mockComputer);
        }
    }
}
