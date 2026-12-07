package hmjn023.sgex.module.compat.projecte;

import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.api.capabilities.item.IExtraFunction;
import moze_intel.projecte.api.capabilities.item.IItemCharge;
import moze_intel.projecte.api.capabilities.item.IModeChanger;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;

/**
 * Direct ProjectE 1.21.1 API integration isolated from core classes so ProjectE remains optional at runtime.
 */
final class ProjectEApiBridge {
    private static final String MODE_KEY = "mode_active";
    private static final String CHARGE_KEY = "charge_level";
    private static final String NIGHT_VISION_KEY = "night_vision";
    private static final String STEP_ASSIST_KEY = "step_assist";

    private ProjectEApiBridge() {
    }

    static void register(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        modEventBus.addListener(ProjectEApiBridge::registerCapabilities);
        neoForgeEventBus.addListener(ProjectEApiBridge::onEntityInvulnerabilityCheck);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        registerArmorCapabilities(event, ProjectEModule.SINGULAR_GEM_HELMET.get(), EquipmentSlot.HEAD);
        registerArmorCapabilities(event, ProjectEModule.SINGULAR_GEM_CHESTPLATE.get(), EquipmentSlot.CHEST);
        registerArmorCapabilities(event, ProjectEModule.SINGULAR_GEM_LEGGINGS.get(), EquipmentSlot.LEGS);
        registerArmorCapabilities(event, ProjectEModule.SINGULAR_GEM_BOOTS.get(), EquipmentSlot.FEET);
    }

    private static void registerArmorCapabilities(
            RegisterCapabilitiesEvent event,
            net.minecraft.world.item.Item item,
            EquipmentSlot slot
    ) {
        event.registerItem(
                PECapabilities.EXTRA_FUNCTION_ITEM_CAPABILITY,
                (stack, ignored) -> new SingularGemExtraFunction(slot),
                item
        );
        event.registerItem(
                PECapabilities.MODE_CHANGER_ITEM_CAPABILITY,
                (stack, ignored) -> new SingularGemModeChanger(slot),
                item
        );
        event.registerItem(
                PECapabilities.CHARGE_ITEM_CAPABILITY,
                (stack, ignored) -> new SingularGemCharge(),
                item
        );
    }

    private static void onEntityInvulnerabilityCheck(EntityInvulnerabilityCheckEvent event) {
        if (event.getEntity() instanceof Player player
                && event.getSource().is(DamageTypeTags.IS_FIRE)
                && ProjectEModule.hasActiveAbility(player, EquipmentSlot.CHEST)) {
            event.setInvulnerable(true);
        }
    }

    private record SingularGemExtraFunction(EquipmentSlot slot) implements IExtraFunction {
        @Override
        public boolean doExtraFunction(Player player, ItemStack stack, InteractionHand hand) {
            if (player.level().isClientSide()) {
                return true;
            }
            switch (slot) {
                case HEAD -> {
                    boolean next = !CompatData.isToggleEnabled(stack, NIGHT_VISION_KEY, true);
                    CompatData.setToggleEnabled(stack, NIGHT_VISION_KEY, next);
                    player.displayClientMessage(
                            Component.literal("Singular Gem Night Vision: " + (next ? "ON" : "OFF")),
                            true
                    );
                    return true;
                }
                case CHEST -> {
                    for (LivingEntity target : player.level().getEntitiesOfClass(
                            LivingEntity.class,
                            player.getBoundingBox().inflate(5.0D),
                            e -> e != player && e.isAlive()
                    )) {
                        target.igniteForSeconds(4);
                        target.hurt(player.damageSources().playerAttack(player), 4.0F);
                    }
                    return true;
                }
                case LEGS -> {
                    for (LivingEntity target : player.level().getEntitiesOfClass(
                            LivingEntity.class,
                            player.getBoundingBox().inflate(5.0D),
                            e -> e != player && e.isAlive()
                    )) {
                        Vec3 away = target.position().subtract(player.position());
                        if (away.lengthSqr() > 0.001D) {
                            Vec3 dir = away.normalize().scale(1.1D);
                            target.push(dir.x, 0.4D, dir.z);
                        }
                    }
                    return true;
                }
                case FEET -> {
                    boolean next = !CompatData.isToggleEnabled(stack, STEP_ASSIST_KEY, true);
                    CompatData.setToggleEnabled(stack, STEP_ASSIST_KEY, next);
                    player.displayClientMessage(
                            Component.literal("Singular Gem Step Assist: " + (next ? "ON" : "OFF")),
                            true
                    );
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }
    }

    private record SingularGemModeChanger(EquipmentSlot slot) implements IModeChanger<Boolean> {
        @Override
        public Boolean getMode(ItemStack stack) {
            return CompatData.isToggleEnabled(stack, MODE_KEY, true);
        }

        @Override
        public boolean changeMode(Player player, ItemStack stack, InteractionHand hand) {
            boolean next = !getMode(stack);
            CompatData.setToggleEnabled(stack, MODE_KEY, next);
            if (!player.level().isClientSide()) {
                String ability = ProjectEModule.abilityFor(slot);
                player.displayClientMessage(
                        Component.literal("Singular Gem (" + ability + "): " + (next ? "Active" : "Standby")),
                        true
                );
            }
            return true;
        }
    }

    private static final class SingularGemCharge implements IItemCharge {
        private static final int MAX_CHARGES = 3;

        @Override
        public int getNumCharges(ItemStack stack) {
            return MAX_CHARGES;
        }

        @Override
        public int getCharge(ItemStack stack) {
            return hmjn023.sgex.module.compat.irons.CompatReflection.getCustomInt(stack, "projecte", CHARGE_KEY, 0);
        }

        @Override
        public boolean changeCharge(Player player, ItemStack stack, InteractionHand hand) {
            int current = getCharge(stack);
            int next = player.isShiftKeyDown()
                    ? Math.max(0, current - 1)
                    : Math.min(MAX_CHARGES, current + 1);
            if (next == current) {
                return false;
            }
            hmjn023.sgex.module.compat.irons.CompatReflection.setCustomInt(stack, "projecte", CHARGE_KEY, next);
            return true;
        }
    }
}
