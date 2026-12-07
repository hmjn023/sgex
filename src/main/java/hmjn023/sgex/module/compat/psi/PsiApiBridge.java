package hmjn023.sgex.module.compat.psi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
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
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.api.exosuit.PsiArmorEvent;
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
    private static final ItemCapability<IPsiBarDisplay, Void> PSI_BAR_DISPLAY_CAP =
            ItemCapability.createVoid(PsiCapabilities.PSI_BAR_DISPLAY, IPsiBarDisplay.class);

    private PsiApiBridge() {
    }

    static void register(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        modEventBus.addListener(PsiApiBridge::registerCapabilities);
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
                    PSI_BAR_DISPLAY_CAP,
                    (stack, context) -> createSocketable(stack),
                    candidate
            );
        }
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

    static void castOnDamage(Player player, ItemStack chest, LivingEntity attacker, double damage) {
        castSelectedBullet(player, chest, 5, 0, 0.025F, context -> {
            context.tool = chest;
            context.attackingEntity = attacker;
            context.damageTaken = damage;
        });
        PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.DAMAGE, damage, attacker));
    }

    static void castOnJump(Player player, ItemStack boots) {
        castSelectedBullet(player, boots, 5, 0, 0.025F, context -> context.tool = boots);
        PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.JUMP));
    }

    static void castOnTick(Player player, ItemStack leggings) {
        castSelectedBullet(player, leggings, 0, 0, 0.025F, context -> context.tool = leggings);
        PsiArmorEvent.post(new PsiArmorEvent(player, PsiArmorEvent.TICK));
    }

    static void castOnSensor(Player player, ItemStack helmet, String eventType) {
        castSelectedBullet(player, helmet, 40, 0, 0.025F, context -> context.tool = helmet);
        PsiArmorEvent.post(new PsiArmorEvent(player, eventType));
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
        public boolean shouldShow(IPlayerData data) {
            return true;
        }
    }
}
