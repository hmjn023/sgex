package hmjn023.sgex.mixin.productivemetalworks;

import hmjn023.sgex.block.furnace.RFFurnaceBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.atomic.AtomicReference;

/** An RF furnace may replace a single powered coil without invalidating a PMW foundry floor. */
@Pseudo
@Mixin(targets = "cy.jdkdigital.productivelib.util.MultiBlockDetector", remap = false)
public abstract class RFFurnaceStructureMixin {
    @Inject(method = "lambda$detectStructure$0", at = @At("HEAD"), cancellable = true, remap = false)
    private static void sgex$allowRfFurnaceAmongPoweredCoils(AtomicReference<BlockState> first, Level level,
            boolean sameType, TagKey<Block> bottomTag, BlockPos pos, CallbackInfoReturnable<Boolean> callback) {
        BlockState previous = first.get();
        if (!sameType || previous == null || !bottomTag.location().equals(
                ResourceLocation.fromNamespaceAndPath("productivemetalworks", "foundry_bottom_blocks"))) {
            return;
        }
        BlockState current = level.getBlockState(pos);
        boolean previousFurnace = previous.getBlock() instanceof RFFurnaceBlock;
        boolean currentFurnace = current.getBlock() instanceof RFFurnaceBlock;
        if ((previousFurnace && isPoweredCoil(current)) || (currentFurnace && isPoweredCoil(previous))) {
            callback.setReturnValue(false);
        }
    }

    private static boolean isPoweredCoil(BlockState state) {
        if (state.getBlock() instanceof RFFurnaceBlock) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id != null && id.getNamespace().equals("productivemetalworks")
                && (id.getPath().equals("powered_heating_coil") || id.getPath().equals("high_powered_heating_coil"));
    }
}
