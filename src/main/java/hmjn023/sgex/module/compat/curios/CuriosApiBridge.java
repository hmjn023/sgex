package hmjn023.sgex.module.compat.curios;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.CuriosCapability;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.Map;
import hmjn023.sgex.util.CoreHelper;

/**
 * Direct Curios API integration isolated from core classes so Curios remains optional at runtime.
 */
final class CuriosApiBridge {
    private static final String HANDS_SLOT = "hands";

    private CuriosApiBridge() {
    }

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(CuriosApiBridge::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(
                CuriosCapability.ITEM,
                (stack, ignored) -> new ResonanceGauntletCurio(stack),
                CuriosModule.RESONANCE_GAUNTLET.get()
        );
    }

    static ItemStack findEquippedGauntlet(LivingEntity entity) {
        Optional<ICuriosItemHandler> inventory = CuriosApi.getCuriosInventory(entity);
        if (inventory.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Optional<ICurioStacksHandler> hands = inventory.get().getStacksHandler(HANDS_SLOT);
        if (hands.isPresent()) {
            IDynamicStackHandler stacks = hands.get().getStacks();
            for (int slot = 0; slot < stacks.getSlots(); slot++) {
                ItemStack stack = stacks.getStackInSlot(slot);
                if (stack.getItem() instanceof ResonanceGauntletItem) {
                    return stack;
                }
            }
        }
        return inventory.get()
                .findFirstCurio(stack -> stack.getItem() instanceof ResonanceGauntletItem)
                .map(SlotResult::stack)
                .orElse(ItemStack.EMPTY);
    }

    static Map<String, ItemStack> equippedGear(LivingEntity entity) {
        Map<String, ItemStack> result = new LinkedHashMap<>();
        CuriosApi.getCuriosInventory(entity).ifPresent(inventory -> inventory.getCurios().forEach((slotType, handler) -> {
            IDynamicStackHandler stacks = handler.getStacks();
            for (int slot = 0; slot < stacks.getSlots(); slot++) {
                ItemStack stack = stacks.getStackInSlot(slot);
                if (inventory.isSlotActive(slotType, slot) && CoreHelper.isSilentGearItem(stack)) {
                    String key = result.containsKey(slotType) ? slotType + "_" + (slot + 1) : slotType;
                    result.put(key, stack);
                }
            }
        }));
        return result;
    }

    private record ResonanceGauntletCurio(ItemStack stack) implements ICurio {
        @Override
        public ItemStack getStack() {
            return stack;
        }

        @Override
        public boolean canEquip(SlotContext slotContext) {
            if (!HANDS_SLOT.equals(slotContext.identifier())) {
                return false;
            }
            return CuriosApi.getCuriosInventory(slotContext.entity())
                    .map(inventory -> inventory.findFirstCurio(
                            existing -> existing.getItem() instanceof ResonanceGauntletItem
                    ).isEmpty())
                    .orElse(true);
        }

        @Override
        public boolean canEquipFromUse(SlotContext slotContext) {
            return false;
        }
    }
}
