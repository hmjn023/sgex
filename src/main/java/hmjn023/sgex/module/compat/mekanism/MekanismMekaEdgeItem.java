package hmjn023.sgex.module.compat.mekanism;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.gear.IModuleHelper;
import mekanism.common.config.MekanismConfig;
import mekanism.common.content.gear.IRadialModuleContainerItem;
import mekanism.common.content.gear.Module;
import mekanism.common.content.gear.mekatool.ModuleAttackAmplificationUnit;
import mekanism.common.content.gear.mekatool.ModuleExcavationEscalationUnit;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.StorageUtils;
import hmjn023.sgex.SGEX;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.silentchaos512.gear.api.item.GearType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Supplier;

/**
 * Mekanism-enabled MekaEdge item implementing {@link IRadialModuleContainerItem}.
 * Only loaded when Mekanism is installed.
 */
public final class MekanismMekaEdgeItem extends MekaEdgeItem implements IRadialModuleContainerItem {
    private static final ResourceLocation RADIAL_ID =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "meka_edge");
    private static final ResourceLocation ATTACK_AMP_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "meka_edge_attack_amp");

    public MekanismMekaEdgeItem(Properties properties, Supplier<GearType> gearTypeSupplier) {
        super(properties, gearTypeSupplier);
    }

    @Override
    public ResourceLocation getRadialIdentifier() {
        return RADIAL_ID;
    }

    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if ((isSelected || (entity instanceof LivingEntity living && living.getOffhandItem() == stack))
                && entity instanceof Player player) {
            IModuleContainer container = moduleContainer(stack);
            if (container != null) {
                for (IModule<?> module : container.modules()) {
                    if (module instanceof Module<?> concrete) {
                        concrete.tick(container, stack, player);
                    }
                }
            }
        }
    }

    @Override
    public void adjustAttributes(ItemAttributeModifierEvent event) {
        IRadialModuleContainerItem.super.adjustAttributes(event);
        ItemStack stack = event.getItemStack();
        IModule<ModuleAttackAmplificationUnit> attackAmp = getEnabledModule(stack, MekanismModules.ATTACK_AMPLIFICATION_UNIT);
        if (attackAmp != null) {
            int bonus = attackAmp.getCustomInstance().getDamage();
            if (bonus > 0) {
                IEnergyContainer energy = StorageUtils.getEnergyContainer(stack, 0);
                long cost = MekanismConfig.gear.isLoaded()
                        ? Math.round(MekanismConfig.gear.mekaToolEnergyUsageWeapon.get() * (bonus / 4.0D))
                        : 100L;
                if (energy != null && energy.extract(cost, Action.SIMULATE, AutomationType.MANUAL) >= cost) {
                    event.addModifier(
                            Attributes.ATTACK_DAMAGE,
                            new AttributeModifier(ATTACK_AMP_MODIFIER_ID, bonus, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND
                    );
                }
            }
        }
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float base = super.getDestroySpeed(stack, state);
        IModule<ModuleExcavationEscalationUnit> excavation = getEnabledModule(stack, MekanismModules.EXCAVATION_ESCALATION_UNIT);
        if (excavation != null) {
            IEnergyContainer energy = StorageUtils.getEnergyContainer(stack, 0);
            if (energy != null && !energy.isEmpty()) {
                return Math.max(base, excavation.getCustomInstance().getEfficiency());
            }
        }
        return base;
    }

    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        IModule<ModuleAttackAmplificationUnit> attackAmp = getEnabledModule(stack, MekanismModules.ATTACK_AMPLIFICATION_UNIT);
        if (attackAmp != null) {
            int damage = attackAmp.getCustomInstance().getDamage();
            if (damage > 0) {
                IEnergyContainer energy = StorageUtils.getEnergyContainer(stack, 0);
                if (energy != null && !energy.isEmpty()) {
                    long cost = MekanismConfig.gear.isLoaded()
                            ? Math.round(MekanismConfig.gear.mekaToolEnergyUsageWeapon.get() * (damage / 4.0D))
                            : 100L;
                    energy.extract(cost, Action.EXECUTE, AutomationType.MANUAL);
                }
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        for (IModule<?> module : getModules(stack)) {
            if (module.isEnabled()) {
                InteractionResult result = onModuleItemUse(module, context);
                if (result != InteractionResult.PASS) {
                    return result;
                }
            }
        }
        return super.useOn(context);
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(@NotNull ItemStack stack, @NotNull Player player, @NotNull LivingEntity entity, @NotNull InteractionHand hand) {
        IModuleContainer container = moduleContainer(stack);
        if (container != null) {
            for (IModule<?> module : container.modules()) {
                if (module.isEnabled()) {
                    InteractionResult result = onModuleInteract(module, player, entity, hand, container, stack);
                    if (result != InteractionResult.PASS) {
                        return result;
                    }
                }
            }
        }
        return super.interactLivingEntity(stack, player, entity, hand);
    }

    @Override
    public boolean canPerformAction(@NotNull ItemStack stack, @NotNull ItemAbility itemAbility) {
        IModuleContainer container = moduleContainer(stack);
        if (container != null) {
            for (IModule<?> module : container.modules()) {
                if (module.isEnabled() && onModuleCanPerformAction(module, container, stack, itemAbility)) {
                    return true;
                }
            }
        }
        return super.canPerformAction(stack, itemAbility);
    }

    @SuppressWarnings("unchecked")
    private static <MODULE extends ICustomModule<MODULE>> InteractionResult onModuleItemUse(IModule<MODULE> module, UseOnContext context) {
        return module.getCustomInstance().onItemUse(module, context);
    }

    @SuppressWarnings("unchecked")
    private static <MODULE extends ICustomModule<MODULE>> InteractionResult onModuleInteract(
            IModule<MODULE> module,
            Player player,
            LivingEntity entity,
            InteractionHand hand,
            IModuleContainer container,
            ItemStack stack
    ) {
        return module.getCustomInstance().onInteract(module, player, entity, hand, container, stack);
    }

    @SuppressWarnings("unchecked")
    private static <MODULE extends ICustomModule<MODULE>> boolean onModuleCanPerformAction(
            IModule<MODULE> module,
            IModuleContainer container,
            ItemStack stack,
            ItemAbility itemAbility
    ) {
        return module.getCustomInstance().canPerformAction(module, container, stack, itemAbility);
    }

    @Override
    public boolean supportsSlotType(ItemStack stack, EquipmentSlot slotType) {
        return (slotType == EquipmentSlot.MAINHAND || slotType == EquipmentSlot.OFFHAND)
                && getModules(stack).stream().anyMatch(IModule::handlesAnyModeChange);
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return StorageUtils.getEnergyBarWidth(stack);
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return MekanismConfig.client.isLoaded() ? MekanismConfig.client.energyColor.get() : 0x3CFE9A;
    }

    @Override
    public int getEnchantmentLevel(@NotNull ItemStack stack, @NotNull Holder<Enchantment> enchantment) {
        int base = super.getEnchantmentLevel(stack, enchantment);
        IModuleContainer container = moduleContainer(stack);
        return container == null ? base : Math.max(base, container.getModuleEnchantmentLevel(enchantment));
    }

    @Override
    public @NotNull ItemEnchantments getAllEnchantments(@NotNull ItemStack stack, @NotNull HolderLookup.RegistryLookup<Enchantment> lookup) {
        ItemEnchantments base = super.getAllEnchantments(stack, lookup);
        IModuleContainer container = moduleContainer(stack);
        if (container == null || container.moduleBasedEnchantments().isEmpty()) {
            return base;
        }
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(base);
        container.moduleBasedEnchantments().entrySet().forEach(entry ->
                mutable.upgrade(entry.getKey(), entry.getIntValue())
        );
        return mutable.toImmutable();
    }

    @Override
    public void onDestroyed(@NotNull ItemEntity itemEntity, @NotNull DamageSource damageSource) {
        IModuleHelper.INSTANCE.dropModuleContainerContents(itemEntity, damageSource);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var fe = stack.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM);
        if (fe != null) {
            tooltip.add(Component.literal("FE: " + fe.getEnergyStored() + " / " + fe.getMaxEnergyStored())
                    .withStyle(ChatFormatting.AQUA));
        } else {
            super.appendHoverText(stack, context, tooltip, flag);
            addModuleDetails(stack, tooltip);
            return;
        }
        tooltip.add(Component.translatable("tooltip.sgex.meka_edge.mode", getMode(stack).id())
                .withStyle(ChatFormatting.GRAY));
        addModuleDetails(stack, tooltip);
    }
}
