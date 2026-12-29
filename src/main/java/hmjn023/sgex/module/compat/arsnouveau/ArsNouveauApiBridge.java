// SPDX-License-Identifier: GPL-3.0-only
// Integration based on TicEXArsModule (LGPL-3.0-only), (c) 2025, 2026 Moffy.
// Adapted for Silent Gear by hmjn023, 2026-12-30. See THIRD_PARTY_NOTICES.md.

package hmjn023.sgex.module.compat.arsnouveau;

import com.hollingsworth.arsnouveau.api.perk.ITickablePerk;
import com.hollingsworth.arsnouveau.api.perk.PerkInstance;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import com.hollingsworth.arsnouveau.api.registry.PerkRegistry;
import com.hollingsworth.arsnouveau.api.registry.SpellCasterRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractCaster;
import com.hollingsworth.arsnouveau.api.util.PerkUtil;
import com.hollingsworth.arsnouveau.common.perk.RepairingPerk;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.common.items.data.ReactiveCasterData;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hollingsworth.arsnouveau.common.perk.EmptyPerk;
import hmjn023.sgex.util.GearExtraction;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.core.ArcaneArmorCore;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.module.compat.cctweaked.CCTweakedModule;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * Native 1.21.1 Ars Nouveau API integration.
 * Only loaded when {@code ars_nouveau} is present.
 */
final class ArsNouveauApiBridge {
    private static final ResourceLocation MAX_MANA_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "alterative_max_mana");
    private static final ResourceLocation MANA_REGEN_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "alterative_mana_regen");
    private static final List<List<PerkSlot>> DEFAULT_THREAD_TIERS = List.of(
            List.of(PerkSlot.ONE),
            List.of(PerkSlot.ONE, PerkSlot.TWO),
            List.of(PerkSlot.ONE, PerkSlot.TWO, PerkSlot.THREE)
    );

    private ArsNouveauApiBridge() {
    }

    static void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        neoForgeEventBus.addListener(ArsNouveauApiBridge::onCriticalHit);
        neoForgeEventBus.addListener(ArsNouveauApiBridge::onAttackEntity);
        neoForgeEventBus.addListener(ArsNouveauApiBridge::onRightClickItem);
        neoForgeEventBus.addListener(ArsNouveauApiBridge::onLivingDamagePost);
        neoForgeEventBus.addListener(ArsNouveauApiBridge::onPlayerTick);
        neoForgeEventBus.addListener(ArsNouveauApiBridge::onItemAttributes);
    }

    private static void onCriticalHit(CriticalHitEvent event) {
        if (!event.isCriticalHit()) {
            return;
        }
        tryReactiveCast(event.getEntity(), event.getEntity().getMainHandItem());
    }

    private static void onAttackEntity(AttackEntityEvent event) {
        tryReactiveCast(event.getEntity(), event.getEntity().getMainHandItem());
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        tryReactiveCast(event.getEntity(), event.getItemStack());
    }

    private static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        for (ItemStack armor : player.getArmorSlots()) {
            if (CoreHelper.hasCore(armor, ArsNouveauModule.REACTIVE_FAMILY)) {
                if (tryReactiveCast(player, armor)) {
                    break;
                }
            }
        }
    }

    static boolean tryReactiveCast(Player player, ItemStack gear) {
        if (player == null || player.level().isClientSide()
                || !CoreHelper.hasCore(gear, ArsNouveauModule.REACTIVE_FAMILY)
                || !CCTweakedModule.isFeatureEnabled(player, "reactive")) {
            return false;
        }
        long now = player.level().getGameTime();
        if (!ReactiveCooldown.isReady(gear, now)) {
            return false;
        }
        if (castSpell(player, gear)) {
            ReactiveCooldown.markUsed(gear, now, SGEXConfig.REACTIVE_COOLDOWN.get());
            return true;
        }
        return false;
    }

    private static boolean castSpell(Player player, ItemStack gear) {
        ReactiveCasterData reactive = gear.get(DataComponentRegistry.REACTIVE_CASTER.get());
        if (reactive != null && reactive.getSpell().isValid()) {
            reactive.castSpell(player.level(), player, InteractionHand.MAIN_HAND, null);
            return true;
        }
        AbstractCaster<?> caster = SpellCasterRegistry.from(gear);
        if (caster != null && caster.getSpell().isValid()) {
            caster.castSpell(player.level(), player, InteractionHand.MAIN_HAND, null);
            return true;
        }
        return false;
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        int maxLevel = 0;
        for (ItemStack armor : player.getArmorSlots()) {
            maxLevel = Math.max(maxLevel, CoreEffectHandlers.level(armor, ArsNouveauModule.ALTERATIVE_FAMILY));
        }
        // TiCEX invokes Alterative's inventory tick for equipped and carried gear alike.
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack gear = player.getInventory().getItem(slot);
            int level = CoreEffectHandlers.level(gear, ArsNouveauModule.ALTERATIVE_FAMILY);
            if (level <= 0) {
                if (!ArcaneArmorCore.findArsArmor(gear).isEmpty()) tickThreads(gear, player);
                continue;
            }
            syncThreadSlots(gear, level);
            tickThreads(gear, player);
        }
        updateManaBonuses(player, maxLevel);
    }

    private static void tickThreads(ItemStack gear, Player player) {
        RepairingPerk.attemptRepair(gear, player);
        for (PerkInstance instance : PerkUtil.getPerksFromItem(gear)) {
            if (instance.getPerk() instanceof ITickablePerk tickable) {
                tickable.tick(gear, player.level(), player, instance);
            }
        }
    }

    static boolean hasThreads(ItemStack gear) {
        var holder = gear.get(DataComponentRegistry.ARMOR_PERKS.get());
        return holder != null && holder.getPerks().stream().anyMatch(perk -> !(perk instanceof EmptyPerk));
    }

    static void listThreads(ItemStack gear, List<GearExtraction.Entry> entries) {
        var perks = gear.get(DataComponentRegistry.ARMOR_PERKS.get()).getPerks();
        for (int i = 0; i < perks.size(); i++) {
            var perk = perks.get(i);
            if (perk instanceof EmptyPerk) continue;
            var item = PerkRegistry.getPerkItemMap().get(perk.getRegistryName());
            if (item != null) entries.add(new GearExtraction.Entry(GearExtraction.Kind.THREAD, i,
                    new ItemStack(item), "#" + (i + 1), ""));
        }
    }

    static ItemStack extractThread(ItemStack gear, int index) {
        var type = DataComponentRegistry.ARMOR_PERKS.get();
        var holder = gear.get(type);
        var perks = new java.util.ArrayList<>(holder.getPerks());
        var old = perks.set(index, EmptyPerk.INSTANCE);
        var item = PerkRegistry.getPerkItemMap().get(old.getRegistryName());
        if (item == null || old instanceof EmptyPerk) return ItemStack.EMPTY;
        gear.set(type, holder.setPerks(perks));
        return new ItemStack(item);
    }

    static void copyArmorThreads(ItemStack source, ItemStack target) {
        ArmorPerkHolder holder = source.get(DataComponentRegistry.ARMOR_PERKS.get());
        if (holder != null) target.set(DataComponentRegistry.ARMOR_PERKS.get(), holder);
    }

    static void clearArmorThreads(ItemStack gear) {
        gear.remove(DataComponentRegistry.ARMOR_PERKS.get());
    }

    static void stripArmorThreads(ItemStack source) {
        ArmorPerkHolder holder = source.get(DataComponentRegistry.ARMOR_PERKS.get());
        if (holder != null) source.set(DataComponentRegistry.ARMOR_PERKS.get(), holder.setPerks(List.of()));
    }

    private static void onItemAttributes(ItemAttributeModifierEvent event) {
        ItemStack armor = event.getItemStack();
        EquipmentSlot slot = armor.getItem() instanceof ArmorItem item
                && !ArcaneArmorCore.findArsArmor(armor).isEmpty() ? item.getEquipmentSlot() : null;
        if (slot == null && CoreEffectHandlers.level(armor, ArsNouveauModule.ALTERATIVE_FAMILY) <= 0) {
            return;
        }
        EquipmentSlotGroup group = slot == null ? EquipmentSlotGroup.ARMOR : EquipmentSlotGroup.bySlot(slot);
        ItemAttributeModifiers modifiers = ItemAttributeModifiers.EMPTY;
        for (PerkInstance instance : PerkUtil.getPerksFromItem(armor)) {
            modifiers = instance.getPerk().applyAttributeModifiers(
                    modifiers, armor, instance.getSlot().value(), group);
        }
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            event.addModifier(entry.attribute(), entry.modifier(), entry.slot());
        }
    }

    private static void syncThreadSlots(ItemStack armor, int alterativeLevel) {
        if (armor.isEmpty() || alterativeLevel <= 0) {
            return;
        }
        int threadSlots = Math.min(3, alterativeLevel);
        CompatReflection.setCustomInt(armor, "ars_nouveau", "thread_slots", threadSlots);

        if (PerkRegistry.getPerkProvider(armor.getItem()) == null) {
            PerkRegistry.registerPerkProvider(armor.getItem(), DEFAULT_THREAD_TIERS);
        }
        int targetTier = Math.max(0, threadSlots - 1);
        ArmorPerkHolder holder = armor.getOrDefault(DataComponentRegistry.ARMOR_PERKS.get(), new ArmorPerkHolder());
        if (holder.getTier() != targetTier || !armor.has(DataComponentRegistry.ARMOR_PERKS.get())) {
            armor.set(DataComponentRegistry.ARMOR_PERKS.get(), holder.setTier(targetTier));
        }
    }

    private static void updateManaBonuses(Player player, int coreLevel) {
        AttributeInstance maxMana = player.getAttribute(PerkAttributes.MAX_MANA);
        AttributeInstance manaRegen = player.getAttribute(PerkAttributes.MANA_REGEN_BONUS);
        if (coreLevel > 0) {
            double tier = Math.min(3, coreLevel);
            if (maxMana != null) {
                maxMana.addOrUpdateTransientModifier(new AttributeModifier(
                        MAX_MANA_MODIFIER,
                        30.0D * tier,
                        AttributeModifier.Operation.ADD_VALUE
                ));
            }
            if (manaRegen != null) {
                manaRegen.addOrUpdateTransientModifier(new AttributeModifier(
                        MANA_REGEN_MODIFIER,
                        tier,
                        AttributeModifier.Operation.ADD_VALUE
                ));
            }
        } else {
            if (maxMana != null) {
                maxMana.removeModifier(MAX_MANA_MODIFIER);
            }
            if (manaRegen != null) {
                manaRegen.removeModifier(MANA_REGEN_MODIFIER);
            }
        }
    }
}
