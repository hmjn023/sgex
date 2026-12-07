package hmjn023.sgex.gametest;

import dan200.computercraft.api.lua.LuaException;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class RealProjectECCTweakedChecks {
    private RealProjectECCTweakedChecks() {
    }

    public static void runProjectE(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        ItemStack helmet = new ItemStack(ProjectEModule.SINGULAR_GEM_HELMET.get());
        ItemStack chest = new ItemStack(ProjectEModule.SINGULAR_GEM_CHESTPLATE.get());
        ItemStack legs = new ItemStack(ProjectEModule.SINGULAR_GEM_LEGGINGS.get());
        ItemStack boots = new ItemStack(ProjectEModule.SINGULAR_GEM_BOOTS.get());

        for (ItemStack piece : List.of(helmet, chest, legs, boots)) {
            helper.assertTrue(
                    piece.getCapability(PECapabilities.EXTRA_FUNCTION_ITEM_CAPABILITY) != null,
                    "Singular Gem armor must expose PECapabilities.EXTRA_FUNCTION_ITEM_CAPABILITY"
            );
            helper.assertTrue(
                    piece.getCapability(PECapabilities.MODE_CHANGER_ITEM_CAPABILITY) != null,
                    "Singular Gem armor must expose PECapabilities.MODE_CHANGER_ITEM_CAPABILITY"
            );
            helper.assertTrue(
                    piece.getCapability(PECapabilities.CHARGE_ITEM_CAPABILITY) != null,
                    "Singular Gem armor must expose PECapabilities.CHARGE_ITEM_CAPABILITY"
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

        player.setItemSlot(EquipmentSlot.CHEST, chest);
        EntityInvulnerabilityCheckEvent fireCheckActive = new EntityInvulnerabilityCheckEvent(
                player,
                player.damageSources().inFire(),
                false
        );
        NeoForge.EVENT_BUS.post(fireCheckActive);
        helper.assertTrue(
                fireCheckActive.isInvulnerable(),
                "Equipped chestplate with active mode must grant fire invulnerability"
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
            helper.assertTrue(
                    peripheral.setFeatureEnabled("reactive", true),
                    "setFeatureEnabled should re-enable feature"
            );

            NeoForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(player));
            helper.assertTrue(
                    receivedEvents.contains("player_jump"),
                    "Attached computer must receive player_jump event via IComputerAccess.queueEvent"
            );
        } catch (LuaException e) {
            throw new RuntimeException("Unexpected LuaException in ModemCorePeripheral check", e);
        } finally {
            peripheral.detach(mockComputer);
        }
    }
}
