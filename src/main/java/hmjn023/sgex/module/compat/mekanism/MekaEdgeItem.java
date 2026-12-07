package hmjn023.sgex.module.compat.mekanism;

import hmjn023.sgex.config.SGEXConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.silentchaos512.gear.api.item.GearType;

import java.util.List;
import java.util.function.Consumer;

/**
 * MekaEdge reconstructed weapon/tool. Uses FE from SGEXConfig.KONDENSATOR_* for durability
 * replacement and mode bonuses, falling back to base SGear stats when unpowered.
 */
public class MekaEdgeItem extends GroupACompatTypedGearItem {
    public enum Mode {
        NORMAL("normal", 1.5F, 1.0F),
        FAST("fast", 4.0F, 1.0F),
        EXTENDED("extended", 2.0F, 1.5F);

        private final String id;
        private final float miningMultiplier;
        private final float damageMultiplier;

        Mode(String id, float miningMultiplier, float damageMultiplier) {
            this.id = id;
            this.miningMultiplier = miningMultiplier;
            this.damageMultiplier = damageMultiplier;
        }

        public String id() {
            return id;
        }

        public float miningMultiplier() {
            return miningMultiplier;
        }

        public float damageMultiplier() {
            return damageMultiplier;
        }

        public Mode next() {
            Mode[] values = values();
            return values[(ordinal() + 1) % values.length];
        }

        public static Mode fromId(String id) {
            for (Mode mode : values()) {
                if (mode.id.equals(id)) {
                    return mode;
                }
            }
            return NORMAL;
        }
    }

    private static final int ENERGY_PER_DURABILITY = 100;

    public MekaEdgeItem(Properties properties, java.util.function.Supplier<GearType> gearTypeSupplier) {
        super(properties, gearTypeSupplier);
    }

    public static Mode getMode(ItemStack stack) {
        return Mode.fromId(stack.getOrDefault(GroupACompatDataComponents.MEKA_MODE.get(), Mode.NORMAL.id()));
    }

    public static void setMode(ItemStack stack, Mode mode) {
        stack.set(GroupACompatDataComponents.MEKA_MODE.get(), mode.id());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            Mode next = getMode(stack).next();
            setMode(stack, next);
            player.displayClientMessage(
                    Component.translatable("tooltip.sgex.meka_edge.mode", next.id()).withStyle(ChatFormatting.AQUA),
                    true
            );
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        var energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (energy != null && energy.getEnergyStored() > 0) {
            return 8.0F * getMode(stack).miningMultiplier();
        }
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        var energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return (energy != null && energy.getEnergyStored() > 0) || super.isCorrectToolForDrops(stack, state);
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
        if (amount <= 0) {
            return 0;
        }
        var energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        int cost = amount * ENERGY_PER_DURABILITY;
        if (energy != null && energy.extractEnergy(cost, true) >= cost) {
            energy.extractEnergy(cost, false);
            return 0;
        }
        return super.damageItem(stack, amount, entity, onBroken);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int stored = stack.getOrDefault(GroupACompatDataComponents.ENERGY.get(), 0);
        int cap = SGEXConfig.KONDENSATOR_ENERGY_CAPACITY.get();
        tooltip.add(Component.literal("FE: " + stored + " / " + cap).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.sgex.meka_edge.mode", getMode(stack).id())
                .withStyle(ChatFormatting.GRAY));
    }
}
