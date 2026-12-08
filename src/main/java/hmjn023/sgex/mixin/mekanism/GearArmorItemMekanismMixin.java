package hmjn023.sgex.mixin.mekanism;

import mekanism.api.Action;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.gear.ModuleData;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.config.MekanismConfig;
import mekanism.common.content.gear.mekasuit.ModuleJetpackUnit;
import mekanism.common.item.interfaces.IJetpackItem;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.ChemicalUtil;
import mekanism.common.util.StorageUtils;
import hmjn023.sgex.module.compat.mekanism.MekanismModule;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.silentchaos512.gear.item.gear.GearArmorItem;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = GearArmorItem.class, remap = false)
public abstract class GearArmorItemMekanismMixin extends ArmorItem implements IJetpackItem {
    protected GearArmorItemMekanismMixin(net.minecraft.core.Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        if (getType() == Type.CHESTPLATE && !entity.isShiftKeyDown() && MekanismModule.isMekaArmorStack(stack)) {
            IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(stack);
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
        return super.canElytraFly(stack, entity);
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        if (MekanismModule.isMekaArmorStack(stack)) {
            if (!entity.level().isClientSide) {
                int nextFlightTicks = flightTicks + 1;
                if (nextFlightTicks % 10 == 0) {
                    if (nextFlightTicks % 20 == 0) {
                        IModule<?> elytra = IModuleHelper.INSTANCE.getIfEnabled(stack, MekanismModules.ELYTRA_UNIT);
                        if (elytra != null && MekanismConfig.gear.isLoaded()) {
                            elytra.useEnergy(entity, stack, MekanismConfig.gear.mekaSuitElytraEnergyUsage.get());
                        }
                    }
                    entity.gameEvent(GameEvent.ELYTRA_GLIDE);
                }
            }
            return true;
        }
        return super.elytraFlightTick(stack, entity, flightTicks);
    }

    @Override
    public boolean canUseJetpack(ItemStack stack) {
        if (getType() == Type.CHESTPLATE && MekanismModule.isMekaArmorStack(stack)) {
            if (IModuleHelper.INSTANCE.isEnabled(stack, MekanismModules.JETPACK_UNIT)) {
                return ChemicalUtil.hasChemicalOfType(stack, MekanismChemicals.HYDROGEN.get());
            }
            IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(stack);
            if (container != null) {
                return container.modules().stream().anyMatch(module ->
                        module.isEnabled() && module.getData().isExclusive(ModuleData.ExclusiveFlag.OVERRIDE_JUMP.getMask()));
            }
        }
        return false;
    }

    @Override
    public JetpackMode getJetpackMode(ItemStack stack) {
        if (!MekanismModule.isMekaArmorStack(stack)) {
            return JetpackMode.DISABLED;
        }
        IModule<ModuleJetpackUnit> jetpack = IModuleHelper.INSTANCE.getIfEnabled(stack, MekanismModules.JETPACK_UNIT);
        return jetpack != null ? jetpack.getCustomInstance().mode() : JetpackMode.DISABLED;
    }

    @Override
    public double getJetpackThrust(ItemStack stack) {
        if (!MekanismModule.isMekaArmorStack(stack)) {
            return 0.0D;
        }
        IModule<ModuleJetpackUnit> jetpack = IModuleHelper.INSTANCE.getIfEnabled(stack, MekanismModules.JETPACK_UNIT);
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
        if (!MekanismModule.isMekaArmorStack(stack)) {
            return;
        }
        IModule<ModuleJetpackUnit> jetpack = IModuleHelper.INSTANCE.getIfEnabled(stack, MekanismModules.JETPACK_UNIT);
        if (jetpack != null) {
            IChemicalHandler handler = Capabilities.CHEMICAL.getCapability(stack);
            if (handler != null) {
                int needed = Mth.ceil(jetpack.getCustomInstance().getThrustMultiplier());
                handler.extractChemical(MekanismChemicals.HYDROGEN.asStack(needed), Action.EXECUTE);
            }
        }
    }
}
