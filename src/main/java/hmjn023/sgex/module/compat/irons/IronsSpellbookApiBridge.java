package hmjn023.sgex.module.compat.irons;

import io.redspace.ironsspellbooks.api.events.SpellDamageEvent;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/**
 * Native 1.21.1 Iron's Spells 'n Spellbooks API integration.
 * Only loaded when {@code irons_spellbooks} is present.
 */
final class IronsSpellbookApiBridge {
    private IronsSpellbookApiBridge() {
    }

    static void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        neoForgeEventBus.addListener(IronsSpellbookApiBridge::onSpellDamage);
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
        ItemStack casterGear = findOvercastingGear(player);
        if (casterGear.isEmpty()) {
            return;
        }
        double attackDamage = CompatReflection.gearAttackDamage(casterGear);
        double magicDamage = CompatReflection.gearMagicDamage(casterGear);
        float combined = IronsSpellbookModule.combineOvercastingDamage(event.getAmount(), attackDamage, magicDamage);
        float finalDamage = CompatReflection.applyGearAttack(player, casterGear, event.getEntity(), combined, false);
        event.setAmount(finalDamage);
    }

    private static ItemStack findOvercastingGear(Player player) {
        ItemStack mainHand = player.getMainHandItem();
        if (IronsSpellbookModule.isOvercastingHost(mainHand)) {
            return mainHand;
        }
        ItemStack offHand = player.getOffhandItem();
        if (IronsSpellbookModule.isOvercastingHost(offHand)) {
            return offHand;
        }
        ItemStack equippedSpellbook = Utils.getPlayerSpellbookStack(player);
        if (equippedSpellbook != null && IronsSpellbookModule.isOvercastingHost(equippedSpellbook)) {
            return equippedSpellbook;
        }
        return findCurioOvercastingHost(player);
    }

    private static ItemStack findCurioOvercastingHost(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity)
                .flatMap(handler -> handler.findFirstCurio(IronsSpellbookModule::isOvercastingHost))
                .map(SlotResult::stack)
                .orElse(ItemStack.EMPTY);
    }

    private static final class NativeRevivalSpellbookItem extends SpellBook implements GearItem {
        private NativeRevivalSpellbookItem(Properties properties) {
            super(RevivalSpellbookItem.MAX_SPELL_SLOTS, properties.stacksTo(1));
        }

        @Override
        public GearType getGearType() {
            return GearTypes.WEAPON.get();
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
