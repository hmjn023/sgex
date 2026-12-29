package hmjn023.sgex.module.compat.mekanism;

import mekanism.api.gear.IModuleHelper;
import hmjn023.sgex.util.AreaMiningGuard;
import mekanism.common.registries.MekanismItems;
import mekanism.common.registries.MekanismModules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reuses the installed Mekanism version's own Meka-Tool actions with the actual
 * Silent Gear stack. Mekanism reads the modules and energy from the supplied
 * stack, rather than from the item on which these methods are invoked.
 */
public final class MekanicToolActions {
    private MekanicToolActions() {
    }

    /** True while Mekanism is firing block-break events for an area operation. */
    public static boolean isBreakingExtraBlocks() {
        return AreaMiningGuard.isActive();
    }

    /**
     * Performs the Meka-Tool block action once, including the native energy
     * cost and enabled Blasting/Vein Mining units. Call only from a server-side,
     * non-cancelled block break for an eligible Mekanic tool.
     */
    public static void mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, ServerPlayer player) {
        if (level.isClientSide() || isBreakingExtraBlocks()) {
            return;
        }
        AreaMiningGuard.enter();
        try {
            MekanismItems.MEKA_TOOL.get().mineBlock(stack, level, state, pos, player);
        } finally {
            AreaMiningGuard.exit();
        }
    }

    /** Whether a right click should be handled by Mekanism's teleport unit. */
    public static boolean hasTeleportationUnit(ItemStack stack) {
        return IModuleHelper.INSTANCE.isEnabled(stack, MekanismModules.TELEPORTATION_UNIT);
    }

    /** Uses native target, distance, energy, protection-event and teleport handling. */
    public static InteractionResultHolder<ItemStack> teleport(Level level, Player player, InteractionHand hand) {
        return MekanismItems.MEKA_TOOL.get().use(level, player, hand);
    }
}
