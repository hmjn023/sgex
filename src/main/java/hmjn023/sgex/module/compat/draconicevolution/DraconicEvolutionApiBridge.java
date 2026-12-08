package hmjn023.sgex.module.compat.draconicevolution;

import com.brandon3055.brandonscore.api.TechLevel;
import com.brandon3055.brandonscore.api.power.IOPStorage;
import com.brandon3055.brandonscore.capability.CapabilityOP;
import com.brandon3055.brandonscore.inventory.PlayerSlot;
import com.brandon3055.draconicevolution.api.DataComponentAccessor;
import com.brandon3055.draconicevolution.api.capability.DECapabilities;
import com.brandon3055.draconicevolution.api.capability.ModuleHost;
import com.brandon3055.draconicevolution.api.config.DecimalProperty;
import com.brandon3055.draconicevolution.api.modules.ModuleCategory;
import com.brandon3055.draconicevolution.api.modules.ModuleTypes;
import com.brandon3055.draconicevolution.api.modules.data.DamageData;
import com.brandon3055.draconicevolution.api.modules.data.JumpData;
import com.brandon3055.draconicevolution.api.modules.data.SpeedData;
import com.brandon3055.draconicevolution.api.modules.entities.ShieldControlEntity;
import com.brandon3055.draconicevolution.api.modules.entities.UndyingEntity;
import com.brandon3055.draconicevolution.api.modules.lib.ModularOPStorage;
import com.brandon3055.draconicevolution.api.modules.lib.ModuleHostImpl;
import com.brandon3055.draconicevolution.api.modules.lib.StackModuleContext;
import com.brandon3055.draconicevolution.init.ModuleCfg;
import com.brandon3055.draconicevolution.inventory.ModularItemMenu;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Native 1.21.1 Draconic Evolution API integration.
 * Only loaded when {@code draconicevolution} is present.
 */
final class DraconicEvolutionApiBridge {
    private static final ResourceLocation EVOLVED_FAMILY =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "evolved");
    private static final ResourceLocation INJECT_FAMILY =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "inject");
    private static final ResourceLocation CHAOS_GUARDIAN_ID =
            ResourceLocation.fromNamespaceAndPath("draconicevolution", "chaos_guardian");
    private static final ResourceLocation DE_SPEED_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "de_module_speed");
    private static final String CHAOS_DEFEATED_TAG = "sgex_chaos_guardian_defeated";
    private static final String UNDYING_COOLDOWN_TAG = "sgex_de_undying_cooldown";
    private static final long OP_PER_DURABILITY = 250L;
    private static final long UNDYING_OP_COST = 500_000L;

    private DraconicEvolutionApiBridge() {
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
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onBlockBreak);
        neoForgeEventBus.addListener(DraconicEvolutionApiBridge::onAttackEntity);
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
        int inject = CoreEffectHandlers.level(stack, INJECT_FAMILY);
        TechLevel techLevel = toTechLevel(profile.tier());
        GearType gearType = gearItem.getGearType();
        int[] gridSize = computeGridSize(profile.tier(), inject, gearType);
        ModuleCategory[] categories = resolveCategories(gearType);

        ModuleHostImpl host = new ModuleHostImpl(
                techLevel,
                gridSize[0],
                gridSize[1],
                "sgex_evolved",
                ModuleCfg.removeInvalidModules,
                categories
        );
        if (gearType.matches(GearTypes.HARVEST_TOOL.get()) || gearType.matches(GearTypes.TOOL.get())) {
            host.addPropertyBuilder(props -> props.add(
                    new DecimalProperty("mining_speed", 1.0D).range(0.0D, 1.0D)
            ));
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

    private static int[] computeGridSize(int tier, int inject, GearType gearType) {
        boolean isArmor = gearType.matches(GearTypes.ARMOR.get());
        int baseWidth;
        int baseHeight;
        switch (tier) {
            case 1 -> {
                baseWidth = isArmor ? 5 : 4;
                baseHeight = isArmor ? 4 : 3;
            }
            case 2 -> {
                baseWidth = isArmor ? 6 : 5;
                baseHeight = isArmor ? 5 : 4;
            }
            case 3 -> {
                baseWidth = isArmor ? 8 : 6;
                baseHeight = isArmor ? 6 : 5;
            }
            default -> {
                baseWidth = isArmor ? 10 : 8;
                baseHeight = isArmor ? 8 : 6;
            }
        }
        int widthBonus = (inject + 1) / 2;
        int heightBonus = inject / 2;
        return new int[]{
                Math.min(12, baseWidth + widthBonus),
                Math.min(10, baseHeight + heightBonus)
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
        if (entity.isShiftKeyDown()) {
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
        if (victim.level().isClientSide() || event.isCanceled() || event.getAmount() <= 0.0F) {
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

        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            ItemStack weapon = attacker.getMainHandItem();
            if (!weapon.isEmpty()) {
                CoreEffectHandlers.EvolvedProfile profile = CoreEffectHandlers.evolvedProfile(weapon);
                if (profile.tier() > 0) {
                    if (consumeOp(weapon, OP_PER_DURABILITY)) {
                        int inject = CoreEffectHandlers.level(weapon, INJECT_FAMILY);
                        float bonus = 1.0F + 0.15F * profile.tier() + 0.05F * inject;
                        float extraModuleDamage = 0.0F;
                        try (ModuleHost host = DECapabilities.getHost(weapon)) {
                            if (host != null) {
                                DamageData damageData = host.getModuleData(ModuleTypes.DAMAGE);
                                if (damageData != null) {
                                    extraModuleDamage = (float) damageData.damagePoints();
                                }
                            }
                        }
                        event.setNewDamage((event.getNewDamage() + extraModuleDamage) * bonus);
                    }
                }

                int dragonForce = CoreEffectHandlers.effectiveTraitLevel(weapon, "dragon_force");
                if (dragonForce >= 4 && canUseChaoticDragonForce(attacker, profile)) {
                    event.setNewDamage(event.getNewDamage() * 1.5F);
                    victim.invulnerableTime = 0;
                }
            }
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

        float remaining = event.getNewDamage();
        for (ItemStack armor : victim.getArmorSlots()) {
            CoreEffectHandlers.EvolvedProfile profile = CoreEffectHandlers.evolvedProfile(armor);
            if (profile.tier() <= 0 || remaining <= 0.0F) {
                continue;
            }
            IOPStorage energy = armor.getCapability(CapabilityOP.ITEM);
            if (energy == null || energy.getOPStored() <= 0L) {
                continue;
            }

            if (profile.tier() >= 3 && remaining >= victim.getHealth()) {
                long now = victim.level().getGameTime();
                long cooldownUntil = victim.getPersistentData().getLong(UNDYING_COOLDOWN_TAG);
                if (now >= cooldownUntil && consumeOp(armor, UNDYING_OP_COST)) {
                    victim.getPersistentData().putLong(UNDYING_COOLDOWN_TAG, now + 1200L);
                    victim.heal(4.0F);
                    victim.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
                    event.setNewDamage(0.0F);
                    return;
                }
            }

            int inject = CoreEffectHandlers.level(armor, INJECT_FAMILY);
            float absorbRatio = Math.min(0.85F, 0.15F * profile.tier() + 0.05F * inject);
            float absorbed = remaining * absorbRatio;
            long cost = Math.max(OP_PER_DURABILITY, Math.round(absorbed * 250.0F));
            if (consumeOp(armor, cost)) {
                remaining = Math.max(0.0F, remaining - absorbed);
            }
        }
        event.setNewDamage(remaining);
    }

    private static boolean canUseChaoticDragonForce(LivingEntity attacker, CoreEffectHandlers.EvolvedProfile profile) {
        return SGEXConfig.EASIER_DRAGON_FORCE.get()
                || profile.tier() >= 4
                || attacker.getPersistentData().getBoolean(CHAOS_DEFEATED_TAG);
    }

    private static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        for (ItemStack armor : event.getEntity().getArmorSlots()) {
            restoreDurabilityWithOp(armor);
        }
    }

    private static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }

        if (!event.isCanceled()) {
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

        ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (CHAOS_GUARDIAN_ID.equals(typeId) && event.getSource().getEntity() instanceof LivingEntity killer) {
            killer.getPersistentData().putBoolean(CHAOS_DEFEATED_TAG, true);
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
        ItemStack held = event.getEntity().getMainHandItem();
        CoreEffectHandlers.EvolvedProfile profile = CoreEffectHandlers.evolvedProfile(held);
        if (profile.tier() <= 0) {
            return;
        }
        IOPStorage energy = held.getCapability(CapabilityOP.ITEM);
        if (energy != null && energy.getOPStored() > 0L) {
            int inject = CoreEffectHandlers.level(held, INJECT_FAMILY);
            float mult = 1.0F + 0.35F * profile.tier() + 0.15F * inject;
            try (ModuleHost host = DECapabilities.getHost(held)) {
                if (host != null) {
                    SpeedData speedData = host.getModuleData(ModuleTypes.SPEED);
                    if (speedData != null) {
                        mult *= (1.0F + (float) speedData.speedMultiplier());
                    }
                }
            }
            event.setNewSpeed(event.getNewSpeed() * mult);
        }
    }

    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        restoreDurabilityWithOp(event.getPlayer().getMainHandItem());
    }

    private static void onAttackEntity(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            restoreDurabilityWithOp(event.getEntity().getMainHandItem());
        }
    }

    private static void restoreDurabilityWithOp(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamaged() || CoreEffectHandlers.level(stack, EVOLVED_FAMILY) <= 0) {
            return;
        }
        if (consumeOp(stack, OP_PER_DURABILITY)) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - 1));
        }
    }

    private static boolean consumeOp(ItemStack stack, long amount) {
        IOPStorage op = stack.getCapability(CapabilityOP.ITEM);
        if (op == null || op.getOPStored() < amount) {
            return false;
        }
        return op.modifyEnergyStored(-amount) == -amount;
    }

    private static boolean isEvolvedGear(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof GearItem
                && CoreEffectHandlers.level(stack, EVOLVED_FAMILY) > 0;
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
