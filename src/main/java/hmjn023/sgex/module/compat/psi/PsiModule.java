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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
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
        neoForgeEventBus.addListener(PsiModule::onAnvilUpdate);
        if (ModList.get().isLoaded("psi")) {
            PsiApiBridge.register(modEventBus, neoForgeEventBus);
        }
    }

    public static boolean canRemove(ItemStack gear, ResourceLocation family) {
        if (family.equals(PSIONIZING_FAMILY) && CoreHelper.hasCore(gear, id("socket"))) return false;
        return !family.equals(PSIONIZING_FAMILY) && !family.equals(id("socket")) || !hasBullets(gear);
    }

    public static boolean hasBullets(ItemStack gear) {
        return ModList.get().isLoaded("psi") && hasPsiCore(gear) && PsiApiBridge.hasBullets(gear);
    }

    public static int socketCount(ItemStack stack) {
        if (!hasPsiCore(stack)) {
            return 0;
        }
        // Old anvil upgrades used a separate counter. Keep those slots and count new ones once.
        int legacy = Math.clamp(CompatReflection.getCustomInt(stack, "psi", "sockets", 1), 1, 6);
        int extra = hmjn023.sgex.core.CoreEffectHandlers.level(stack, id("socket"));
        return Math.min(MAX_EXTRA_SOCKETS + 1, legacy + extra);
    }

    public static ItemStack extractSensor(ItemStack gear) {
        var sensor = gear.remove(SGEXDataComponents.PSI_SENSOR.get());
        if (sensor == null) return ItemStack.EMPTY;
        CompatReflection.setCustomBoolean(gear, "psi", "sensor", false);
        CompatReflection.setCustomString(gear, "psi", "sensor_event",
                CoreHelper.hasCore(gear, SENSOR_FAMILY) ? "psi.event.spell_detonate" : "");
        return sensor.copyOne();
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

    public static boolean hasPsiCore(ItemStack stack) {
        return CoreHelper.hasCore(stack, PSIONIZING_FAMILY);
    }

    private static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack tool = player.getMainHandItem();
        if (hasPsiCore(tool) && isAutoCastingEnabled(player, tool) && ModList.get().isLoaded("psi")) {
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
        if (hasPsiCore(tool) && isAutoCastingEnabled(player, tool) && ModList.get().isLoaded("psi")) {
            PsiApiBridge.castOnBlockBreak(player, tool, event.getPos());
        }
    }

    public static int getPsiAmount(Player player) {
        return ModList.get().isLoaded("psi") ? PsiApiBridge.getPsiAmount(player) : 0;
    }

    /** Manual casts deliberately ignore the auto-casting switch. */
    public static boolean castSpell(Player player, ItemStack gear) {
        if (player.level().isClientSide() || !hasPsiCore(gear) || !ModList.get().isLoaded("psi")) {
            return false;
        }
        return PsiApiBridge.castManually(player, gear);
    }

    public static boolean isAutoCastingEnabled(Player player, ItemStack gear) {
        return CompatReflection.getCustomBoolean(gear, "psi", "auto_casting", true)
                && hmjn023.sgex.module.compat.cctweaked.CCTweakedModule
                        .isFeatureEnabled(player, "psionizing_radiation");
    }

    public static void setAutoCastingEnabled(ItemStack gear, boolean enabled) {
        CompatReflection.setCustomBoolean(gear, "psi", "auto_casting", enabled);
    }

    public static String sensorEvent(ItemStack gear) {
        // The generic sensor core recipe uses a trigger sensor; preserve that meaning
        // when installed through either the workbench or the direct-use path.
        String fallback = CoreHelper.hasCore(gear, SENSOR_FAMILY) ? "psi.event.spell_detonate" : "";
        return CompatReflection.getCustomString(gear, "psi", "sensor_event", fallback);
    }

    public static void setSensorEvent(ItemStack gear, String event) {
        if (CoreHelper.isSilentGearItem(gear)) {
            CompatReflection.setCustomBoolean(gear, "psi", "sensor", true);
            CompatReflection.setCustomString(gear, "psi", "sensor_event", event);
        }
    }

    private static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!hasPsiCore(left) || right.isEmpty()) {
            return;
        }
        if (ModList.get().isLoaded("psi") && left.getItem() instanceof GearItem gear
                && gear.getGearType().matches(GearTypes.HELMET.get())) {
            String sensorType = PsiApiBridge.sensorEventType(right);
            if (sensorType != null && !sensorType.equals("psi.event.none")
                    && !left.has(SGEXDataComponents.PSI_SENSOR.get())) {
                ItemStack output = left.copy();
                setSensorEvent(output, sensorType);
                output.set(SGEXDataComponents.PSI_SENSOR.get(),
                        ItemContainerContents.fromItems(java.util.List.of(right.copyWithCount(1))));
                event.setOutput(output);
                event.setCost(2);
                event.setMaterialCost(1);
                return;
            }
        }
        if (CompatReflection.itemId(right).filter(CAD_SOCKET_BASIC::equals).isPresent()) {
            CoreHelper.installCore(left, right.copyWithCount(1), CoreInstallMode.PROGRESSION).ifPresent(output -> {
                event.setOutput(output);
                event.setCost(2);
                event.setMaterialCost(1);
            });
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
