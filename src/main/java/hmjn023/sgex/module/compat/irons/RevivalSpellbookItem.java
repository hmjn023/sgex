package hmjn023.sgex.module.compat.irons;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.fml.ModList;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

/** Rebuilt 12-slot Iron's Spells spellbook host item. */
public final class RevivalSpellbookItem extends Item implements GearItem {
    public static final int MAX_SPELL_SLOTS = 12;

    public RevivalSpellbookItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public GearType getGearType() {
        return GearTypes.WEAPON.get();
    }

    public static int maxSpellSlots() {
        return MAX_SPELL_SLOTS;
    }

    public static ListTag getStoredSpells(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return new ListTag();
        }
        CompoundTag root = customData.copyTag();
        return root.getCompound("sgex").getCompound("irons").getList("spells", Tag.TAG_COMPOUND);
    }

    public static void copySpellData(ItemStack source, ItemStack target) {
        if (source == null || source.isEmpty() || target == null || target.isEmpty()) {
            return;
        }
        CustomData customData = source.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag sourceTag = customData.copyTag();
            if (sourceTag.contains("ISB_Spells")) {
                CompoundTag targetTag = target.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                targetTag.put("ISB_Spells", sourceTag.getCompound("ISB_Spells").copy());
                target.set(DataComponents.CUSTOM_DATA, CustomData.of(targetTag));
            }
        }
        if (ModList.get().isLoaded("irons_spellbooks")) {
            IronsSpellbookApiBridge.copySpellContainer(source, target);
        }
    }
}
