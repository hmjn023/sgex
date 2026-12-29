package hmjn023.sgex.block.furnace;

import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Heat-dependent tint for the animated furnace fuel, using TiCEX's twenty grayscale levels. */
public final class RFFurnaceClientColors {
    private RFFurnaceClientColors() {
    }

    public static void registerBlocks(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> {
            if (tintIndex != 0 || level == null || pos == null) {
                return -1;
            }
            var blockEntity = level.getBlockEntity(pos);
            return blockEntity instanceof RFFurnaceBlockEntity furnace
                    ? RFFurnaceBlockEntity.fuelColorForStage(furnace.heatStage()) : -1;
        }, RFFurnaceModule.SEARED.get(), RFFurnaceModule.SCORCHED.get(),
                RFFurnaceModule.CREATIVE_SEARED.get(), RFFurnaceModule.CREATIVE_SCORCHED.get());
    }

    public static void registerItems(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? RFFurnaceBlockEntity.fuelColorForStage(20) : -1,
                RFFurnaceModule.SEARED.get(), RFFurnaceModule.SCORCHED.get(),
                RFFurnaceModule.CREATIVE_SEARED.get(), RFFurnaceModule.CREATIVE_SCORCHED.get());
    }
}
