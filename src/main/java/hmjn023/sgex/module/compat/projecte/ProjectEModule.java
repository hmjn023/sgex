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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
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

/** ProjectE slot/ability mapping and runtime effects for Singular Gem armor and ability cores. */
public final class ProjectEModule implements SGEXModule {
    private static final ResourceLocation GRAVITY_SPEED_ID = id("gravity_speed");
    private static final ResourceLocation HURRICANE_SPEED_ID = id("hurricane_speed");
    private static final ResourceLocation HURRICANE_STEP_ID = id("hurricane_step");
    private static final Set<UUID> FLIGHT_GRANTED_PLAYERS = ConcurrentHashMap.newKeySet();

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> SINGULAR_GEM_HELMET =
            armor("singular_gem_helmet", ArmorItem.Type.HELMET);
    public static final DeferredHolder<Item, Item> SINGULAR_GEM_CHESTPLATE =
            armor("singular_gem_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredHolder<Item, Item> SINGULAR_GEM_LEGGINGS =
            armor("singular_gem_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredHolder<Item, Item> SINGULAR_GEM_BOOTS =
            armor("singular_gem_boots", ArmorItem.Type.BOOTS);
    public static final DeferredHolder<Item, Item> SINGULAR_GEM_BLUEPRINT =
            ITEMS.register("singular_gem_blueprint", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> CATALYST_GEM_HEAD = catalyst("catalyst_gem_head");
    public static final DeferredHolder<Item, Item> CATALYST_GEM_CHEST = catalyst("catalyst_gem_chest");
    public static final DeferredHolder<Item, Item> CATALYST_GEM_LEGS = catalyst("catalyst_gem_legs");
    public static final DeferredHolder<Item, Item> CATALYST_GEM_FEET = catalyst("catalyst_gem_feet");
    public static final DeferredHolder<Item, Item> ABYSSAL_CORE = abilityCore("abyssal_core", "abyssal", Slot.HEAD);
    public static final DeferredHolder<Item, Item> INFERNAL_CORE = abilityCore("infernal_core", "infernal", Slot.CHEST);
    public static final DeferredHolder<Item, Item> GRAVITY_CORE = abilityCore("gravity_core", "gravity", Slot.LEGS);
    public static final DeferredHolder<Item, Item> HURRICANE_CORE =
            abilityCore("hurricane_core", "hurricane", Slot.FEET);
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
        if (ModList.get().isLoaded("projecte")) {
            ProjectEApiBridge.register(modEventBus, neoForgeEventBus);
        }
    }

    public static String abilityFor(EquipmentSlot slot) {
        return ARMOR_ABILITIES.get(slot);
    }

    public static boolean hasRebuiltAbility(ItemStack stack, EquipmentSlot slot) {
        String ability = abilityFor(slot);
        return ability != null && (stack.getItem() instanceof SingularGemArmorItem || CompatData.hasAbility(stack, ability));
    }

    public static void markAbility(ItemStack stack, EquipmentSlot slot) {
        String ability = abilityFor(slot);
        if (ability != null) {
            CompatData.setAbility(stack, ability);
        }
    }

    static boolean hasActiveAbility(Player player, EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        if (stack.isEmpty() || !CompatData.isToggleEnabled(stack, "mode_active", true)) {
            return false;
        }
        String ability = abilityFor(slot);
        if (ability == null) {
            return false;
        }
        return stack.getItem() instanceof SingularGemArmorItem
                || CoreHelper.hasCore(stack, id(ability))
                || CompatData.hasAbility(stack, ability);
    }

    private static DeferredHolder<Item, Item> armor(String id, ArmorItem.Type type) {
        java.util.function.Supplier<GearType> gearTypeSupplier = switch (type) {
            case HELMET -> GearTypes.HELMET::get;
            case CHESTPLATE -> GearTypes.CHESTPLATE::get;
            case LEGGINGS -> GearTypes.LEGGINGS::get;
            case BOOTS -> GearTypes.BOOTS::get;
            default -> GearTypes.ARMOR::get;
        };
        return ITEMS.register(id, () -> new SingularGemArmorItem(
                ArmorMaterials.NETHERITE,
                type,
                gearTypeSupplier,
                new Item.Properties().stacksTo(1)
        ));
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
        if (event.getSource().is(DamageTypes.FALL)
                && (hasActiveAbility(player, EquipmentSlot.LEGS) || hasActiveAbility(player, EquipmentSlot.FEET))) {
            event.setNewDamage(0.0F);
            return;
        }
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && hasActiveAbility(player, EquipmentSlot.CHEST)) {
            event.setNewDamage(0.0F);
            return;
        }
        int equippedAbilities = 0;
        for (EquipmentSlot slot : ARMOR_ABILITIES.keySet()) {
            if (hasActiveAbility(player, slot)) {
                equippedAbilities++;
            }
        }
        if (equippedAbilities > 0) {
            event.setNewDamage(event.getNewDamage() * (1.0F - Math.min(0.4F, equippedAbilities * 0.1F)));
        }
    }

    private static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (hasActiveAbility(player, EquipmentSlot.LEGS) || hasActiveAbility(player, EquipmentSlot.FEET)) {
            if (hasActiveAbility(player, EquipmentSlot.LEGS) && player.isShiftKeyDown() && event.getDistance() > 3.0F) {
                float shockwaveDamage = Math.min(20.0F, event.getDistance() * 1.5F);
                for (LivingEntity target : player.level().getEntitiesOfClass(
                        LivingEntity.class,
                        player.getBoundingBox().inflate(4.0D),
                        e -> e != player && e.isAlive()
                )) {
                    target.hurt(player.damageSources().playerAttack(player), shockwaveDamage);
                }
            }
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
            player.setAirSupply(player.getMaxAirSupply());
            if (CompatData.isToggleEnabled(player.getItemBySlot(EquipmentSlot.HEAD), "night_vision", true)) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false, false));
            }
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 240, 0, true, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, true, false, false));
            if (player.tickCount % 20 == 0 && player.getHealth() < player.getMaxHealth()) {
                player.heal(1.0F);
            }
        }

        if (infernal) {
            if (player.isOnFire()) {
                player.clearFire();
            }
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0, true, false, false));
            if (player.isInLava()) {
                Vec3 motion = player.getDeltaMovement();
                if (motion.y < 0.12D) {
                    player.setDeltaMovement(motion.x, 0.12D, motion.z);
                }
            }
            if (player.tickCount % 20 == 0 && player.getFoodData().needsFood()) {
                player.getFoodData().eat(1, 0.5F);
            }
        }

        updateAttribute(player.getAttribute(Attributes.MOVEMENT_SPEED), GRAVITY_SPEED_ID,
                gravity ? 0.35D : 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (gravity) {
            if (player.isShiftKeyDown() && player.onGround()) {
                for (LivingEntity target : player.level().getEntitiesOfClass(
                        LivingEntity.class,
                        player.getBoundingBox().inflate(4.0D),
                        e -> e != player && e.isAlive()
                )) {
                    Vec3 push = target.position().subtract(player.position());
                    if (push.lengthSqr() > 0.001D) {
                        Vec3 dir = push.normalize().scale(0.6D);
                        target.push(dir.x, 0.25D, dir.z);
                    }
                }
            } else if (player.isShiftKeyDown() && !player.onGround() && !player.getAbilities().flying) {
                Vec3 motion = player.getDeltaMovement();
                if (motion.y > -1.2D) {
                    player.setDeltaMovement(motion.x, motion.y - 0.15D, motion.z);
                }
            }
        }

        boolean stepAssist = hurricane
                && CompatData.isToggleEnabled(player.getItemBySlot(EquipmentSlot.FEET), "step_assist", true);
        updateAttribute(player.getAttribute(Attributes.MOVEMENT_SPEED), HURRICANE_SPEED_ID,
                hurricane ? 0.4D : 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        updateAttribute(player.getAttribute(Attributes.STEP_HEIGHT), HURRICANE_STEP_ID,
                stepAssist ? 0.6D : 0.0D, AttributeModifier.Operation.ADD_VALUE);
        if (hurricane) {
            for (Projectile projectile : player.level().getEntitiesOfClass(
                    Projectile.class,
                    player.getBoundingBox().inflate(2.5D),
                    p -> p.isAlive() && p.getOwner() != player
            )) {
                Vec3 away = projectile.position().subtract(player.position());
                if (away.lengthSqr() > 0.001D) {
                    projectile.setDeltaMovement(away.normalize().scale(0.8D));
                }
            }
        }

        if (!player.isCreative() && !player.isSpectator()) {
            UUID playerId = player.getUUID();
            if (hurricane) {
                if (!player.getAbilities().mayfly) {
                    player.getAbilities().mayfly = true;
                    player.onUpdateAbilities();
                    FLIGHT_GRANTED_PLAYERS.add(playerId);
                }
            } else if (FLIGHT_GRANTED_PLAYERS.remove(playerId)) {
                if (player.getAbilities().mayfly || player.getAbilities().flying) {
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
            }
        }
    }

    private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        FLIGHT_GRANTED_PLAYERS.remove(event.getEntity().getUUID());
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
