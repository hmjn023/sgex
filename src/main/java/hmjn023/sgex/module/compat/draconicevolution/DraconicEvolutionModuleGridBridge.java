package hmjn023.sgex.module.compat.draconicevolution;

import hmjn023.sgex.core.CoreEffectHandlers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * Optional DE bridge. Opens the native DE ModularItemMenu when DE is loaded,
 * and provides a status fallback when absent.
 */
final class DraconicEvolutionModuleGridBridge {
    private DraconicEvolutionModuleGridBridge() {
    }

    static boolean tryOpen(Player player, ItemStack gear, int tier) {
        if (ModList.get().isLoaded("draconicevolution")
                && DraconicEvolutionApiBridge.tryOpenModuleGrid(player, gear)) {
            return true;
        }

        if (!player.level().isClientSide()) {
            CoreEffectHandlers.EvolvedProfile profile = CoreEffectHandlers.evolvedProfile(gear);
            player.displayClientMessage(
                    Component.translatable(
                            "tooltip.sgex.de_grid_status",
                            profile.tier(),
                            profile.gridWidth(),
                            profile.gridHeight(),
                            profile.gridWidth() * profile.gridHeight()
                    ).withStyle(ChatFormatting.DARK_PURPLE),
                    true
            );
        }
        return false;
    }
}
