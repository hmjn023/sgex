package hmjn023.sgex.module.compat.mekanism;

import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

/** A data-driven SGEX core item that does not link to the optional mod it represents. */
public final class GroupACompatCoreItem extends Item {
    public enum Target {
        ANY,
        ARMOR,
        HELMET,
        CHESTPLATE,
        LEGGINGS,
        BOOTS,
        WEAPON,
        TOOL,
        RANGED
    }

    private final String family;
    private final int level;
    private final Target target;

    public GroupACompatCoreItem(Properties properties, String family, int level, Target target) {
        super(properties.stacksTo(1));
        this.family = family;
        this.level = level;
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
        coreStack.shrink(1);
        player.getCooldowns().addCooldown(this, 5);
        levelWorld.playSound(
                null,
                player.blockPosition(),
                SoundEvents.ARMOR_EQUIP_GENERIC.value(),
                SoundSource.PLAYERS,
                0.8F,
                1.1F
        );
        return InteractionResultHolder.sidedSuccess(coreStack, false);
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
}
