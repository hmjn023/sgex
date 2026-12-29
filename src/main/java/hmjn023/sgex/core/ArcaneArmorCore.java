package hmjn023.sgex.core;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.module.compat.arsnouveau.ArsNouveauModule;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

import java.util.Optional;

public final class ArcaneArmorCore {
    public static final String ITEM_PATH = "arcane_armor_core";
    public static final String FAMILY_PATH = "arcane_armor";
    public static final ResourceLocation FAMILY = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, FAMILY_PATH);
    public static final TagKey<Item> SOURCES = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "arcane_armor_sources"));

    private ArcaneArmorCore() {}

    public static boolean accepts(ItemStack gear, CoreAttachment attachment) {
        return gear.getItem() instanceof ArmorItem target && sourceForSlot(attachment, target.getEquipmentSlot()).isPresent();
    }

    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        ItemStack gear = event.getItemStack();
        if (!(gear.getItem() instanceof ArmorItem armor)) return;
        ItemStack source = findSourceArmor(gear, armor.getEquipmentSlot()).orElse(ItemStack.EMPTY);
        if (source.isEmpty()) return;

        boolean fantasyEnding = BuiltInRegistries.ITEM.getKey(source.getItem()).getNamespace().equals("fantasy_ending");
        boolean ars = isArsArmor(source);
        if (ars) ArsNouveauModule.stripArmorThreads(source);
        EquipmentSlot slot = armor.getEquipmentSlot();
        for (ItemAttributeModifiers.Entry entry : source.getAttributeModifiers().modifiers()) {
            if (entry.slot().test(slot) && inheritsAttribute(entry, fantasyEnding, ars)) {
                event.addModifier(entry.attribute(), entry.modifier(), EquipmentSlotGroup.bySlot(slot));
            }
        }
    }

    public static Optional<ItemStack> findSourceArmor(ItemStack gear, EquipmentSlot slot) {
        return CoreHelper.getInstalledCores(gear).entries().stream()
                .filter(attachment -> attachment.familyId().equals(FAMILY))
                .findFirst()
                .flatMap(attachment -> sourceForSlot(attachment, slot));
    }

    public static ItemStack findArsArmor(ItemStack gear) {
        return gear.getItem() instanceof ArmorItem armor
                ? findSourceArmor(gear, armor.getEquipmentSlot()).filter(ArcaneArmorCore::isArsArmor)
                        .orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
    }

    public static boolean isArsArmor(ItemStack source) {
        String namespace = BuiltInRegistries.ITEM.getKey(source.getItem()).getNamespace();
        return namespace.equals("ars_nouveau") || namespace.equals("allthearcanistgear");
    }

    private static boolean inheritsAttribute(ItemAttributeModifiers.Entry entry, boolean fantasyEnding, boolean ars) {
        var attribute = entry.attribute();
        String namespace = attribute.unwrapKey().map(key -> key.location().getNamespace()).orElse("");
        if (namespace.equals("irons_spellbooks")) return true;
        // Keep the receiving gear's material defense and carry over the donor's extra bonuses.
        return (fantasyEnding || ars) && !attribute.equals(Attributes.ARMOR) && !attribute.equals(Attributes.ARMOR_TOUGHNESS)
                && !attribute.equals(Attributes.KNOCKBACK_RESISTANCE)
                && (ars || namespace.equals("fantasy_ending")
                        || entry.modifier().id().getNamespace().equals("fantasy_ending"));
    }

    private static Optional<ItemStack> sourceForSlot(CoreAttachment attachment, EquipmentSlot slot) {
        var payload = attachment.recoveryPayload().get(SGEXDataComponents.CATALYST_SOURCE.get());
        if (payload == null) return Optional.empty();
        return payload.map(ItemContainerContents::copyOne)
                .filter(source -> source.is(SOURCES) && !CoreHelper.isSilentGearItem(source)
                        && source.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot);
    }
}
