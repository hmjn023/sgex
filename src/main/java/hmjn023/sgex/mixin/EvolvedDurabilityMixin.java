package hmjn023.sgex.mixin;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.compat.cctweaked.CCTweakedModule;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/** Evolved and Mekanic prevent durability loss, including multi-point damage and armor damage. */
@Mixin(value = ItemStack.class, remap = false)
abstract class EvolvedDurabilityMixin {
    private static final ResourceLocation SGEX_EVOLVED = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "evolved");
    private static final ResourceLocation SGEX_MEKANIC = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "mekanic");

    @Inject(
            method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), cancellable = true, remap = false
    )
    private void sgex$preventEvolvedDurabilityLoss(
            int amount, ServerLevel level, LivingEntity entity, Consumer<Item> onBreak, CallbackInfo callback
    ) {
        ItemStack stack = (ItemStack) (Object) this;
        if (amount <= 0 || !(stack.getItem() instanceof GearItem)) {
            return;
        }
        boolean evolvedEnabled = !(entity instanceof Player player)
                || CCTweakedModule.isFeatureEnabled(player, "evolved");
        boolean mekanicEnabled = !(entity instanceof Player player)
                || CCTweakedModule.isFeatureEnabled(player, "mekanic");
        if ((evolvedEnabled && CoreEffectHandlers.level(stack, SGEX_EVOLVED) > 0)
                || (mekanicEnabled && CoreEffectHandlers.level(stack, SGEX_MEKANIC) > 0)) {
            callback.cancel();
        }
    }
}
