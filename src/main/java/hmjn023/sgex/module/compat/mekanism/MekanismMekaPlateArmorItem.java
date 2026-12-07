package hmjn023.sgex.module.compat.mekanism;

import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.gear.IModuleHelper;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.config.MekanismConfig;
import mekanism.common.content.gear.IModuleContainerItem;
import mekanism.common.content.gear.Module;
import mekanism.common.content.gear.mekasuit.ModuleJetpackUnit;
import mekanism.common.item.interfaces.IJetpackItem;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.ChemicalUtil;
import mekanism.common.util.StorageUtils;
import hmjn023.sgex.SGEX;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.silentchaos512.gear.api.item.GearType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Supplier;

/**
 * Mekanism-enabled MekaPlate armor item implementing {@link IModuleContainerItem} and {@link IJetpackItem}.
 * Only loaded when Mekanism is installed.
 */
public final class MekanismMekaPlateArmorItem extends MekaPlateArmorItem implements IModuleContainerItem, IJetpackItem {
    private static final ResourceLocation GRAV_FLIGHT_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "mekaplate_grav_flight");

    public MekanismMekaPlateArmorItem(
            Holder<ArmorMaterial> material,
            Type type,
            Supplier<GearType> gearTypeSupplier,
            Properties properties
    ) {
        super(material, type, gearTypeSupplier, properties);
    }

    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (slotId >= 36 && slotId < 40 && entity instanceof Player player) {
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
        IModuleContainerItem.super.adjustAttributes(event);
        if (getType() == Type.CHESTPLATE) {
            ItemStack stack = event.getItemStack();
            IModule<?> grav = IModuleHelper.INSTANCE.getIfEnabled(stack, MekanismModules.GRAVITATIONAL_MODULATING_UNIT);
            if (grav != null && (!MekanismConfig.gear.isLoaded()
                    || grav.hasEnoughEnergy(stack, MekanismConfig.gear.mekaSuitEnergyUsageGravitationalModulation))) {
                event.addModifier(
                        NeoForgeMod.CREATIVE_FLIGHT,
                        new AttributeModifier(GRAV_FLIGHT_MODIFIER_ID, 1.0D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.CHEST
                );
            }
        }
    }

    @Override
    public boolean supportsSlotType(ItemStack stack, EquipmentSlot slotType) {
        return slotType == getEquipmentSlot()
                && getModules(stack).stream().anyMatch(IModule::handlesAnyModeChange);
    }

    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        if (getType() == Type.CHESTPLATE && !entity.isShiftKeyDown()) {
            IModuleContainer container = moduleContainer(stack);
            if (container != null) {
                IModule<?> elytra = container.getIfEnabled(MekanismModules.ELYTRA_UNIT);
                if (elytra != null && (!MekanismConfig.gear.isLoaded()
                        || elytra.canUseEnergy(entity, stack, MekanismConfig.gear.mekaSuitElytraEnergyUsage.get()))) {
                    IModule<ModuleJetpackUnit> jetpack = container.getIfEnabled(MekanismModules.JETPACK_UNIT);
                    return jetpack == null
                            || jetpack.getCustomInstance().mode() != JetpackMode.HOVER
                            || !ChemicalUtil.hasChemicalOfType(stack, MekanismChemicals.HYDROGEN.get());
                }
            }
        }
        return false;
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        if (!entity.level().isClientSide) {
            int nextFlightTicks = flightTicks + 1;
            if (nextFlightTicks % 10 == 0) {
                if (nextFlightTicks % 20 == 0) {
                    IModule<?> elytra = getEnabledModule(stack, MekanismModules.ELYTRA_UNIT);
                    if (elytra != null && MekanismConfig.gear.isLoaded()) {
                        elytra.useEnergy(entity, stack, MekanismConfig.gear.mekaSuitElytraEnergyUsage.get());
                    }
                }
                entity.gameEvent(GameEvent.ELYTRA_GLIDE);
            }
        }
        return true;
    }

    @Override
    public boolean canUseJetpack(ItemStack stack) {
        if (getType() == Type.CHESTPLATE) {
            if (isModuleEnabled(stack, MekanismModules.JETPACK_UNIT)) {
                return ChemicalUtil.hasChemicalOfType(stack, MekanismChemicals.HYDROGEN.get());
            }
            return getModules(stack).stream().anyMatch(module -> module.isEnabled() && module.getData().isExclusive(mekanism.api.gear.ModuleData.ExclusiveFlag.OVERRIDE_JUMP.getMask()));
        }
        return false;
    }

    @Override
    public JetpackMode getJetpackMode(ItemStack stack) {
        IModule<ModuleJetpackUnit> jetpack = getEnabledModule(stack, MekanismModules.JETPACK_UNIT);
        return jetpack != null ? jetpack.getCustomInstance().mode() : JetpackMode.DISABLED;
    }

    @Override
    public double getJetpackThrust(ItemStack stack) {
        IModule<ModuleJetpackUnit> jetpack = getEnabledModule(stack, MekanismModules.JETPACK_UNIT);
        if (jetpack != null) {
            float thrustMultiplier = jetpack.getCustomInstance().getThrustMultiplier();
            int neededGas = Mth.ceil(thrustMultiplier);
            if (neededGas > 1) {
                ChemicalStack contained = StorageUtils.getContainedChemical(stack, MekanismChemicals.HYDROGEN);
                if (neededGas > contained.getAmount()) {
                    thrustMultiplier = (float) contained.getAmount();
                }
            }
            return 0.15D * thrustMultiplier;
        }
        return 0.0D;
    }

    @Override
    public void useJetpackFuel(ItemStack stack) {
        IModule<ModuleJetpackUnit> jetpack = getEnabledModule(stack, MekanismModules.JETPACK_UNIT);
        if (jetpack != null) {
            IChemicalHandler handler = Capabilities.CHEMICAL.getCapability(stack);
            if (handler != null) {
                int needed = Mth.ceil(jetpack.getCustomInstance().getThrustMultiplier());
                handler.extractChemical(MekanismChemicals.HYDROGEN.asStack(needed), mekanism.api.Action.EXECUTE);
            }
        }
    }

    @Override
    public boolean makesPiglinsNeutral(@NotNull ItemStack stack, @NotNull LivingEntity wearer) {
        return true;
    }

    @Override
    public boolean isEnderMask(@NotNull ItemStack stack, @NotNull Player player, @NotNull EnderMan enderman) {
        return getType() == Type.HELMET;
    }

    @Override
    public boolean canWalkOnPowderedSnow(@NotNull ItemStack stack, @NotNull LivingEntity wearer) {
        return getType() == Type.BOOTS;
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
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        var fe = stack.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM);
        if (fe != null) {
            tooltip.add(Component.literal("FE: " + fe.getEnergyStored() + " / " + fe.getMaxEnergyStored())
                    .withStyle(ChatFormatting.AQUA));
        } else {
            IEnergyContainer container = StorageUtils.getEnergyContainer(stack, 0);
            if (container != null) {
                tooltip.add(Component.literal("Energy: " + container.getEnergy() + " / " + container.getMaxEnergy())
                        .withStyle(ChatFormatting.AQUA));
            }
        }
        addModuleDetails(stack, tooltip);
    }
}
