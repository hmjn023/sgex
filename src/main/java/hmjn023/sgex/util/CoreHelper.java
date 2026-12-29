package hmjn023.sgex.util;

import hmjn023.sgex.core.CoreDefinition;
import hmjn023.sgex.core.ArcaneArmorCore;
import hmjn023.sgex.core.SGEXCoreDefinitions;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.module.compat.psi.PsiModule;
import hmjn023.sgex.module.compat.draconicevolution.DraconicEvolutionModule;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.module.compat.arsnouveau.ArsNouveauModule;
import hmjn023.sgex.registry.SGEXDataComponents;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.Optional;

public final class CoreHelper {
    private CoreHelper() {
    }

    public static boolean isSilentGearItem(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof GearItem;
    }

    public static boolean isSilentGearBoot(ItemStack stack) {
        return isSilentGearItem(stack)
                && ((GearItem) stack.getItem()).getGearType().matches(GearTypes.BOOTS.get());
    }

    public static InstalledCores getInstalledCores(ItemStack gearStack) {
        if (!isSilentGearItem(gearStack)) {
            return InstalledCores.EMPTY;
        }
        return gearStack.getOrDefault(SGEXDataComponents.CORES.get(), InstalledCores.EMPTY);
    }

    public static boolean hasCore(ItemStack gearStack, ResourceLocation familyId) {
        return getInstalledCores(gearStack).containsFamily(familyId);
    }

    public static Optional<CoreAttachment> attachmentFor(ItemStack coreStack) {
        return SGEXCoreDefinitions.attachmentFor(coreStack);
    }

    public static Optional<ItemStack> installCore(
            ItemStack gearStack,
            CoreAttachment attachment,
            CoreInstallMode mode
    ) {
        if (!isSilentGearItem(gearStack) || gearStack.getCount() != 1 || !attachment.isValid()) {
            return Optional.empty();
        }
        CoreDefinition definition = SGEXCoreDefinitions.get(attachment.coreId()).orElse(null);
        if (definition == null || !definition.accepts(gearStack)
                || (attachment.familyId().equals(ArcaneArmorCore.FAMILY) && !ArcaneArmorCore.accepts(gearStack, attachment))) {
            return Optional.empty();
        }
        if (ArsNouveauModule.isAlterative(attachment.familyId()) && !ArcaneArmorCore.findArsArmor(gearStack).isEmpty()) {
            return Optional.empty();
        }

        InstalledCores installed = getInstalledCores(gearStack);
        CoreAttachment effectiveAttachment = attachment;
        if (mode == CoreInstallMode.PROGRESSION
                && repeatsSameCore(definition)) {
            int currentLevel = installed.entries().stream()
                    .filter(entry -> entry.familyId().equals(attachment.familyId()))
                    .mapToInt(CoreAttachment::level)
                    .max()
                    .orElse(0);
            if (currentLevel >= definition.maximumLevel()) {
                return Optional.empty();
            }
            if (currentLevel > 0) {
                effectiveAttachment = new CoreAttachment(
                        attachment.coreId(),
                        attachment.familyId(),
                        currentLevel + 1,
                        attachment.removable(),
                        attachment.recoverable(),
                        attachment.allowOverwrite(),
                        attachment.recoveryPayload()
                );
            }
        }
        Optional<InstalledCores> updated = installed.with(effectiveAttachment, mode);
        if (updated.isEmpty() && definition.allowOverwrite()) {
            updated = installed.with(effectiveAttachment, CoreInstallMode.ALLOW_SAME_LEVEL_OVERWRITE);
        }
        if (updated.isEmpty()) {
            return Optional.empty();
        }

        ItemStack result = gearStack.copy();
        result.setCount(1);
        result.set(SGEXDataComponents.CORES.get(), updated.orElseThrow());
        if (attachment.familyId().equals(ArcaneArmorCore.FAMILY)) {
            ItemStack source = ArcaneArmorCore.findArsArmor(result);
            if (!source.isEmpty()) {
                if (ArsNouveauModule.hasAlterative(gearStack)) return Optional.empty();
                ArsNouveauModule.copyArmorThreads(source, result);
            }
        }
        return Optional.of(result);
    }

    public static Optional<ItemStack> installCore(ItemStack gearStack, ItemStack coreStack, CoreInstallMode mode) {
        if (ModList.get().isLoaded("mekanism")
                && coreStack.getItem() instanceof hmjn023.sgex.module.compat.mekanism.MekanicCoreItem
                && !hmjn023.sgex.module.compat.mekanism.MekanicCoreItem.canMergePayload(coreStack, gearStack)) {
            return Optional.empty();
        }
        return attachmentFor(coreStack).flatMap(attachment -> installCore(gearStack, attachment, mode));
    }

    private static boolean repeatsSameCore(CoreDefinition definition) {
        return definition.level() == 1 && definition.maximumLevel() > 1
                && SGEXCoreDefinitions.all().values().stream().noneMatch(other ->
                        other.familyId().equals(definition.familyId()) && other.level() > 1);
    }

    public static Optional<CoreRemoval> prepareCoreRemoval(ItemStack gearStack) {
        return prepareCoreRemoval(gearStack, null);
    }

    public static Optional<CoreRemoval> prepareCoreRemoval(ItemStack gearStack, ResourceLocation family) {
        if (!isSilentGearItem(gearStack) || gearStack.getCount() != 1) {
            return Optional.empty();
        }

        InstalledCores installed = getInstalledCores(gearStack);
        if (!installed.isValid()) {
            return Optional.empty();
        }
        CoreAttachment removed = installed.entries().stream()
                .filter(core -> family == null || core.familyId().equals(family))
                .filter(CoreAttachment::removable)
                .filter(core -> PsiModule.canRemove(gearStack, core.familyId())
                        && ArsNouveauModule.canRemove(gearStack, core.familyId())
                        && DraconicEvolutionModule.canRemove(gearStack, core.familyId()))
                .findFirst()
                .orElse(null);
        if (removed == null) {
            return Optional.empty();
        }
        ItemStack restored = restoreCore(removed).orElse(null);
        if (restored == null) {
            return Optional.empty();
        }

        ItemStack updatedGear = gearStack.copy();
        InstalledCores remaining = installed.withoutFamily(removed.familyId()).orElse(InstalledCores.EMPTY);
        // The template has one return slot. Keep remaining levels on the gear for non-stackable cores.
        if (restored.getCount() > restored.getMaxStackSize()) {
            var lower = new CoreAttachment(removed.coreId(), removed.familyId(), removed.level() - 1,
                    removed.removable(), removed.recoverable(), removed.allowOverwrite(), DataComponentPatch.EMPTY);
            remaining = new InstalledCores(installed.entries().stream().map(c -> c == removed ? lower : c).toList());
            restored.setCount(1);
        }
        releaseOptionalPayload(updatedGear, restored, removed);
        writeCores(updatedGear, remaining);
        return Optional.of(new CoreRemoval(updatedGear, restored));
    }

    public static Optional<CoreAttachment> removeCore(ItemStack gearStack, ResourceLocation familyId) {
        if (!isSilentGearItem(gearStack) || gearStack.getCount() != 1) {
            return Optional.empty();
        }
        InstalledCores installed = getInstalledCores(gearStack);
        if (!installed.isValid()) {
            return Optional.empty();
        }
        Optional<CoreAttachment> removed = installed.entries().stream()
                .filter(core -> core.familyId().equals(familyId) && core.removable())
                .findFirst();
        if (removed.isEmpty() || !PsiModule.canRemove(gearStack, familyId)
                || !ArsNouveauModule.canRemove(gearStack, familyId)
                || !DraconicEvolutionModule.canRemove(gearStack, familyId)
                || restoreCore(removed.orElseThrow()).isEmpty()) {
            return Optional.empty();
        }

        ItemStack restored = restoreCore(removed.orElseThrow()).orElseThrow();
        releaseOptionalPayload(gearStack, restored, removed.orElseThrow());
        CoreAttachment old = removed.orElseThrow();
        CoreAttachment recovered = new CoreAttachment(old.coreId(), old.familyId(), old.level(), old.removable(),
                old.recoverable(), old.allowOverwrite(), restored.getComponentsPatch());
        InstalledCores remaining = installed.withoutFamily(familyId).orElse(InstalledCores.EMPTY);
        writeCores(gearStack, remaining);
        return Optional.of(recovered);
    }

    static Optional<ItemStack> restoreCore(CoreAttachment core) {
        Optional<Item> item = BuiltInRegistries.ITEM.getOptional(core.coreId());
        if (item.isEmpty() || item.orElseThrow() == Items.AIR) {
            return Optional.empty();
        }
        ItemStack restored = new ItemStack(item.orElseThrow());
        SGEXCoreDefinitions.get(core.coreId()).filter(CoreHelper::repeatsSameCore)
                .ifPresent(def -> restored.setCount(Math.clamp(core.level(), 1, def.maximumLevel())));
        DataComponentPatch payload = core.recoveryPayload();
        if (!payload.isEmpty()) {
            restored.applyComponents(payload);
        }
        return Optional.of(restored);
    }

    private static void releaseOptionalPayload(ItemStack gear, ItemStack recovered, CoreAttachment core) {
        if (core.familyId().equals(ResourceLocation.parse("sgex:evolved"))) {
            DraconicEvolutionModule.clearEmptyHost(gear);
        }
        if (core.familyId().equals(ArcaneArmorCore.FAMILY)) {
            ArsNouveauModule.recoverArmorThreads(gear, recovered);
        }
        if (core.familyId().equals(ResourceLocation.fromNamespaceAndPath("sgex", "mekanic"))
                && ModList.get().isLoaded("mekanism")) {
            hmjn023.sgex.module.compat.mekanism.MekanicCoreItem.releasePayload(gear, recovered);
        }
    }

    private static void writeCores(ItemStack gearStack, InstalledCores cores) {
        if (!cores.isValid()) {
            return;
        }
        if (cores.entries().isEmpty()) {
            gearStack.remove(SGEXDataComponents.CORES.get());
        } else {
            gearStack.set(SGEXDataComponents.CORES.get(), cores);
        }
    }

    public record CoreRemoval(ItemStack updatedGear, ItemStack removedCore) {
    }

}
