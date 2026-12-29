package hmjn023.sgex.module.compat.irons;

import io.redspace.ironsspellbooks.api.events.SpellDamageEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.api.spells.SpellSlot;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import io.redspace.ironsspellbooks.item.SpellBook;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;
import net.silentchaos512.gear.util.TraitHelper;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Native 1.21.1 Iron's Spells 'n Spellbooks API integration.
 * Only loaded when {@code irons_spellbooks} is present.
 */
final class IronsSpellbookApiBridge {
    private IronsSpellbookApiBridge() {
    }

    static void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        neoForgeEventBus.addListener(IronsSpellbookApiBridge::onSpellDamage);
        neoForgeEventBus.addListener(IronsSpellbookApiBridge::onSpellJoin);
    }

    static Item createRevivalSpellbook(Item.Properties properties) {
        return new NativeRevivalSpellbookItem(properties);
    }

    static void copySpellContainer(ItemStack source, ItemStack target) {
        if (source == null || source.isEmpty() || target == null || target.isEmpty()) {
            return;
        }
        if (!ISpellContainer.isSpellContainer(source)) {
            return;
        }
        ISpellContainer container = ISpellContainer.get(source);
        if (container != null) {
            ISpellContainer.set(target, container);
        }
    }

    private static void onSpellDamage(SpellDamageEvent event) {
        if (!(event.getSpellDamageSource().getEntity() instanceof Player player)) {
            return;
        }
        ItemStack casterGear = spellWeapon(player, event.getSpellDamageSource());
        if (casterGear.isEmpty()) {
            return;
        }
        double attackDamage = CompatReflection.gearAttackDamage(casterGear);
        float combined = IronsSpellbookModule.combineOvercastingDamage(event.getAmount(), attackDamage, 0.0D);
        float finalDamage = CompatReflection.applyGearAttackTraits(player, casterGear, event.getEntity(), combined);
        event.setAmount(finalDamage);
    }

    // Hold the casting stack, including an empty source, across equipment changes in flight.
    private static final java.util.Map<Entity, ItemStack> CASTERS = new java.util.WeakHashMap<>();

    static boolean isSpell(DamageSource source) {
        return source instanceof SpellDamageSource;
    }

    static boolean isSpellProjectile(Entity entity) {
        return entity instanceof AbstractMagicProjectile;
    }

    private static void onSpellJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof AbstractMagicProjectile shot
                && shot.getOwner() instanceof Player player) {
            CASTERS.putIfAbsent(shot, event.loadedFromDisk() ? ItemStack.EMPTY : findOvercastingGear(player));
        }
    }

    static ItemStack spellWeapon(Player player, DamageSource source) {
        if (!(source instanceof SpellDamageSource)) return ItemStack.EMPTY;
        if (ModList.get().isLoaded("computercraft")
                && !hmjn023.sgex.module.compat.cctweaked.CCTweakedModule.isFeatureEnabled(player, "overcasting")) {
            return ItemStack.EMPTY;
        }
        var original = CASTERS.get(source.getDirectEntity());
        return original != null ? original : findOvercastingGear(player);
    }

    static ItemStack findOvercastingGear(Player player) {
        ItemStack equippedSpellbook = Utils.getPlayerSpellbookStack(player);
        if (equippedSpellbook != null && IronsSpellbookModule.isOvercastingHost(equippedSpellbook)) {
            return equippedSpellbook;
        }
        return ItemStack.EMPTY;
    }

    static List<String> getAllSpells(Player player) {
        return getAllSpells(findOvercastingGear(player));
    }

    static List<String> getAllSpells(ItemStack stack) {
        if (!IronsSpellbookModule.isOvercastingHost(stack) || !ISpellContainer.isSpellContainer(stack)) {
            return List.of();
        }
        return Arrays.stream(ISpellContainer.get(stack).getAllSpells())
                .filter(Objects::nonNull)
                .map(SpellSlot::getSpell)
                .filter(Objects::nonNull)
                .map(AbstractSpell::getSpellName)
                .filter(Objects::nonNull)
                .toList();
    }

    static float getMana(Player player) {
        return MagicData.getPlayerMagicData(player).getMana();
    }

    private static SpellData getSpell(ItemStack stack, int page) {
        if (!IronsSpellbookModule.isOvercastingHost(stack) || !ISpellContainer.isSpellContainer(stack)) {
            return null;
        }
        ISpellContainer container = ISpellContainer.get(stack);
        int index = page - 1;
        if (index < 0 || index >= container.getMaxSpellCount()) {
            return null;
        }
        SpellData spell = container.getSpellAtIndex(index);
        return spell == null || spell.equals(SpellData.EMPTY) ? null : spell;
    }

    static String getSpellName(Player player, int page) {
        return getSpellName(findOvercastingGear(player), page);
    }

    static String getSpellName(ItemStack stack, int page) {
        SpellData spell = getSpell(stack, page);
        return spell == null ? "" : spell.getSpell().getSpellName();
    }

    static float getSpellCooldown(Player player, int page) {
        return getSpellCooldown(player, findOvercastingGear(player), page);
    }

    static float getSpellCooldown(Player player, ItemStack stack, int page) {
        SpellData spell = getSpell(stack, page);
        return spell == null ? 0.0F
                : MagicData.getPlayerMagicData(player).getPlayerCooldowns().getCooldownPercent(spell.getSpell());
    }

    static boolean castSpell(Player player, int page) {
        return castSpell(player, findOvercastingGear(player), page);
    }

    static boolean canCastSpell(Player player, ItemStack stack, int page) {
        return player instanceof net.minecraft.server.level.ServerPlayer && getSpell(stack, page) != null;
    }

    static boolean castSpell(Player player, ItemStack stack, int page) {
        if (!canCastSpell(player, stack, page)) {
            return false;
        }
        SpellData spell = getSpell(stack, page);
        String equipmentSlot = null;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (player.getItemBySlot(slot) == stack) {
                equipmentSlot = slot.getName();
                break;
            }
        }
        if (equipmentSlot == null && ModList.get().isLoaded("curios")) {
            equipmentSlot = CuriosApi.getCuriosInventory(player)
                    .flatMap(handler -> handler.findFirstCurio(candidate -> candidate == stack))
                    .map(result -> result.slotContext().identifier())
                    .orElse(null);
        }
        spell.getSpell().attemptInitiateCast(stack, page - 1, player.level(), player,
                CastSource.SPELLBOOK, true, equipmentSlot);
        return true;
    }

    private static final class NativeRevivalSpellbookItem extends SpellBook implements GearItem {
        private NativeRevivalSpellbookItem(Properties properties) {
            super(RevivalSpellbookItem.MAX_SPELL_SLOTS, properties.stacksTo(1));
        }

        @Override
        public GearType getGearType() {
            return GearTypes.SWORD.get();
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            TraitHelper.getTraits(stack).stream()
                    .filter(trait -> trait.getTraitId().equals(IronsSpellbookModule.OVERCASTING_TRAIT) && trait.isValid())
                    .findFirst()
                    .ifPresent(trait -> trait.addInformation(tooltip, flag));
        }

        @Override
        public void onCraftedBy(ItemStack stack, Level level, Player player) {
            super.onCraftedBy(stack, level, player);
            initializeSpellContainer(stack);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
            super.inventoryTick(stack, level, entity, slotId, isSelected);
            if (!level.isClientSide() && !ISpellContainer.isSpellContainer(stack)) {
                initializeSpellContainer(stack);
            }
        }
    }
}
