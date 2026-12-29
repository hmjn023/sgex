package hmjn023.sgex.module.compat.projecte;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** ProjectE slot/ability mapping and runtime effects for installed ability cores. */
public final class ProjectEModule implements SGEXModule {
    private static final ResourceLocation HURRICANE_SPEED_ID = id("hurricane_speed");
    private static final ResourceLocation HURRICANE_STEP_ID = id("hurricane_step");
    private static final Map<UUID, Long> LAST_JUMPS = new ConcurrentHashMap<>();

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> CATALYST_GEM_HEAD = catalyst("catalyst_gem_head");
    public static final DeferredHolder<Item, Item> CATALYST_GEM_CHEST = catalyst("catalyst_gem_chest");
    public static final DeferredHolder<Item, Item> CATALYST_GEM_LEGS = catalyst("catalyst_gem_legs");
    public static final DeferredHolder<Item, Item> CATALYST_GEM_FEET = catalyst("catalyst_gem_feet");
    public static final DeferredHolder<Item, Item> ABYSSAL_CORE = abilityCore("abyssal_core", "abyssal", Slot.HEAD);
    public static final DeferredHolder<Item, Item> INFERNAL_CORE = abilityCore("infernal_core", "infernal", Slot.CHEST);
    public static final DeferredHolder<Item, Item> GRAVITY_CORE = abilityCore("gravity_core", "gravity", Slot.LEGS);
    public static final DeferredHolder<Item, Item> HURRICANE_CORE =
            abilityCore("hurricane_core", "hurricane", Slot.FEET);
    public static final DeferredHolder<Item, Item> DARK_CLUSTER_CORE =
            ITEMS.register("dark_cluster_core", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> RED_CLUSTER_CORE =
            ITEMS.register("red_cluster_core", () -> new Item(new Item.Properties()));
    public static final SGEXModuleRegistry.ModuleSpec SPEC = new SGEXModuleRegistry.ModuleSpec(
            "projecte", Set.of("projecte"), null, ProjectEModule.class.getName()
    );
    private static final Map<EquipmentSlot, String> ARMOR_ABILITIES = Map.of(
            EquipmentSlot.HEAD, "abyssal",
            EquipmentSlot.CHEST, "infernal",
            EquipmentSlot.LEGS, "gravity",
            EquipmentSlot.FEET, "hurricane"
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        ITEMS.register(modEventBus);
        neoForgeEventBus.addListener(ProjectEModule::onGemArmorDamage);
        neoForgeEventBus.addListener(ProjectEModule::onLivingFall);
        neoForgeEventBus.addListener(ProjectEModule::onPlayerTick);
        neoForgeEventBus.addListener(ProjectEModule::onPlayerLoggedOut);
        neoForgeEventBus.addListener(ProjectEModule::onPlayerJump);
        if (ModList.get().isLoaded("projecte")) {
            ProjectEApiBridge.register(modEventBus, neoForgeEventBus);
        }
    }

    @Override
    public void initializeClient(IEventBus modEventBus) {
        try {
            Class<?> hooks = Class.forName("hmjn023.sgex.module.compat.projecte.ProjectEClientHooks");
            hooks.getMethod("register").invoke(null);
        } catch (ReflectiveOperationException | LinkageError exception) {
            throw new IllegalStateException("Could not initialize ProjectE client hooks", exception);
        }
    }

    public static String abilityFor(EquipmentSlot slot) {
        return ARMOR_ABILITIES.get(slot);
    }

    public static boolean hasRebuiltAbility(ItemStack stack, EquipmentSlot slot) {
        String ability = abilityFor(slot);
        return ability != null && CoreHelper.hasCore(stack, id(ability));
    }

    public static boolean hasActiveAbility(Player player, EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        if (stack.isEmpty() || !CompatData.isToggleEnabled(stack, "mode_active", true)) {
            return false;
        }
        String ability = abilityFor(slot);
        if (ability == null) {
            return false;
        }
        if (ModList.get().isLoaded("computercraft")
                && !hmjn023.sgex.module.compat.cctweaked.CCTweakedModule.isFeatureEnabled(player, ability)) {
            return false;
        }
        return CoreHelper.hasCore(stack, id(ability));
    }

    /** Called for ProjectE's dedicated helmet/boots keys, including cores on ordinary gear. */
    public static boolean toggleArmorFunction(Player player, EquipmentSlot slot) {
        if ((slot != EquipmentSlot.HEAD && slot != EquipmentSlot.FEET) || !hasActiveAbility(player, slot)) {
            return false;
        }
        ItemStack stack = player.getItemBySlot(slot);
        String key = slot == EquipmentSlot.HEAD ? "night_vision" : "step_assist";
        boolean next = !CompatData.isToggleEnabled(stack, key, false);
        CompatData.setToggleEnabled(stack, key, next);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                (slot == EquipmentSlot.HEAD ? "Night Vision: " : "Step Assist: ") + (next ? "ON" : "OFF")), true);
        return true;
    }

    public static boolean isNightVisionEnabled(ItemStack helmet) {
        return CompatData.isToggleEnabled(helmet, "night_vision", false);
    }

    public static void setNightVisionEnabled(ItemStack helmet, boolean enabled) {
        CompatData.setToggleEnabled(helmet, "night_vision", enabled);
    }

    public static boolean isStepAssistEnabled(ItemStack boots) {
        return CompatData.isToggleEnabled(boots, "step_assist", false);
    }

    public static void setStepAssistEnabled(ItemStack boots, boolean enabled) {
        CompatData.setToggleEnabled(boots, "step_assist", enabled);
    }

    private static DeferredHolder<Item, Item> catalyst(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1)));
    }

    private static DeferredHolder<Item, Item> abilityCore(String id, String family, Slot slot) {
        return ITEMS.register(id, () -> new ProjectEAbilityCore(new Item.Properties(), family, slot));
    }

    private static void onGemArmorDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        for (EquipmentSlot slot : ARMOR_ABILITIES.keySet()) {
            if (hasActiveAbility(player, slot)) {
                // The old modifiers share one attribute UUID: multiple pieces do not stack.
                event.setNewDamage(event.getNewDamage() * 0.8F);
                break;
            }
        }
    }

    private static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (hasActiveAbility(player, EquipmentSlot.FEET)) {
            event.setDistance(0.0F);
            event.setCanceled(true);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }

        boolean abyssal = hasActiveAbility(player, EquipmentSlot.HEAD);
        boolean infernal = hasActiveAbility(player, EquipmentSlot.CHEST);
        boolean gravity = hasActiveAbility(player, EquipmentSlot.LEGS);
        boolean hurricane = hasActiveAbility(player, EquipmentSlot.FEET);

        if (abyssal) {
            if (CompatData.isToggleEnabled(player.getItemBySlot(EquipmentSlot.HEAD), "night_vision", false)) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 220, 0, true, false, false));
            } else {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
            ProjectEApiBridge.heal(player);
        }

        if (infernal) {
            ProjectEApiBridge.feed(player);
        }

        if (gravity && player.isShiftKeyDown()) {
            ProjectEApiBridge.repel(player);
            if (player.getDeltaMovement().y < -0.08D) {
                for (LivingEntity target : player.level().getEntitiesOfClass(
                        LivingEntity.class, player.getBoundingBox().move(player.getDeltaMovement()).inflate(2.0D),
                        entity -> entity != player && entity.isPickable())) {
                    target.hurt(player.damageSources().playerAttack(player), (float) -player.getDeltaMovement().y * 6F);
                }
            }
        }

        boolean stepAssist = hurricane
                && CompatData.isToggleEnabled(player.getItemBySlot(EquipmentSlot.FEET), "step_assist", false);
        updateAttribute(player.getAttribute(Attributes.MOVEMENT_SPEED), HURRICANE_SPEED_ID,
                stepAssist ? 1.0D : 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        updateAttribute(player.getAttribute(Attributes.STEP_HEIGHT), HURRICANE_STEP_ID,
                stepAssist ? 0.4D : 0.0D, AttributeModifier.Operation.ADD_VALUE);
        if (hurricane) {
            player.fallDistance = 0;
        }
    }

    private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_JUMPS.remove(event.getEntity().getUUID());
    }

    private static void onPlayerJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player) {
            LAST_JUMPS.put(player.getUUID(), player.level().getGameTime());
        }
    }

    static boolean jumpedRecently(Player player) {
        return player.level().getGameTime() - LAST_JUMPS.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2) < 5;
    }

    private static void updateAttribute(
            AttributeInstance instance,
            ResourceLocation modifierId,
            double value,
            AttributeModifier.Operation operation
    ) {
        if (instance == null) {
            return;
        }
        if (value > 0.0D) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(modifierId, value, operation));
        } else {
            instance.removeModifier(modifierId);
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("sgex", path);
    }

    private enum Slot {
        HEAD,
        CHEST,
        LEGS,
        FEET;

        private boolean accepts(ItemStack stack) {
            if (!CoreHelper.isSilentGearItem(stack)) {
                return false;
            }
            GearType type = ((GearItem) stack.getItem()).getGearType();
            return switch (this) {
                case HEAD -> type.matches(GearTypes.HELMET.get());
                case CHEST -> type.matches(GearTypes.CHESTPLATE.get());
                case LEGS -> type.matches(GearTypes.LEGGINGS.get());
                case FEET -> type.matches(GearTypes.BOOTS.get());
            };
        }
    }

    private static final class ProjectEAbilityCore extends Item {
        private final String family;
        private final Slot slot;

        private ProjectEAbilityCore(Properties properties, String family, Slot slot) {
            super(properties.stacksTo(1));
            this.family = family;
            this.slot = slot;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack coreStack = player.getItemInHand(hand);
            ItemStack gearStack = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                    ? InteractionHand.OFF_HAND
                    : InteractionHand.MAIN_HAND);
            if (!slot.accepts(gearStack)) {
                return InteractionResultHolder.pass(coreStack);
            }
            if (level.isClientSide) {
                return InteractionResultHolder.success(coreStack);
            }
            ResourceLocation familyId = id(family);
            CoreAttachment attachment = new CoreAttachment(
                    BuiltInRegistries.ITEM.getKey(this), familyId, 1, true, true, false,
                    coreStack.getComponentsPatch()
            );
            InstalledCores installed = CoreHelper.getInstalledCores(gearStack)
                    .with(attachment, CoreInstallMode.PROGRESSION)
                    .orElse(null);
            if (installed == null) {
                return InteractionResultHolder.fail(coreStack);
            }
            gearStack.set(SGEXDataComponents.CORES.get(), installed);
            coreStack.shrink(1);
            player.getCooldowns().addCooldown(this, 5);
            return InteractionResultHolder.sidedSuccess(coreStack, false);
        }
    }
}
