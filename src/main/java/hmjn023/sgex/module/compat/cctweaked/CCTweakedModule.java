package hmjn023.sgex.module.compat.cctweaked;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Event bridge and snapshot format for CC:Tweaked Pocket Computers / Peripherals without compile-time API linkage. */
public final class CCTweakedModule implements SGEXModule {
    private static final ResourceLocation MODEM_FAMILY = ResourceLocation.fromNamespaceAndPath("sgex", "modem");
    private static final List<String> MONITORED_FEATURES = List.of(
            "deflection", "omnipotence", "evolved", "mekanic", "abyssal",
            "hurricane", "psionizing_radiation", "reactive", "incomparable", "overcasting"
    );

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> MODEM_CORE = ITEMS.register(
            "modem_core", () -> new ModemCoreItem(new Item.Properties())
    );
    public static final SGEXModuleRegistry.ModuleSpec SPEC = new SGEXModuleRegistry.ModuleSpec(
            "computercraft", Set.of("computercraft"), null, CCTweakedModule.class.getName()
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        ITEMS.register(modEventBus);
        neoForgeEventBus.addListener(CCTweakedModule::onPlayerAttack);
        neoForgeEventBus.addListener(CCTweakedModule::onPlayerHurt);
        neoForgeEventBus.addListener(CCTweakedModule::onPlayerJump);
        neoForgeEventBus.addListener(CCTweakedModule::onPlayerDeath);
        neoForgeEventBus.addListener(CCTweakedModule::onBlockBreak);
        neoForgeEventBus.addListener(CCTweakedModule::onPlayerTick);
        if (ModList.get().isLoaded("computercraft")) {
            CCTweakedApiBridge.register(modEventBus);
        }
    }

    public static CompoundTag snapshot(Player player) {
        CompoundTag result = new CompoundTag();
        result.putString("player", player.getGameProfile().getName());
        result.putBoolean("on_ground", player.onGround());
        result.putFloat("health", player.getHealth());
        result.putFloat("max_health", player.getMaxHealth());
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        result.putBoolean("modem_core", CoreHelper.hasCore(chest, MODEM_FAMILY));

        ListTag cores = new ListTag();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            for (CoreAttachment core : CoreHelper.getInstalledCores(stack).entries()) {
                CompoundTag entry = new CompoundTag();
                entry.putString("id", core.coreId().toString());
                entry.putInt("level", core.level());
                cores.add(entry);
            }
        }
        result.put("cores", cores);
        return result;
    }

    public static Map<String, Object> featureStates(Player player) {
        Map<String, Object> states = new LinkedHashMap<>();
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        var book = hmjn023.sgex.module.compat.irons.IronsSpellbookModule.equippedBook(player);
        for (String feature : MONITORED_FEATURES) {
            var family = ResourceLocation.fromNamespaceAndPath("sgex", feature);
            boolean active = !book.isEmpty() && (CoreHelper.hasCore(book, family)
                    || CoreEffectHandlers.effectiveTraitLevel(book, feature) > 0);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = player.getItemBySlot(slot);
                if (CoreHelper.isSilentGearItem(stack)
                        && (CoreHelper.hasCore(stack, family)
                        || CoreEffectHandlers.effectiveTraitLevel(stack, feature) > 0)) {
                    active = true;
                    break;
                }
            }
            boolean enabled = CompatReflection.getCustomBoolean(chest, "cctweaked", "feature_" + feature, active);
            states.put(feature, active && enabled);
        }
        return states;
    }

    public static boolean setFeatureEnabled(Player player, String feature, boolean enabled) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!CoreHelper.hasCore(chest, MODEM_FAMILY) || !MONITORED_FEATURES.contains(feature)) {
            return false;
        }
        CompatReflection.setCustomBoolean(chest, "cctweaked", "feature_" + feature, enabled);
        return true;
    }

    /** A missing modem or an unset toggle leaves the feature enabled. */
    public static boolean isFeatureEnabled(Player player, String feature) {
        if (!modemEnabled(player)) {
            return true;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return CompatReflection.getCustomBoolean(chest, "cctweaked", "feature_" + feature, true);
    }

    public static boolean modemEnabled(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return CoreHelper.hasCore(chest, MODEM_FAMILY);
    }

    private static void onPlayerAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() && modemEnabled(player)) {
            queueEventToPocketComputers(player, "player_attack", event.getTarget());
        }
    }

    private static void onPlayerHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide() && modemEnabled(player)) {
            queueEventToPocketComputers(player, "player_hurt", event.getSource().getEntity());
        }
    }

    private static void onPlayerJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide() && modemEnabled(player)) {
            queueEventToPocketComputers(player, "player_jump");
        }
    }

    private static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide() && modemEnabled(player)) {
            queueEventToPocketComputers(player, "player_death");
        }
    }

    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (player != null && !player.level().isClientSide() && modemEnabled(player)) {
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(event.getState().getBlock());
            queueEventToPocketComputers(player, "player_mine", blockId == null ? "" : blockId.toString());
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() && modemEnabled(player)) {
            queueEventToPocketComputers(player, "player_tick");
        }
    }

    private static void queueEventToPocketComputers(Player player, String eventName, Object... detail) {
        if (ModList.get().isLoaded("computercraft")) {
            CCTweakedApiBridge.dispatchEvent(player, eventName, detail);
        }
    }

    private static final class ModemCoreItem extends Item {
        private ModemCoreItem(Properties properties) {
            super(properties.stacksTo(1));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack coreStack = player.getItemInHand(hand);
            ItemStack gearStack = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                    ? InteractionHand.OFF_HAND
                    : InteractionHand.MAIN_HAND);
            if (!isChestGear(gearStack)) {
                return InteractionResultHolder.pass(coreStack);
            }
            if (level.isClientSide) {
                return InteractionResultHolder.success(coreStack);
            }

            CoreAttachment attachment = new CoreAttachment(
                    BuiltInRegistries.ITEM.getKey(this),
                    MODEM_FAMILY,
                    1,
                    true,
                    true,
                    false,
                    coreStack.getComponentsPatch()
            );
            InstalledCores updated = CoreHelper.getInstalledCores(gearStack)
                    .with(attachment, CoreInstallMode.PROGRESSION)
                    .orElse(null);
            if (updated == null) {
                return InteractionResultHolder.fail(coreStack);
            }
            gearStack.set(SGEXDataComponents.CORES.get(), updated);
            coreStack.shrink(1);
            player.getCooldowns().addCooldown(this, 5);
            return InteractionResultHolder.sidedSuccess(coreStack, false);
        }

        private static boolean isChestGear(ItemStack stack) {
            return CoreHelper.isSilentGearItem(stack)
                    && ((GearItem) stack.getItem()).getGearType().matches(GearTypes.CHESTPLATE.get());
        }
    }
}
