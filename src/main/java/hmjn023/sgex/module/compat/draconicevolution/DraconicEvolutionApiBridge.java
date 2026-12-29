package hmjn023.sgex.module.compat.draconicevolution;

import com.brandon3055.brandonscore.api.TechLevel;
import com.brandon3055.brandonscore.api.power.IOPStorage;
import com.brandon3055.brandonscore.capability.CapabilityOP;
import com.brandon3055.brandonscore.inventory.PlayerSlot;
import com.brandon3055.draconicevolution.api.DataComponentAccessor;
import com.brandon3055.draconicevolution.api.capability.DECapabilities;
import com.brandon3055.draconicevolution.api.capability.ModuleHost;
import com.brandon3055.draconicevolution.api.config.DecimalProperty;
import com.brandon3055.draconicevolution.api.config.ConfigProperty;
import com.brandon3055.draconicevolution.api.config.BooleanProperty;
import com.brandon3055.draconicevolution.api.config.IntegerProperty;
import com.brandon3055.draconicevolution.api.modules.ModuleCategory;
import com.brandon3055.draconicevolution.api.modules.ModuleTypes;
import com.brandon3055.draconicevolution.api.modules.data.DamageData;
import com.brandon3055.draconicevolution.api.modules.data.AOEData;
import com.brandon3055.draconicevolution.api.modules.data.JumpData;
import com.brandon3055.draconicevolution.api.modules.data.SpeedData;
import com.brandon3055.draconicevolution.api.modules.entities.ShieldControlEntity;
import com.brandon3055.draconicevolution.api.modules.entities.UndyingEntity;
import com.brandon3055.draconicevolution.api.modules.lib.ModularOPStorage;
import com.brandon3055.draconicevolution.api.modules.lib.ModuleHostImpl;
import com.brandon3055.draconicevolution.api.modules.lib.StackModuleContext;
import com.brandon3055.draconicevolution.init.ModuleCfg;
import com.brandon3055.draconicevolution.init.EquipCfg;
import com.brandon3055.draconicevolution.init.DEContent;
import com.brandon3055.draconicevolution.inventory.ModularItemMenu;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.compat.cctweaked.CCTweakedModule;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.core.AttackGear;
import hmjn023.sgex.util.CoreHelper;
import hmjn023.sgex.util.AreaMiningGuard;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import com.brandon3055.draconicevolution.init.ItemData;
import hmjn023.sgex.util.GearExtraction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;

/**
 * Native 1.21.1 Draconic Evolution API integration.
 * Only loaded when {@code draconicevolution} is present.
 */
final class DraconicEvolutionApiBridge {
    private static final ResourceLocation EVOLVED_FAMILY =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "evolved");
    private static final ResourceLocation DE_SPEED_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "de_module_speed");
    private static final ThreadLocal<Boolean> AOE_ATTACK = ThreadLocal.withInitial(() -> false);
    private static final List<PendingMining> PENDING_MINING = new ArrayList<>();

    private record PendingMining(ServerLevel level, ServerPlayer player, ItemStack tool, BlockPos origin,
            List<BlockPos> blocks, boolean safe) {
    }

    private DraconicEvolutionApiBridge() {
    }

    static boolean hasModules(ItemStack gear) {
        return !gear.getOrDefault(ItemData.MODULE_ENTITIES.get(), List.of()).isEmpty();
    }

    static void clearEmptyHost(ItemStack gear) {
        if (hasModules(gear)) return;
        gear.remove(ItemData.MODULE_ENTITIES.get());
        gear.remove(ItemData.HOST_CAP_HOLDER.get());
        gear.remove(ItemData.ENERGY_CAP_HOLDER.get());
    }

    static boolean canShrinkGrid(ItemStack gear) {
        int newWidth = CoreEffectHandlers.evolvedProfile(gear).gridWidth() - 1;
        var modules = gear.get(ItemData.MODULE_ENTITIES.get());
        return modules == null || modules.stream().allMatch(module -> module.getMaxGridX() <= newWidth);
    }

    static void listModules(ItemStack gear, List<GearExtraction.Entry> entries) {
        var installed = gear.get(ItemData.MODULE_ENTITIES.get());
        for (int i = 0; i < installed.size(); i++) {
            var module = installed.get(i);
            String position = (module.getGridX() + 1) + "," + (module.getGridY() + 1);
            entries.add(new GearExtraction.Entry(GearExtraction.Kind.DE, i,
                    new ItemStack(module.getModule().getItem()), position, ""));
        }
    }

    // Work on the transaction's private copy. Follow DE's normal grid pickup sequence.
    static ItemStack extractModule(ItemStack gear, int index, Player player) {
        var installed = gear.get(ItemData.MODULE_ENTITIES.get());
        var selected = installed.get(index);
        int before = installed.size();
        try (var host = DECapabilities.getHost(gear)) {
            if (host == null || host.getModuleEntities().size() != before) return ItemStack.EMPTY;
            for (var module : List.copyOf(host.getModuleEntities())) {
                if (module.getGridX() != selected.getGridX() || module.getGridY() != selected.getGridY()
                        || module.getModule() != selected.getModule()) continue;
                if (!host.checkRemoveModule(module, new ArrayList<>())) return ItemStack.EMPTY;
                var item = new ItemStack(module.getModule().getItem());
                var context = new StackModuleContext(gear, player, EquipmentSlot.MAINHAND);
                module.saveEntityToStack(item, context);
                host.removeModule(module, context);
                host.save();
                return host.getModuleEntities().size() == before - 1 ? item : ItemStack.EMPTY;
            }
        }
        return ItemStack.EMPTY;
    }

    static long[] getOPAmount(ItemStack stack) {
        IOPStorage storage = stack.getCapability(CapabilityOP.ITEM);
        return storage == null ? new long[0] : new long[]{storage.getOPStored(), storage.getMaxOPStored()};
    }

    static Map<String, Object> getModuleProperties(ItemStack stack) {
        Map<String, Object> result = new LinkedHashMap<>();
        try (ModuleHost host = DECapabilities.getHost(stack)) {
            if (host == null) {
                return result;
            }
            for (ConfigProperty property : host.getProperties()) {
                String name = property.getName();
                Object value = switch (property.getType()) {
                    case BOOLEAN -> host.getBool(name).getValue();
                    case INTEGER -> host.getInt(name).getValue();
                    case DECIMAL -> host.getDecimal(name).getValue();
                    default -> null;
                };
                if (value != null) {
                    result.put(name, value);
                }
            }
        }
        return result;
    }

    static boolean canSetModuleProperty(ItemStack stack, String name, Object value) {
        if (name == null || value == null) {
            return false;
        }
        try (ModuleHost host = DECapabilities.getHost(stack)) {
            return host != null && host.hasProperty(name) && compatiblePropertyValue(host.getProperty(name), value);
        }
    }

    static boolean setModuleProperty(ItemStack stack, String name, Object value) {
        if (name == null || value == null) {
            return false;
        }
        try (ModuleHost host = DECapabilities.getHost(stack)) {
            if (host == null || !host.hasProperty(name)) {
                return false;
            }
            ConfigProperty property = host.getProperty(name);
            if (!compatiblePropertyValue(property, value)) {
                return false;
            }
            switch (property.getType()) {
                case BOOLEAN -> host.getBool(name).setValue((Boolean) value);
                case INTEGER -> host.getInt(name).setValue(((Number) value).intValue());
                case DECIMAL -> host.getDecimal(name).setValue(((Number) value).doubleValue());
                default -> { return false; }
            }
            property.validateValue();
            property.onValueChanged(stack);
            host.save();
            return true;
        }
    }

    private static boolean compatiblePropertyValue(ConfigProperty property, Object value) {
        if (property == null) {
            return false;
        }
        return switch (property.getType()) {
            case BOOLEAN -> value instanceof Boolean;
            case INTEGER -> value instanceof Number number && Double.isFinite(number.doubleValue())
                    && number.doubleValue() >= Integer.MIN_VALUE && number.doubleValue() <= Integer.MAX_VALUE
                    && number.doubleValue() == Math.rint(number.doubleValue());
            case DECIMAL -> value instanceof Number number && Double.isFinite(number.doubleValue());
            default -> false;
        };
    }

    static void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        modEventBus.addListener(DraconicEvolutionApiBridge::registerCapabilities);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onRightClickGear);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onEntityTickPre);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onLivingJump);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onLivingIncomingDamage);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onLivingDamagePre);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onLivingDamagePost);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onLivingDeath);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onBreakSpeed);
        neoForgeEventBus.addListener(EventPriority.LOWEST, DraconicEvolutionApiBridge::onBlockBreak);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onServerTick);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onItemTooltip);
    }

    static boolean tryOpenModuleGrid(Player player, ItemStack gear) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return true;
        }
        if (gear.getCapability(DECapabilities.Host.ITEM) == null) {
            return false;
        }
        PlayerSlot slot = findPlayerSlot(serverPlayer, gear);
        if (slot == null) {
            return false;
        }
        serverPlayer.openMenu(new ModularItemMenu.Provider(gear, slot), slot::toBuff);
        return true;
    }

    private static PlayerSlot findPlayerSlot(ServerPlayer player, ItemStack gear) {
        if (player.getMainHandItem() == gear) {
            return new PlayerSlot(player, InteractionHand.MAIN_HAND);
        }
        if (player.getOffhandItem() == gear) {
            return new PlayerSlot(player, InteractionHand.OFF_HAND);
        }
        return PlayerSlot.findStackActiveFirst(player.getInventory(), stack -> stack == gear);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (Item candidate : BuiltInRegistries.ITEM) {
            if (!(candidate instanceof GearItem)) {
                continue;
            }
            event.registerItem(
                    DECapabilities.Host.ITEM,
                    (stack, context) -> createHost(stack),
                    candidate
            );
            event.registerItem(
                    CapabilityOP.ITEM,
                    (stack, context) -> createOpStorage(stack),
                    candidate
            );
            event.registerItem(
                    Capabilities.EnergyStorage.ITEM,
                    (stack, context) -> createOpStorage(stack),
                    candidate
            );
        }
    }

    private static ModuleHostImpl createHost(ItemStack stack) {
        CoreEffectHandlers.EvolvedProfile profile = CoreEffectHandlers.evolvedProfile(stack);
        if (profile.tier() <= 0 || !(stack.getItem() instanceof GearItem gearItem)) {
            return null;
        }
        TechLevel techLevel = toTechLevel(profile.tier());
        GearType gearType = gearItem.getGearType();
        ModuleCategory[] categories = resolveCategories(gearType);

        ModuleHostImpl host = new ModuleHostImpl(
                techLevel,
                profile.gridWidth(),
                profile.gridHeight(),
                "sgex_evolved",
                ModuleCfg.removeInvalidModules,
                categories
        );
        if (!gearType.matches(GearTypes.ARMOR.get())) {
            host.addPropertyBuilder(props -> {
                AOEData aoe = host.getModuleData(ModuleTypes.AOE);
                if (aoe != null && aoe.aoe() > 0) {
                    props.add(new DecimalProperty("attack_aoe", aoe.aoe() * 1.5D)
                            .range(0.0D, aoe.aoe() * 1.5D));
                    props.add(new IntegerProperty("mining_aoe", aoe.aoe()).range(0, aoe.aoe()));
                    props.add(new BooleanProperty("aoe_safe", false));
                }
                if (gearType.matches(GearTypes.HARVEST_TOOL.get()) || gearType.matches(GearTypes.TOOL.get())) {
                    props.add(new DecimalProperty("mining_speed", 1.0D).range(0.0D, 1.0D));
                }
            });
        }
        host.updateDataAccess(DataComponentAccessor.itemStack(stack));
        return host;
    }

    private static ModularOPStorage createOpStorage(ItemStack stack) {
        CoreEffectHandlers.EvolvedProfile profile = CoreEffectHandlers.evolvedProfile(stack);
        if (profile.tier() <= 0) {
            return null;
        }
        long capacity = profile.energyCapacity();
        long transfer = Math.max(10_000L, capacity / 20L);
        ModularOPStorage storage = new ModularOPStorage(
                () -> stack.getCapability(DECapabilities.Host.ITEM),
                capacity,
                transfer
        );
        storage.updateDataAccess(DataComponentAccessor.itemStack(stack));
        return storage;
    }

    private static TechLevel toTechLevel(int tier) {
        return switch (tier) {
            case 1 -> TechLevel.DRACONIUM;
            case 2 -> TechLevel.WYVERN;
            case 3 -> TechLevel.DRACONIC;
            default -> TechLevel.CHAOTIC;
        };
    }

    private static ModuleCategory[] resolveCategories(GearType gearType) {
        Set<ModuleCategory> categories = new LinkedHashSet<>();
        categories.add(ModuleCategory.ENERGY);

        if (gearType.matches(GearTypes.ARMOR.get())) {
            categories.add(ModuleCategory.ARMOR);
            if (gearType.matches(GearTypes.HELMET.get())) {
                categories.add(ModuleCategory.ARMOR_HEAD);
            }
            if (gearType.matches(GearTypes.CHESTPLATE.get())) {
                categories.add(ModuleCategory.ARMOR_CHEST);
                categories.add(ModuleCategory.CHESTPIECE);
            }
            if (gearType.matches(GearTypes.LEGGINGS.get())) {
                categories.add(ModuleCategory.ARMOR_LEGS);
            }
            if (gearType.matches(GearTypes.BOOTS.get())) {
                categories.add(ModuleCategory.ARMOR_FEET);
            }
        }
        if (gearType.matches(GearTypes.RANGED_WEAPON.get())) {
            categories.add(ModuleCategory.RANGED_WEAPON);
        }
        if (gearType.matches(GearTypes.MELEE_WEAPON.get())) {
            categories.add(ModuleCategory.MELEE_WEAPON);
        }
        if (gearType.matches(GearTypes.HARVEST_TOOL.get())) {
            categories.add(ModuleCategory.MINING_TOOL);
            if (gearType.matches(GearTypes.AXE.get())) {
                categories.add(ModuleCategory.TOOL_AXE);
            }
            if (gearType.matches(GearTypes.SHOVEL.get())) {
                categories.add(ModuleCategory.TOOL_SHOVEL);
            }
            if (gearType.matches(GearTypes.HOE.get())) {
                categories.add(ModuleCategory.TOOL_HOE);
            }
        }
        if (categories.size() == 1) {
            categories.add(ModuleCategory.MELEE_WEAPON);
            categories.add(ModuleCategory.MINING_TOOL);
        }
        return categories.toArray(ModuleCategory[]::new);
    }

    private static void onRightClickGear(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack gear = event.getItemStack();
        if (!player.isShiftKeyDown() || !CoreHelper.isSilentGearItem(gear)) {
            return;
        }
        int tier = CoreEffectHandlers.level(gear, EVOLVED_FAMILY);
        if (tier > 0) {
            DraconicEvolutionModuleGridBridge.tryOpen(player, gear, tier);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static void onEntityTickPre(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }
        if (!evolvedEnabled(entity)) {
            if (!entity.level().isClientSide()) {
                updateSpeedAttribute(entity, 0.0D);
            }
            return;
        }
        double totalSpeedBonus = 0.0D;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!isEvolvedGear(stack)) {
                continue;
            }
            try (ModuleHost host = DECapabilities.getHost(stack)) {
                if (host == null) {
                    continue;
                }
                host.handleTick(new StackModuleContext(stack, entity, slot));
                if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                    SpeedData speed = host.getModuleData(ModuleTypes.SPEED);
                    if (speed != null) {
                        totalSpeedBonus += speed.speedMultiplier();
                    }
                }
            }
        }

        if (!entity.level().isClientSide()) {
            updateSpeedAttribute(entity, totalSpeedBonus);
        }
    }

    private static void updateSpeedAttribute(LivingEntity entity, double totalSpeedBonus) {
        AttributeInstance attr = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr == null) {
            return;
        }
        AttributeModifier existing = attr.getModifier(DE_SPEED_MODIFIER_ID);
        if (totalSpeedBonus <= 0.0D) {
            if (existing != null) {
                attr.removeModifier(DE_SPEED_MODIFIER_ID);
            }
            return;
        }
        if (existing == null || Double.compare(existing.amount(), totalSpeedBonus) != 0) {
            attr.removeModifier(DE_SPEED_MODIFIER_ID);
            attr.addTransientModifier(new AttributeModifier(
                    DE_SPEED_MODIFIER_ID,
                    totalSpeedBonus,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
    }

    private static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.isShiftKeyDown() || !evolvedEnabled(entity)) {
            return;
        }
        double jumpBoost = 0.0D;
        for (ItemStack armor : entity.getArmorSlots()) {
            if (!isEvolvedGear(armor)) {
                continue;
            }
            try (ModuleHost host = DECapabilities.getHost(armor)) {
                if (host == null) {
                    continue;
                }
                JumpData jump = host.getModuleData(ModuleTypes.JUMP_BOOST);
                if (jump != null) {
                    jumpBoost += jump.multiplier();
                }
            }
        }
        if (jumpBoost > 0.0D) {
            entity.push(0.0D, 0.1F * (float) (jumpBoost + 1.0D), 0.0D);
        }
    }

    private static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.isCanceled() || event.getAmount() <= 0.0F
                || !evolvedEnabled(victim)) {
            return;
        }
        for (ItemStack armor : victim.getArmorSlots()) {
            if (!isEvolvedGear(armor)) {
                continue;
            }
            try (ModuleHost host = DECapabilities.getHost(armor)) {
                if (host == null) {
                    continue;
                }
                host.getEntitiesByType(ModuleTypes.SHIELD_CONTROLLER)
                        .map(ShieldControlEntity.class::cast)
                        .forEach(shield -> shield.tryBlockDamage(event));
                if (event.isCanceled()) {
                    return;
                }
                host.getEntitiesByType(ModuleTypes.UNDYING)
                        .map(UndyingEntity.class::cast)
                        .forEach(undying -> undying.tryBlockDamage(event));
                if (event.isCanceled()) {
                    return;
                }
            }
        }
    }

    private static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }

        if (!evolvedEnabled(victim)) {
            return;
        }

        for (ItemStack armor : victim.getArmorSlots()) {
            if (!isEvolvedGear(armor) || event.getNewDamage() <= 0.0F) {
                continue;
            }
            try (ModuleHost host = DECapabilities.getHost(armor)) {
                if (host == null) {
                    continue;
                }
                host.getEntitiesByType(ModuleTypes.SHIELD_CONTROLLER)
                        .map(ShieldControlEntity.class::cast)
                        .forEach(shield -> shield.tryBlockDamage(event));
                host.getEntitiesByType(ModuleTypes.UNDYING)
                        .map(UndyingEntity.class::cast)
                        .forEach(undying -> undying.tryBlockDamage(event));
            }
        }

    }

    private static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (AOE_ATTACK.get() || DraconicDamageSources.isExternalAttack(event.getSource())
                || !(event.getSource().getEntity() instanceof Player player)
                || event.getNewDamage() <= 0.0F
                || !evolvedEnabled(player)) {
            return;
        }
        // Arrow weapon data is a detached copy and cannot pay OP.
        if (event.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow) return;
        ItemStack weapon = AttackGear.weapon(event.getSource());
        if (weapon.isEmpty()) return;
        applyEvolvedHit(player, weapon, event.getEntity(), event.getSource());
    }

    static float projectileDamage(Player player, ItemStack weapon, float damage) {
        if (!evolvedEnabled(player) || !isEvolvedGear(weapon)) return damage;
        try (ModuleHost host = DECapabilities.getHost(weapon)) {
            if (host == null) return damage;
            var data = host.getModuleData(ModuleTypes.PROJ_MODIFIER);
            if (data == null || data.damage() == 0) return damage;
            var storage = weapon.getCapability(CapabilityOP.ITEM);
            if (storage == null || storage.getOPStored() < Math.max(1, EquipCfg.energyAttack)) return damage;
            return damage * Math.max(0.0F, 1.0F + data.damage());
        }
    }

    /** Called once after integrations such as TaCZ complete their own attack event. */
    static void applyEvolvedHit(Player player, ItemStack weapon, LivingEntity target, DamageSource source) {
        if (player == null || target == null || source == null || player.level().isClientSide()
                || AOE_ATTACK.get() || !evolvedEnabled(player) || !isEvolvedGear(weapon)) {
            return;
        }
        source = DraconicDamageSources.forGear(player, weapon, source);
        try (ModuleHost host = DECapabilities.getHost(weapon)) {
            if (host == null) {
                return;
            }
            IOPStorage storage = weapon.getCapability(CapabilityOP.ITEM);
            if (storage == null) {
                return;
            }
            DamageData damageData = host.getModuleData(ModuleTypes.DAMAGE);
            double moduleDamage = damageData == null ? 0.0D : damageData.damagePoints();
            int energyPerDamage = Math.max(1, EquipCfg.energyAttack);
            if (storage.getOPStored() < energyPerDamage * moduleDamage) {
                moduleDamage = 0.0D;
            }
            float tierDamage = switch (host.getHostTechLevel()) {
                case DRACONIC -> DEContent.DRACONIC_TIER.getAttackDamageBonus();
                case CHAOTIC -> DEContent.CHAOTIC_TIER.getAttackDamageBonus();
                default -> DEContent.WYVERN_TIER.getAttackDamageBonus();
            };
            int attackBonus = Math.max(0, (int) Math.round(
                    moduleDamage + tierDamage * EquipCfg.staffDamageMultiplier - 1.0D));
            long primaryCost = Math.max(0L, (long) CompatReflection.gearAttackDamage(weapon) + attackBonus);
            // ModularOPStorage exposes receive-only IO to external consumers.
            // Internal tool operations must debit it directly, as consumeOp does.
            long extracted = storage.modifyEnergyStored(-primaryCost);
            int paidBonus = (int) Math.min(extracted, attackBonus);
            AOE_ATTACK.set(true);
            try {
                dealEvolvedExtraDamage(player, target, source, storage, paidBonus, energyPerDamage);
            } finally {
                AOE_ATTACK.remove();
            }
            AOEData data = host.getModuleData(ModuleTypes.AOE);
            if (data == null || data.aoe() <= 0) {
                return;
            }
            double radius = host.hasDecimal("attack_aoe")
                    ? host.getDecimal("attack_aoe").getValue() : data.aoe() * 1.5D;
            if (radius <= 0.0D) {
                return;
            }
            AOE_ATTACK.set(true);
            try {
                for (LivingEntity nearby : player.level().getEntitiesOfClass(
                        LivingEntity.class, target.getBoundingBox().inflate(radius, 0.25D, radius), LivingEntity::isAlive)) {
                    if (nearby == player || nearby == target || player.isAlliedTo(nearby)
                            || player.distanceTo(nearby) < 1.0F || nearby.distanceTo(target) > radius) {
                        continue;
                    }
                    double angle = Math.toDegrees(Math.atan2(player.getX() - nearby.getX(), player.getZ() - nearby.getZ()));
                    double relative = Math.abs((angle + player.getYRot() - 180.0D) % 360.0D);
                    if (relative > 50.0D && relative <= 310.0D) {
                        continue;
                    }
                    int areaBonus = (int) (paidBonus * 0.8F);
                    long areaCost = (long) (energyPerDamage * (double) paidBonus * 0.8D);
                    long areaExtracted = storage.modifyEnergyStored(-areaCost);
                    float toolDamage = CompatReflection.applyGearAttack(player, weapon, nearby,
                            (float) CompatReflection.gearAttackDamage(weapon), false);
                    if (toolDamage > 0.0F) {
                        nearby.hurt(player.damageSources().playerAttack(player), toolDamage);
                    }
                    dealEvolvedExtraDamage(player, nearby, source, storage,
                            (int) Math.min(areaExtracted, areaBonus), energyPerDamage);
                }
            } finally {
                AOE_ATTACK.remove();
            }
        }
    }

    private static void dealEvolvedExtraDamage(Player player, LivingEntity target, DamageSource original,
            IOPStorage storage, int damage, int energyPerDamage) {
        if (damage <= 0 || !target.isAlive()) {
            return;
        }
        int payableDamage = (int) (Math.min((long) energyPerDamage * damage, storage.getOPStored()) / energyPerDamage);
        if (payableDamage <= 0) {
            return;
        }
        // This is an internal use of the receive-only item storage. Debit the
        // actual hit cost before attempting damage, then refund only that debit
        // on failure. Refunding an amount that was never withdrawn can create OP.
        long damageCost = (long) energyPerDamage * payableDamage;
        long withdrawn = storage.modifyEnergyStored(-damageCost);
        if (withdrawn < damageCost) {
            storage.modifyEnergyStored(withdrawn);
            return;
        }
        // The victim is not the attacker. Reusing it as the direct source (as the
        // old implementation did) makes other integrations reject the bonus as
        // self-damage. Preserve the original projectile or attacker instead.
        Entity direct = original.getDirectEntity();
        if (direct == null || direct == target) {
            direct = player;
        }
        DamageSource bonusSource = new DamageSource(original.typeHolder(), direct, player, original.sourcePositionRaw());
        // A supplemental hit must not be reduced by the triggering hit's hurt cooldown.
        // Keep the original cooldown intact for subsequent independent attacks.
        int cooldown = target.invulnerableTime;
        boolean hit;
        try {
            target.invulnerableTime = 0;
            hit = target.hurt(DraconicDamageSources.markExternal(bonusSource), payableDamage);
        } finally {
            target.invulnerableTime = cooldown;
        }
        if (!hit) {
            storage.modifyEnergyStored(withdrawn);
        }
    }

    private static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }

        if (!event.isCanceled() && evolvedEnabled(entity)) {
            for (ItemStack armor : entity.getArmorSlots()) {
                if (tryUndyingBlockDeath(armor, event)) {
                    return;
                }
            }
            if (entity instanceof Player player) {
                for (ItemStack stack : player.getInventory().items) {
                    if (tryUndyingBlockDeath(stack, event)) {
                        return;
                    }
                }
            }
        }

    }

    private static boolean tryUndyingBlockDeath(ItemStack stack, LivingDeathEvent event) {
        if (!isEvolvedGear(stack)) {
            return false;
        }
        try (ModuleHost host = DECapabilities.getHost(stack)) {
            if (host == null) {
                return false;
            }
            boolean blocked = host.getEntitiesByType(ModuleTypes.UNDYING)
                    .map(UndyingEntity.class::cast)
                    .anyMatch(undying -> undying.tryBlockDeath(event));
            return blocked || event.isCanceled();
        }
    }

    private static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!evolvedEnabled(event.getEntity())) {
            return;
        }
        ItemStack held = event.getEntity().getMainHandItem();
        CoreEffectHandlers.EvolvedProfile profile = CoreEffectHandlers.evolvedProfile(held);
        if (profile.tier() <= 0) {
            return;
        }
        IOPStorage energy = held.getCapability(CapabilityOP.ITEM);
        try (ModuleHost host = DECapabilities.getHost(held)) {
            if (host == null || energy == null) {
                return;
            }
            SpeedData speed = host.getModuleData(ModuleTypes.SPEED);
            float moduleSpeed = speed == null ? 0.0F : (float) speed.speedMultiplier();
            float multiplier = 1.0F + 0.65F * ((moduleSpeed + 1.0F) * (moduleSpeed + 1.0F) - 1.0F);
            float setting = host.hasDecimal("mining_speed") ? (float) host.getDecimal("mining_speed").getValue() : 1.0F;
            setting *= setting;
            AOEData aoeData = host.getModuleData(ModuleTypes.AOE);
            int aoe = host.hasInt("mining_aoe") ? host.getInt("mining_aoe").getValue()
                    : aoeData == null ? 0 : aoeData.aoe();
            if (energy.getOPStored() < EquipCfg.energyHarvest) {
                multiplier = 0.0F;
            } else if (aoe > 0) {
                multiplier = Math.min(multiplier * setting, multiplier / (1.0F + aoe * 10.0F));
            } else {
                multiplier *= setting;
            }
            if (multiplier > 0.0F || setting == 0.0F) {
                event.setNewSpeed(event.getNewSpeed() * multiplier);
            }
        }
    }

    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        ItemStack tool = player.getMainHandItem();
        if (event.isCanceled() || AreaMiningGuard.isActive() || !(player instanceof ServerPlayer serverPlayer)
                || !evolvedEnabled(player)
                || !isEvolvedGear(tool)) {
            return;
        }
        try (ModuleHost host = DECapabilities.getHost(tool)) {
            if (host == null) {
                return;
            }
            AOEData data = host.getModuleData(ModuleTypes.AOE);
            if (data == null || data.aoe() <= 0) {
                return;
            }
            int radius = host.hasInt("mining_aoe") ? host.getInt("mining_aoe").getValue() : data.aoe();
            if (radius <= 0) {
                return;
            }
            HitResult hit = player.pick(player.blockInteractionRange(), 0.0F, false);
            if (!(hit instanceof BlockHitResult blockHit) || !blockHit.getBlockPos().equals(event.getPos())) {
                return;
            }
            BlockPos center = event.getPos();
            Direction.Axis normal = blockHit.getDirection().getAxis();
            List<BlockPos> blocks = new ArrayList<>();
            for (int u = -radius; u <= radius; u++) {
                for (int v = -radius; v <= radius; v++) {
                    BlockPos pos = switch (normal) {
                        case X -> center.offset(0, v + radius - 1, u);
                        case Y -> center.offset(u, 0, v);
                        case Z -> center.offset(u, v + radius - 1, 0);
                    };
                    if (!pos.equals(center)) {
                        blocks.add(pos);
                    }
                }
            }
            boolean safe = host.hasBool("aoe_safe") && host.getBool("aoe_safe").getValue();
            // BreakEvent precedes the original removal. Defer extras until the original block
            // has actually gone, so a later protection listener can still cancel the whole operation.
            PENDING_MINING.add(new PendingMining(serverPlayer.serverLevel(), serverPlayer, tool,
                    center.immutable(), List.copyOf(blocks), safe));
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING_MINING.isEmpty()) {
            return;
        }
        List<PendingMining> pending = List.copyOf(PENDING_MINING);
        PENDING_MINING.clear();
        for (PendingMining request : pending) {
            ServerPlayer player = request.player();
            ServerLevel level = request.level();
            ItemStack tool = request.tool();
            if (player.getServer() != event.getServer() || player.isRemoved() || player.serverLevel() != level
                    || player.getMainHandItem() != tool || !level.isEmptyBlock(request.origin())
                    || !isEvolvedGear(tool) || !evolvedEnabled(player)) {
                continue;
            }
            if (request.safe() && request.blocks().stream().anyMatch(pos -> level.getBlockEntity(pos) != null)) {
                continue;
            }
            AreaMiningGuard.enter();
            try {
                for (BlockPos pos : request.blocks()) {
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F
                            || !tool.isCorrectToolForDrops(state)) {
                        continue;
                    }
                    long cost = Math.max(1, EquipCfg.energyHarvest);
                    if (!consumeOp(tool, cost)) {
                        break;
                    }
                    if (!player.gameMode.destroyBlock(pos)) {
                        IOPStorage storage = tool.getCapability(CapabilityOP.ITEM);
                        if (storage != null) {
                            storage.modifyEnergyStored(cost);
                        }
                    }
                }
            } finally {
                AreaMiningGuard.exit();
            }
        }
    }

    private static boolean consumeOp(ItemStack stack, long amount) {
        IOPStorage op = stack.getCapability(CapabilityOP.ITEM);
        if (op == null || op.getOPStored() < amount) {
            return false;
        }
        return op.modifyEnergyStored(-amount) == amount;
    }

    private static boolean isEvolvedGear(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof GearItem
                && CoreEffectHandlers.level(stack, EVOLVED_FAMILY) > 0;
    }

    private static boolean evolvedEnabled(LivingEntity entity) {
        return !(entity instanceof Player player) || CCTweakedModule.isFeatureEnabled(player, "evolved");
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        CoreEffectHandlers.EvolvedProfile profile = CoreEffectHandlers.evolvedProfile(stack);
        if (profile.tier() <= 0) {
            return;
        }
        IOPStorage energy = stack.getCapability(CapabilityOP.ITEM);
        long stored = energy != null ? energy.getOPStored() : 0L;
        long max = energy != null ? energy.getMaxOPStored() : profile.energyCapacity();
        event.getToolTip().add(Component.literal("OP: " + stored + " / " + max)
                .withStyle(ChatFormatting.DARK_PURPLE));
        try (ModuleHost host = DECapabilities.getHost(stack)) {
            if (host != null) {
                int installed = host.getModuleEntities().size();
                event.getToolTip().add(Component.literal(
                        "DE Grid: " + host.getHostTechLevel().name()
                                + " (" + host.getGridWidth() + "x" + host.getGridHeight()
                                + ", " + installed + " modules)"
                ).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }
}
