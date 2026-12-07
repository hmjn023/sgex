package hmjn023.sgex.module.compat.psi;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.Set;

/** Item-stack data bridge and runtime auto-casting for Psi CAD sockets and Exosuit Sensor state. */
public final class PsiModule implements SGEXModule {
    private static final ResourceLocation PSIONIZING_FAMILY = id("psionizing_radiation");
    private static final ResourceLocation SENSOR_FAMILY = id("sensor");
    private static final ResourceLocation CAD_SOCKET_BASIC =
            ResourceLocation.fromNamespaceAndPath("psi", "cad_socket_basic");

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> PSIONIZING_RADIATION_CORE = ITEMS.register(
            "psionizing_radiation_core",
            () -> new PsiCoreItem(new Item.Properties(), "psionizing_radiation", false)
    );
    public static final DeferredHolder<Item, Item> SENSOR_CORE = ITEMS.register(
            "sensor_core", () -> new PsiCoreItem(new Item.Properties(), "sensor", true)
    );
    public static final SGEXModuleRegistry.ModuleSpec SPEC = new SGEXModuleRegistry.ModuleSpec(
            "psi", Set.of("psi"), null, PsiModule.class.getName()
    );
    private static final int MAX_EXTRA_SOCKETS = 5;

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        ITEMS.register(modEventBus);
        neoForgeEventBus.addListener(PsiModule::onAttackEntity);
        neoForgeEventBus.addListener(PsiModule::onBlockBreak);
        neoForgeEventBus.addListener(PsiModule::onLivingDamagePost);
        neoForgeEventBus.addListener(PsiModule::onLivingJump);
        neoForgeEventBus.addListener(PsiModule::onPlayerTick);
        neoForgeEventBus.addListener(PsiModule::onAnvilUpdate);
        if (ModList.get().isLoaded("psi")) {
            PsiApiBridge.register(modEventBus, neoForgeEventBus);
        }
    }

    public static int socketCount(ItemStack stack) {
        if (!hasPsiCore(stack)) {
            return 0;
        }
        return Math.clamp(CompatReflection.getCustomInt(stack, "psi", "sockets", 1), 1, MAX_EXTRA_SOCKETS + 1);
    }

    public static boolean addSocket(ItemStack stack) {
        int sockets = socketCount(stack);
        if (!hasPsiCore(stack) || sockets >= MAX_EXTRA_SOCKETS + 1) {
            return false;
        }
        CompatReflection.setCustomInt(stack, "psi", "sockets", sockets + 1);
        return true;
    }

    public static boolean hasSensor(ItemStack stack) {
        return CoreHelper.hasCore(stack, SENSOR_FAMILY)
                || CompatReflection.getCustomBoolean(stack, "psi", "sensor", false);
    }

    public static void installSensor(ItemStack stack) {
        if (CoreHelper.isSilentGearItem(stack)) {
            CompatReflection.setCustomBoolean(stack, "psi", "sensor", true);
        }
    }

    private static boolean hasPsiCore(ItemStack stack) {
        return CoreHelper.hasCore(stack, PSIONIZING_FAMILY);
    }

    private static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack tool = player.getMainHandItem();
        if (hasPsiCore(tool) && ModList.get().isLoaded("psi")) {
            LivingEntity target = event.getTarget() instanceof LivingEntity living ? living : null;
            PsiApiBridge.castOnAttack(player, tool, target);
        }
    }

    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (player == null || player.level().isClientSide()) {
            return;
        }
        ItemStack tool = player.getMainHandItem();
        if (hasPsiCore(tool) && ModList.get().isLoaded("psi")) {
            PsiApiBridge.castOnBlockBreak(player, tool, event.getPos());
        }
    }

    private static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (hasPsiCore(chest) && ModList.get().isLoaded("psi")) {
            LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity living ? living : null;
            PsiApiBridge.castOnDamage(player, chest, attacker, event.getNewDamage());
        }
    }

    private static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (hasPsiCore(boots) && ModList.get().isLoaded("psi")) {
            PsiApiBridge.castOnJump(player, boots);
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        if (player.tickCount % 20 == 0) {
            ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
            if (hasPsiCore(legs) && ModList.get().isLoaded("psi")) {
                PsiApiBridge.castOnTick(player, legs);
            }
        }
        if (player.tickCount % 10 == 0) {
            ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
            if (hasPsiCore(head) && hasSensor(head) && ModList.get().isLoaded("psi")) {
                String sensorEvent = resolveSensorEvent(player);
                if (sensorEvent != null) {
                    PsiApiBridge.castOnSensor(player, head, sensorEvent);
                }
            }
        }
    }

    private static String resolveSensorEvent(Player player) {
        if (player.isUnderWater()) {
            return "psi.event.underwater";
        }
        if (player.isOnFire()) {
            return "psi.event.on_fire";
        }
        if (player.getHealth() < player.getMaxHealth() * 0.5F) {
            return "psi.event.low_hp";
        }
        boolean nearbyMonster = !player.level().getEntitiesOfClass(
                Monster.class,
                player.getBoundingBox().inflate(6.0D),
                LivingEntity::isAlive
        ).isEmpty();
        return nearbyMonster ? "psi.event.sensor" : null;
    }

    private static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!hasPsiCore(left) || right.isEmpty()) {
            return;
        }
        if (CompatReflection.itemId(right).filter(CAD_SOCKET_BASIC::equals).isPresent()) {
            if (socketCount(left) < MAX_EXTRA_SOCKETS + 1) {
                ItemStack output = left.copy();
                if (addSocket(output)) {
                    event.setOutput(output);
                    event.setCost(2);
                    event.setMaterialCost(1);
                }
            }
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("sgex", path);
    }

    private static final class PsiCoreItem extends Item {
        private final String family;
        private final boolean helmetOnly;

        private PsiCoreItem(Properties properties, String family, boolean helmetOnly) {
            super(properties.stacksTo(1));
            this.family = family;
            this.helmetOnly = helmetOnly;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack coreStack = player.getItemInHand(hand);
            ItemStack gearStack = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                    ? InteractionHand.OFF_HAND
                    : InteractionHand.MAIN_HAND);
            if (!isTarget(gearStack)) {
                return InteractionResultHolder.pass(coreStack);
            }
            if (level.isClientSide) {
                return InteractionResultHolder.success(coreStack);
            }

            CoreAttachment attachment = new CoreAttachment(
                    BuiltInRegistries.ITEM.getKey(this),
                    ResourceLocation.fromNamespaceAndPath("sgex", family),
                    1,
                    true,
                    true,
                    false,
                    coreStack.getComponentsPatch()
            );
            InstalledCores installed = CoreHelper.getInstalledCores(gearStack)
                    .with(attachment, CoreInstallMode.PROGRESSION)
                    .orElse(null);
            if (installed == null) {
                return InteractionResultHolder.fail(coreStack);
            }
            gearStack.set(SGEXDataComponents.CORES.get(), installed);
            if (helmetOnly) {
                CompatReflection.setCustomBoolean(gearStack, "psi", "sensor", true);
            }
            coreStack.shrink(1);
            player.getCooldowns().addCooldown(this, 5);
            return InteractionResultHolder.sidedSuccess(coreStack, false);
        }

        private boolean isTarget(ItemStack stack) {
            if (!CoreHelper.isSilentGearItem(stack)) {
                return false;
            }
            return !helmetOnly || ((GearItem) stack.getItem()).getGearType().matches(GearTypes.HELMET.get());
        }
    }
}
