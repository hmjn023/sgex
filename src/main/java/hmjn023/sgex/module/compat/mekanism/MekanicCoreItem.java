package hmjn023.sgex.module.compat.mekanism;

import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.List;

/**
 * Mekanic Core / MekaPlate Catalyst item. Can be installed onto matching SGear armor pieces,
 * inheriting stored FE and Mekanism module data onto the target gear.
 */
public final class MekanicCoreItem extends Item {
    private final GroupACompatCoreItem.Target target;

    public MekanicCoreItem(Properties properties, GroupACompatCoreItem.Target target) {
        super(properties.stacksTo(1));
        this.target = target;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level levelWorld, Player player, InteractionHand hand) {
        ItemStack coreStack = player.getItemInHand(hand);
        ItemStack gearStack = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND
                : InteractionHand.MAIN_HAND);
        if (levelWorld.isClientSide || !isTarget(gearStack)) {
            return InteractionResultHolder.pass(coreStack);
        }

        ItemStack updatedGear = CoreHelper.installCore(
                gearStack,
                coreStack.copyWithCount(1),
                CoreInstallMode.PROGRESSION
        ).orElse(null);

        if (updatedGear == null) {
            return InteractionResultHolder.fail(coreStack);
        }

        gearStack.set(SGEXDataComponents.CORES.get(), CoreHelper.getInstalledCores(updatedGear));
        inheritPayload(coreStack, gearStack);
        coreStack.shrink(1);
        player.getCooldowns().addCooldown(this, 5);
        levelWorld.playSound(
                null,
                player.blockPosition(),
                SoundEvents.ARMOR_EQUIP_NETHERITE.value(),
                SoundSource.PLAYERS,
                0.8F,
                1.1F
        );
        return InteractionResultHolder.sidedSuccess(coreStack, false);
    }

    public static void inheritPayload(ItemStack sourceCatalyst, ItemStack targetGear) {
        int energy = sourceCatalyst.getOrDefault(GroupACompatDataComponents.ENERGY.get(), 0);
        if (energy > 0) {
            int existing = targetGear.getOrDefault(GroupACompatDataComponents.ENERGY.get(), 0);
            targetGear.set(GroupACompatDataComponents.ENERGY.get(), Math.max(existing, energy));
        }
        List<String> modules = sourceCatalyst.getOrDefault(GroupACompatDataComponents.MEKANISM_MODULES.get(), List.of());
        if (!modules.isEmpty()) {
            targetGear.set(GroupACompatDataComponents.MEKANISM_MODULES.get(), List.copyOf(modules));
        }
        copyNativeMekanismComponents(sourceCatalyst, targetGear);
    }

    private static void copyNativeMekanismComponents(ItemStack source, ItemStack target) {
        try {
            var moduleContainer = source.get(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get());
            if (moduleContainer != null && !target.has(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get())) {
                target.set(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get(), moduleContainer);
            }
            var attachedEnergy = source.get(mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get());
            if (attachedEnergy != null && !target.has(mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get())) {
                target.set(mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get(), attachedEnergy);
            }
        } catch (LinkageError ignored) {
            // Mekanism classes absent in minimal test environments.
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int energy = stack.getOrDefault(GroupACompatDataComponents.ENERGY.get(), 0);
        if (energy > 0) {
            tooltip.add(Component.literal("FE: " + energy).withStyle(ChatFormatting.AQUA));
        }
        List<String> modules = stack.getOrDefault(GroupACompatDataComponents.MEKANISM_MODULES.get(), List.of());
        if (!modules.isEmpty()) {
            tooltip.add(Component.literal("Modules: " + modules.size()).withStyle(ChatFormatting.GRAY));
        }
    }

    private boolean isTarget(ItemStack stack) {
        if (!CoreHelper.isSilentGearItem(stack)) {
            return false;
        }
        GearType type = ((GearItem) stack.getItem()).getGearType();
        return switch (target) {
            case ANY -> true;
            case ARMOR -> type.isArmor();
            case HELMET -> type.matches(GearTypes.HELMET.get());
            case CHESTPLATE -> type.matches(GearTypes.CHESTPLATE.get());
            case LEGGINGS -> type.matches(GearTypes.LEGGINGS.get());
            case BOOTS -> type.matches(GearTypes.BOOTS.get());
            case WEAPON -> type.matches(GearTypes.WEAPON.get());
            case TOOL -> type.matches(GearTypes.HARVEST_TOOL.get()) || type.matches(GearTypes.TOOL.get());
            case RANGED -> type.matches(GearTypes.RANGED_WEAPON.get());
        };
    }

    public static boolean matchesSlot(ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot) {
        if (!CoreHelper.isSilentGearItem(stack)) {
            return false;
        }
        GearType type = ((GearItem) stack.getItem()).getGearType();
        return switch (slot) {
            case HEAD -> type.matches(GearTypes.HELMET.get());
            case CHEST -> type.matches(GearTypes.CHESTPLATE.get());
            case LEGS -> type.matches(GearTypes.LEGGINGS.get());
            case FEET -> type.matches(GearTypes.BOOTS.get());
            default -> false;
        };
    }
}
