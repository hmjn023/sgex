package hmjn023.sgex.module.compat.mekanism;

import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import hmjn023.sgex.util.GearExtraction;
import mekanism.api.MekanismAPI;
import mekanism.common.registries.MekanismDataComponents;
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
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;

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
        if (!canMergePayload(sourceCatalyst, targetGear)) {
            return;
        }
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

    /** Reject combinations that cannot be represented without losing module or energy state. */
    public static boolean canMergePayload(ItemStack source, ItemStack target) {
        if (!source.getOrDefault(GroupACompatDataComponents.MEKANISM_MODULES.get(), List.of()).isEmpty()
                && !target.getOrDefault(GroupACompatDataComponents.MEKANISM_MODULES.get(), List.of()).isEmpty()) {
            return false;
        }
        var component = mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get();
        var sourceModules = source.get(component);
        var targetModules = target.get(component);
        if (sourceModules != null && targetModules != null) {
            for (var module : sourceModules.typedModules().keySet()) {
                if (targetModules.typedModules().containsKey(module)) {
                    return false;
                }
            }
        }
        var energyType = mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get();
        var sourceEnergy = source.get(energyType);
        var targetEnergy = target.get(energyType);
        boolean sourceCharged = (sourceEnergy != null && sourceEnergy.containers().stream().anyMatch(value -> value > 0))
                || source.getOrDefault(GroupACompatDataComponents.ENERGY.get(), 0) > 0;
        boolean targetCharged = (targetEnergy != null && targetEnergy.containers().stream().anyMatch(value -> value > 0))
                || target.getOrDefault(GroupACompatDataComponents.ENERGY.get(), 0) > 0;
        return !sourceCharged || !targetCharged;
    }

    private static void copyNativeMekanismComponents(ItemStack source, ItemStack target) {
        try {
            var moduleContainer = source.get(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get());
            var targetContainer = target.get(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get());
            if (moduleContainer != null && !moduleContainer.modules().isEmpty()) {
                if (targetContainer == null || targetContainer.modules().isEmpty()) {
                    target.set(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get(), moduleContainer);
                } else {
                    // Keep existing installed modules and their settings on collisions; the
                    // original catalyst remains in the core payload for eventual recovery.
                    var merged = new LinkedHashMap<>(targetContainer.typedModules());
                    moduleContainer.typedModules().forEach(merged::putIfAbsent);
                    var enchantments = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(
                            targetContainer.enchantments());
                    moduleContainer.enchantments().entrySet().forEach(entry ->
                            enchantments.upgrade(entry.getKey(), entry.getIntValue()));
                    target.set(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get(),
                            new mekanism.common.content.gear.ModuleContainer(merged, enchantments.toImmutable()));
                }
            }
            var attachedEnergy = source.get(mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get());
            var targetEnergy = target.get(mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get());
            if (attachedEnergy != null && !attachedEnergy.containers().isEmpty()) {
                var merged = new ArrayList<Long>();
                int size = Math.max(attachedEnergy.containers().size(),
                        targetEnergy == null ? 0 : targetEnergy.containers().size());
                for (int i = 0; i < size; i++) {
                    long sourceAmount = i < attachedEnergy.containers().size() ? attachedEnergy.containers().get(i) : 0L;
                    long targetAmount = targetEnergy != null && i < targetEnergy.containers().size()
                            ? targetEnergy.containers().get(i) : 0L;
                    merged.add(Math.max(sourceAmount, targetAmount));
                }
                target.set(mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get(),
                        new mekanism.common.attachments.containers.energy.AttachedEnergy(List.copyOf(merged)));
            }
        } catch (LinkageError ignored) {
            // Mekanism classes absent in minimal test environments.
        }
    }

    public static void listModules(ItemStack gear, List<GearExtraction.Entry> entries) {
        var stored = gear.get(MekanismDataComponents.MODULE_CONTAINER.get());
        if (stored == null) return;
        for (var module : stored.typedModules().values()) {
            var type = module.getData();
            entries.add(new GearExtraction.Entry(GearExtraction.Kind.MEKA, MekanismAPI.MODULE_REGISTRY.getId(type),
                    new ItemStack(type.getItemHolder()), "×" + module.getInstalledCount(), ""));
        }
    }

    public static ItemStack extractModule(ItemStack gear, int id, Player player) {
        var registry = MekanismAPI.MODULE_REGISTRY;
        var type = registry.byId(id);
        var key = MekanismDataComponents.MODULE_CONTAINER.get();
        var before = gear.get(key);
        if (type == null || before == null || !before.typedModules().containsKey(type)) return ItemStack.EMPTY;
        int count = before.typedModules().get(type).getInstalledCount();
        var energy = gear.get(MekanismDataComponents.ATTACHED_ENERGY.get());
        before.removeModule(player.registryAccess(), gear, registry.wrapAsHolder(type), 1);
        var after = gear.get(key);
        var remaining = after == null ? null : after.typedModules().get(type);
        if ((remaining == null ? 0 : remaining.getInstalledCount()) != count - 1) return ItemStack.EMPTY;
        // Removing an energy unit can reduce capacity below the charge the player owns.
        if (energy != null && energy.containers().stream().anyMatch(value -> value > 0)) {
            var storage = mekanism.common.util.StorageUtils.getEnergyContainer(gear, 0);
            if (storage == null || energy.containers().getFirst() > storage.getMaxEnergy()
                    || !energy.equals(gear.get(MekanismDataComponents.ATTACHED_ENERGY.get()))) return ItemStack.EMPTY;
        }
        return new ItemStack(type.getItemHolder());
    }

    public static boolean hasInstalledModules(ItemStack gear) {
        var modules = gear.get(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get());
        return (modules != null && !modules.modules().isEmpty())
                || !gear.getOrDefault(GroupACompatDataComponents.MEKANISM_MODULES.get(), List.of()).isEmpty();
    }

    /** Move the current module/energy state back to the recovered core, never leave two usable copies. */
    public static void releasePayload(ItemStack gear, ItemStack recoveredCore) {
        updateRecoveredCatalyst(gear, recoveredCore);
        clearMekanismState(gear);

        // A separately stored reconstruction catalyst is recoverable too.  It must not
        // carry a second copy of the modules now returned by the Mekanic core.
        ItemStack retained = gear.getOrDefault(SGEXDataComponents.RECONSTRUCTION_CATALYST.get(),
                ItemContainerContents.EMPTY).copyOne();
        if (!retained.isEmpty()) {
            clearMekanismState(retained);
            ItemStack retainedSource = retained.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                    ItemContainerContents.EMPTY).copyOne();
            if (!retainedSource.isEmpty()) {
                clearMekanismState(retainedSource);
                retained.set(SGEXDataComponents.CATALYST_SOURCE.get(),
                        ItemContainerContents.fromItems(List.of(retainedSource)));
            }
            gear.set(SGEXDataComponents.RECONSTRUCTION_CATALYST.get(), ItemContainerContents.fromItems(List.of(retained)));
        }
    }

    /** Refresh the catalyst snapshot when salvaging the actual equipment. */
    public static void updateRecoveredCatalyst(ItemStack gear, ItemStack recoveredCore) {
        copyCurrentMekanismState(gear, recoveredCore);
        ItemStack original = recoveredCore.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                ItemContainerContents.EMPTY).copyOne();
        if (!original.isEmpty()) {
            copyCurrentMekanismState(gear, original);
            recoveredCore.set(SGEXDataComponents.CATALYST_SOURCE.get(), ItemContainerContents.fromItems(List.of(original)));
        }
    }

    private static void copyCurrentMekanismState(ItemStack source, ItemStack target) {
        var moduleType = mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get();
        var energyType = mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get();
        var modules = source.get(moduleType);
        var energy = source.get(energyType);
        if (modules == null) target.remove(moduleType); else target.set(moduleType, modules);
        if (energy == null) target.remove(energyType); else target.set(energyType, energy);
        var legacyEnergy = source.get(GroupACompatDataComponents.ENERGY.get());
        if (legacyEnergy == null) target.remove(GroupACompatDataComponents.ENERGY.get());
        else target.set(GroupACompatDataComponents.ENERGY.get(), legacyEnergy);
        var legacyModules = source.get(GroupACompatDataComponents.MEKANISM_MODULES.get());
        if (legacyModules == null) target.remove(GroupACompatDataComponents.MEKANISM_MODULES.get());
        else target.set(GroupACompatDataComponents.MEKANISM_MODULES.get(), legacyModules);
    }

    private static void clearMekanismState(ItemStack stack) {
        stack.remove(mekanism.common.registries.MekanismDataComponents.MODULE_CONTAINER.get());
        stack.remove(mekanism.common.registries.MekanismDataComponents.ATTACHED_ENERGY.get());
        stack.remove(GroupACompatDataComponents.ENERGY.get());
        stack.remove(GroupACompatDataComponents.MEKANISM_MODULES.get());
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
