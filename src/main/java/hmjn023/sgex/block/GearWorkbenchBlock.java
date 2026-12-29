package hmjn023.sgex.block;

import hmjn023.sgex.menu.GearWorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class GearWorkbenchBlock extends Block {
    public GearWorkbenchBlock() {
        super(Properties.of().strength(3.5F, 6).sound(SoundType.METAL).requiresCorrectToolForDrops());
    }

    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) ->
                new GearWorkbenchMenu(id, inventory, ContainerLevelAccess.create(level, pos)), getName());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide) player.openMenu(getMenuProvider(state, level, pos));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
