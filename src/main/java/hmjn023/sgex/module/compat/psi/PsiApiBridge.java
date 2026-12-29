package hmjn023.sgex.module.compat.psi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.silentchaos512.gear.api.item.GearItem;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.IPsiBarDisplay;
import vazkii.psi.api.cad.ICADData;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.api.exosuit.PsiArmorEvent;
import vazkii.psi.api.exosuit.IExosuitSensor;
import vazkii.psi.api.event.PsiEvents;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import vazkii.psi.api.internal.IPlayerData;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.tool.ToolSocketable;
import vazkii.psi.common.spell.trick.block.PieceTrickBreakBlock;

import java.util.function.Consumer;

/**
 * Direct Psi API integration isolated from {@link PsiModule}
 * so Psi remains optional at runtime.
 */
final class PsiApiBridge {
    private static final ItemCapability<ISocketable, Void> SOCKETABLE_CAP =
            ItemCapability.createVoid(PsiCapabilities.SOCKETABLE, ISocketable.class);
    private static final ItemCapability<ISpellAcceptor, Void> SPELL_ACCEPTOR_CAP =
            ItemCapability.createVoid(PsiCapabilities.SPELL_ACCEPTOR, ISpellAcceptor.class);
    private static final ItemCapability<ICADData, Void> CAD_DATA_CAP =
            ItemCapability.createVoid(PsiCapabilities.CAD_DATA, ICADData.class);
    private static final ItemCapability<IPsiBarDisplay, Void> PSI_BAR_DISPLAY_CAP =
            ItemCapability.createVoid(PsiCapabilities.PSI_BAR_DISPLAY, IPsiBarDisplay.class);

    private PsiApiBridge() {
    }

    static void register(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        modEventBus.addListener(PsiApiBridge::registerCapabilities);
        PsiEvents.register(PsiArmorEvent.class, PsiApiBridge::onArmorEvent);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (Item candidate : BuiltInRegistries.ITEM) {
            if (!(candidate instanceof GearItem)) {
                continue;
            }
            event.registerItem(
                    SOCKETABLE_CAP,
                    (stack, context) -> createSocketable(stack),
                    candidate
            );
            event.registerItem(
                    SPELL_ACCEPTOR_CAP,
                    (stack, context) -> createSocketable(stack),
                    candidate
            );
            event.registerItem(
                    CAD_DATA_CAP,
                    (stack, context) -> PsiModule.socketCount(stack) > 0 ? new SGearCADData(stack) : null,
                    candidate
            );
            event.registerItem(
                    PSI_BAR_DISPLAY_CAP,
                    (stack, context) -> createSocketable(stack),
                    candidate
            );
        }
    }

    static boolean hasBullets(ItemStack gear) {
        var socketable = createSocketable(gear);
        if (socketable == null) return false;
        for (int slot = 0; slot < PsiModule.socketCount(gear); slot++) {
            if (!socketable.getBulletInSocket(slot).isEmpty()) return true;
        }
        return false;
    }

    private static SGearSocketable createSocketable(ItemStack stack) {
        int sockets = PsiModule.socketCount(stack);
        return sockets > 0 ? new SGearSocketable(stack, sockets) : null;
    }

    static void castOnAttack(Player player, ItemStack tool, LivingEntity target) {
        castSelectedBullet(player, tool, 5, 10, 0.05F, context -> {
            context.tool = tool;
            context.attackedEntity = target;
        });
    }

    static void castOnBlockBreak(Player player, ItemStack tool, BlockPos pos) {
        if (Boolean.TRUE.equals(PieceTrickBreakBlock.doingHarvestCheck.get())) {
            return;
        }
        castSelectedBullet(player, tool, 5, 10, 0.05F, context -> {
            context.tool = tool;
            context.positionBroken = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        });
    }

    static int getPsiAmount(Player player) {
        return PlayerDataHandler.get(player).getAvailablePsi();
    }

    static boolean castManually(Player player, ItemStack gear) {
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        ISocketable socketable = ISocketable.socketable(gear);
        if (cad.isEmpty() || socketable == null || socketable.getSelectedBullet().isEmpty()) {
            return false;
        }
        castSelectedBullet(player, gear, 5, 10, 0.05F, context -> context.tool = gear);
        return true;
    }

    static String sensorEventType(ItemStack stack) {
        return stack.getItem() instanceof IExosuitSensor sensor ? sensor.getEventType(stack) : null;
    }

    private static void onArmorEvent(PsiArmorEvent event) {
        Player player = event.getPlayer();
        if (player.level().isClientSide()) {
            return;
        }
        for (EquipmentSlot slot : new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        }) {
            ItemStack armor = player.getItemBySlot(slot);
            if (!PsiModule.hasPsiCore(armor) || !PsiModule.isAutoCastingEnabled(player, armor)) {
                continue;
            }
            String expected = switch (slot) {
                case HEAD -> PsiModule.hasSensor(armor) ? PsiModule.sensorEvent(armor) : "";
                case CHEST -> PsiArmorEvent.DAMAGE;
                case LEGS -> PsiArmorEvent.TICK;
                case FEET -> PsiArmorEvent.JUMP;
                default -> "";
            };
            if (!event.type.equals(expected)) {
                continue;
            }
            int timesCast = CompatReflection.getCustomInt(armor, "psi", "times_cast", 0);
            castSelectedBullet(player, armor, 5, 10, 0.05F, context -> {
                context.tool = armor;
                context.loopcastIndex = timesCast;
                context.attackingEntity = event.attacker;
                context.damageTaken = event.damage;
            });
            CompatReflection.setCustomInt(armor, "psi", "times_cast", timesCast + 1);
        }
    }

    private static void castSelectedBullet(
            Player player,
            ItemStack gear,
            int cooldown,
            int particles,
            float costMultiplier,
            Consumer<SpellContext> contextSetup
    ) {
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        if (cad.isEmpty()) {
            return;
        }
        ISocketable socketable = ISocketable.socketable(gear);
        if (socketable == null) {
            return;
        }
        ItemStack bullet = socketable.getSelectedBullet();
        if (bullet.isEmpty()) {
            return;
        }
        PlayerData data = PlayerDataHandler.get(player);
        ItemCAD.cast(
                player.level(),
                player,
                data,
                bullet,
                cad,
                cooldown,
                particles,
                costMultiplier,
                contextSetup
        );
    }

    private static final class SGearSocketable extends ToolSocketable {
        private SGearSocketable(ItemStack tool, int slots) {
            super(tool, slots);
        }

        @Override
        public void setBulletInSocket(int slot, ItemStack bullet) {
            super.setBulletInSocket(slot, bullet);
            CompatReflection.setCustomInt(tool, "psi", "times_cast", 0);
        }

        @Override
        public void setSelectedSlot(int slot) {
            super.setSelectedSlot(slot);
            CompatReflection.setCustomInt(tool, "psi", "times_cast", 0);
        }

        @Override
        public boolean shouldShow(IPlayerData data) {
            return true;
        }
    }

    private static final class SGearCADData implements ICADData {
        private final ItemStack stack;

        private SGearCADData(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public int getTime() {
            return CompatReflection.getCustomInt(stack, "psi", "cad_time", 0);
        }

        @Override
        public void setTime(int time) {
            CompatReflection.setCustomInt(stack, "psi", "cad_time", time);
        }

        @Override
        public int getBattery() {
            return CompatReflection.getCustomInt(stack, "psi", "cad_battery", 0);
        }

        @Override
        public void setBattery(int battery) {
            CompatReflection.setCustomInt(stack, "psi", "cad_battery", battery);
        }

        @Override
        public Vector3 getSavedVector(int slot) {
            if (slot < 0) return Vector3.zero.copy();
            String value = CompatReflection.getCustomString(stack, "psi", "cad_vector_" + slot, "");
            String[] components = value.split(",", -1);
            if (components.length != 3) return Vector3.zero.copy();
            try {
                return new Vector3(Double.parseDouble(components[0]), Double.parseDouble(components[1]),
                        Double.parseDouble(components[2]));
            } catch (NumberFormatException ignored) {
                return Vector3.zero.copy();
            }
        }

        @Override
        public void setSavedVector(int slot, Vector3 value) {
            if (slot >= 0 && value != null) {
                CompatReflection.setCustomString(stack, "psi", "cad_vector_" + slot,
                        value.x + "," + value.y + "," + value.z);
            }
        }
    }

}
