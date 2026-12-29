package hmjn023.sgex.module.compat.projecte;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-authoritative movement, as in the original ProjectE gear modifiers. */
public final class ProjectEClientHooks {
    private ProjectEClientHooks() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ProjectEClientHooks::onClientTick);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        if (player == null) {
            return;
        }
        if (ProjectEModule.hasActiveAbility(player, EquipmentSlot.LEGS)
                && player.isShiftKeyDown() && !player.onGround()
                && player.getDeltaMovement().y > -8D && !ProjectEModule.jumpedRecently(player)) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, -0.32F, 0));
        }
        if (!ProjectEModule.hasActiveAbility(player, EquipmentSlot.FEET)) {
            return;
        }
        if (!player.getAbilities().flying && client.options.keyJump.isDown()) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, 0.1D, 0));
        }
        if (!player.onGround()) {
            if (player.getDeltaMovement().y <= 0) {
                player.setDeltaMovement(player.getDeltaMovement().multiply(1, 0.9D, 1));
            }
            if (!player.getAbilities().flying) {
                if (player.zza < 0) {
                    player.setDeltaMovement(player.getDeltaMovement().multiply(0.9D, 1, 0.9D));
                } else if (player.zza > 0 && player.getDeltaMovement().lengthSqr() < 3) {
                    player.setDeltaMovement(player.getDeltaMovement().multiply(1.1D, 1, 1.1D));
                }
            }
        }
    }
}
