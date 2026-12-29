package hmjn023.sgex.util;

import hmjn023.sgex.module.compat.arsnouveau.ArsNouveauModule;
import hmjn023.sgex.module.compat.draconicevolution.DraconicEvolutionModule;
import hmjn023.sgex.module.compat.mekanism.MekanicCoreItem;
import hmjn023.sgex.module.compat.psi.PsiModule;
import hmjn023.sgex.registry.SGEXDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.fml.ModList;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.setup.gear.PartTypes;
import net.silentchaos512.gear.util.GearData;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Only the server commits a result. No capability or mutable module on the input is edited. */
public final class GearExtraction {
    private GearExtraction() {}

    public enum Kind { CORE, PART, DE, MEKA, THREAD, SENSOR }

    public record Entry(Kind kind, int index, ItemStack icon, String detail, String lock) {
        public boolean available() {
            return lock.isEmpty() && !icon.isEmpty();
        }
    }

    public record Result(ItemStack gear, ItemStack output) {}

    public static boolean blocksSalvage(ItemStack gear) {
        return !CoreHelper.getInstalledCores(gear).activeEntries().isEmpty()
                || gear.has(SGEXDataComponents.PSI_SENSOR.get()) || PsiModule.hasBullets(gear)
                || DraconicEvolutionModule.hasModules(gear) || ArsNouveauModule.hasThreads(gear)
                || (ModList.get().isLoaded("mekanism") && MekanicCoreItem.hasInstalledModules(gear));
    }

    public static List<Entry> entries(ItemStack gear) {
        if (gear.getCount() != 1 || !(gear.getItem() instanceof GearItem item)) return List.of();
        var list = new ArrayList<Entry>();
        var cores = CoreHelper.getInstalledCores(gear).activeEntries();
        for (int i = 0; i < cores.size(); i++) {
            var core = cores.get(i);
            var family = core.familyId();
            String lock = "";
            if (!core.removable() || !core.recoverable()) lock = "permanent";
            else if (!DraconicEvolutionModule.canRemove(gear, family)) lock = "modules";
            else if (!ArsNouveauModule.canRemove(gear, family)) lock = "threads";
            else if (!PsiModule.canRemove(gear, family)) lock = "sockets";
            list.add(new Entry(Kind.CORE, i, new ItemStack(BuiltInRegistries.ITEM.get(core.coreId())),
                    core.level() > 1 ? "Lv." + core.level() : "", lock));
        }
        var sensor = gear.getOrDefault(SGEXDataComponents.PSI_SENSOR.get(), ItemContainerContents.EMPTY).copyOne();
        if (!sensor.isEmpty()) list.add(new Entry(Kind.SENSOR, 0, sensor, "", ""));
        DraconicEvolutionModule.listModules(gear, list);
        if (ModList.get().isLoaded("mekanism")) MekanicCoreItem.listModules(gear, list);
        ArsNouveauModule.listThreads(gear, list);
        var parts = GearData.getConstruction(gear).parts();
        for (int i = 0; i < parts.size(); i++) {
            var part = parts.get(i);
            var type = part.getType();
            boolean binding = type == PartTypes.BINDING.get() && !BuiltInRegistries.ITEM.getKey(gear.getItem())
                    .equals(ResourceLocation.parse("sgex:revival_spellbook"));
            if (!binding && type != PartTypes.TIP.get() && type != PartTypes.COATING.get()
                    && type != PartTypes.GRIP.get() && type != PartTypes.LINING.get()
                    && type != PartTypes.MISC_UPGRADE.get()) continue;
            if (!item.requiresPartOfType(type) && part.isValid() && !part.getItem().isEmpty()
                    && !SalvagePlan.isCatalyst(part.getItem())) {
                list.add(new Entry(Kind.PART, i, part.getItem().copyWithCount(1), "", ""));
            }
        }
        return List.copyOf(list);
    }

    public static Optional<Result> extract(ItemStack input, Entry choice, Player player) {
        if (player.level().isClientSide || !choice.available() || input.getCount() != 1) return Optional.empty();
        var access = player.registryAccess();
        var gear = ItemStack.parse(access, input.save(access)).orElse(ItemStack.EMPTY);
        if (entries(gear).stream().noneMatch(e -> e.available() && e.kind == choice.kind && e.index == choice.index
                && e.detail.equals(choice.detail) && ItemStack.isSameItemSameComponents(e.icon, choice.icon))) {
            return Optional.empty();
        }
        int index = choice.index;
        if (choice.kind == Kind.CORE) {
            var family = CoreHelper.getInstalledCores(gear).activeEntries().get(index).familyId();
            return CoreHelper.prepareCoreRemoval(gear, family)
                    .map(removal -> new Result(removal.updatedGear(), removal.removedCore()));
        }
        var result = switch (choice.kind) {
            case PART -> removePart(gear, index, player);
            case SENSOR -> PsiModule.extractSensor(gear);
            case DE -> DraconicEvolutionModule.extractModule(gear, index, player);
            case MEKA -> MekanicCoreItem.extractModule(gear, index, player);
            case THREAD -> ArsNouveauModule.extractThread(gear, index);
            default -> ItemStack.EMPTY;
        };
        if (result.getCount() != 1 || !ItemStack.isSameItem(result, choice.icon)) return Optional.empty();
        return Optional.of(new Result(gear, result));
    }

    private static ItemStack removePart(ItemStack gear, int index, Player player) {
        var parts = new ArrayList<>(GearData.getConstruction(gear).parts());
        var removed = parts.remove(index);
        var output = removed.getItem().copyWithCount(1);
        int damage = gear.getDamageValue();
        int max = gear.getMaxDamage();
        GearData.writeConstructionParts(gear, parts);
        removed.onRemoveFromGear(gear);
        GearData.recalculateGearData(gear, player);
        if (max > 0 && damage > 0) {
            gear.setDamageValue((int) Math.ceil((double) damage * gear.getMaxDamage() / max));
        }
        return output;
    }
}
