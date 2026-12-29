package hmjn023.sgex.mixin.projecte;

import hmjn023.sgex.module.compat.projecte.ProjectEModule;
import moze_intel.projecte.network.packets.to_server.KeyPressPKT;
import moze_intel.projecte.utils.PEKeybind;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyPressPKT.class, remap = false)
public abstract class KeyPressMixin {
    @Shadow @Final private PEKeybind key;

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void sgex$handleArmorToggle(IPayloadContext context, CallbackInfo ci) {
        Player player = context.player();
        if (player == null || player.isSpectator()) {
            return;
        }
        EquipmentSlot slot = key == PEKeybind.HELMET_TOGGLE ? EquipmentSlot.HEAD
                : key == PEKeybind.BOOTS_TOGGLE ? EquipmentSlot.FEET : null;
        if (slot != null && ProjectEModule.toggleArmorFunction(player, slot)) {
            ci.cancel();
        }
    }
}
