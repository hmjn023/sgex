package hmjn023.sgex.module.compat.avaritia;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.util.List;
import java.util.Optional;

public final class AvaritiaModule implements SGEXModule {
    private static final Logger LOGGER = LoggerFactory.getLogger("sgex");
    private static final ThreadLocal<Boolean> OMNIPOTENCE_EXPLOSION = ThreadLocal.withInitial(() -> false);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SGEX.MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, SGEX.MODID);
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(
            net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES,
            SGEX.MODID
    );

    public static final DeferredHolder<Item, Item> ETERNITY_CORE = ITEMS.register(
            "eternity_core",
            () -> new GroupACompatCoreItem(new Item.Properties(), "eternity", 1, GroupACompatCoreItem.Target.ANY)
    );
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_BLAZING_TYPE = fluidType("molten_blazing", 4_800, 15);
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_CRYSTAL_MATRIX_TYPE = fluidType("molten_crystal_matrix", 1_200, 0);
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_NEUTRON_TYPE = fluidType("molten_neutron", 1_000, 0);
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_INFINITY_TYPE = fluidType("molten_infinity", 6_360, 15);

    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_BLAZING_FLOWING = flowing("molten_blazing_flowing", MOLTEN_BLAZING_TYPE, "molten_blazing", "molten_blazing_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_BLAZING = source("molten_blazing", MOLTEN_BLAZING_TYPE, "molten_blazing", "molten_blazing_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_CRYSTAL_MATRIX_FLOWING = flowing("molten_crystal_matrix_flowing", MOLTEN_CRYSTAL_MATRIX_TYPE, "molten_crystal_matrix", "molten_crystal_matrix_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_CRYSTAL_MATRIX = source("molten_crystal_matrix", MOLTEN_CRYSTAL_MATRIX_TYPE, "molten_crystal_matrix", "molten_crystal_matrix_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_NEUTRON_FLOWING = flowing("molten_neutron_flowing", MOLTEN_NEUTRON_TYPE, "molten_neutron", "molten_neutron_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_NEUTRON = source("molten_neutron", MOLTEN_NEUTRON_TYPE, "molten_neutron", "molten_neutron_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_INFINITY_FLOWING = flowing("molten_infinity_flowing", MOLTEN_INFINITY_TYPE, "molten_infinity", "molten_infinity_flowing");
    public static final DeferredHolder<Fluid, BaseFlowingFluid> MOLTEN_INFINITY = source("molten_infinity", MOLTEN_INFINITY_TYPE, "molten_infinity", "molten_infinity_flowing");

    public static final DeferredHolder<Block, LiquidBlock> MOLTEN_BLAZING_BLOCK = fluidBlock("molten_blazing", MOLTEN_BLAZING);
    public static final DeferredHolder<Block, LiquidBlock> MOLTEN_CRYSTAL_MATRIX_BLOCK = fluidBlock("molten_crystal_matrix", MOLTEN_CRYSTAL_MATRIX);
    public static final DeferredHolder<Block, LiquidBlock> MOLTEN_NEUTRON_BLOCK = fluidBlock("molten_neutron", MOLTEN_NEUTRON);
    public static final DeferredHolder<Block, LiquidBlock> MOLTEN_INFINITY_BLOCK = fluidBlock("molten_infinity", MOLTEN_INFINITY);

    public static final DeferredHolder<Item, Item> MOLTEN_BLAZING_BUCKET = bucket("molten_blazing_bucket", MOLTEN_BLAZING);
    public static final DeferredHolder<Item, Item> MOLTEN_CRYSTAL_MATRIX_BUCKET = bucket("molten_crystal_matrix_bucket", MOLTEN_CRYSTAL_MATRIX);
    public static final DeferredHolder<Item, Item> MOLTEN_NEUTRON_BUCKET = bucket("molten_neutron_bucket", MOLTEN_NEUTRON);
    public static final DeferredHolder<Item, Item> MOLTEN_INFINITY_BUCKET = bucket("molten_infinity_bucket", MOLTEN_INFINITY);

    private static final ResourceLocation ETERNITY_FAMILY = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "eternity");
    private static final ResourceLocation ENDESTSHOT_FAMILY = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "endestshot");
    private static final ResourceLocation GAPING_VOID_ID = ResourceLocation.fromNamespaceAndPath("avaritia", "gaping_void");
    private static final ResourceLocation STARCHARGED_ID = ResourceLocation.fromNamespaceAndPath("silentgear", "starcharged");
    private static final String ENDESTSHOT_TAG = "sgex_endestshot";

    public static void setSlaughterAll(ItemStack stack, boolean enabled) {
        CompatReflection.setCustomBoolean(stack, "avaritia", "omnipotent_slaughter", enabled);
    }

    /** Calls the installed Avaritia's own configured infinity-sword area attack. */
    public static boolean annihilate(Player player, ItemStack stack) {
        if (player.level().isClientSide() || !ModList.get().isLoaded("avaritia")
                || player.getCooldowns().isOnCooldown(stack.getItem())) {
            return false;
        }
        try {
            Class<?> config = Class.forName("committee.nova.mods.avaritia.init.config.ModConfig");
            int range = ((ModConfigSpec.IntValue) config.getField("swordAttackRange").get(null)).get();
            int damage = ((ModConfigSpec.IntValue) config.getField("swordRangeDamage").get(null)).get();
            boolean lightning = ((ModConfigSpec.BooleanValue) config.getField("isSwordAttackLightning").get(null)).get();
            boolean slaughter = CompatReflection.getCustomBoolean(stack, "avaritia", "omnipotent_slaughter", false);
            Class<?> utils = Class.forName("committee.nova.mods.avaritia.util.ToolUtils");
            utils.getMethod("aoeAttack", Player.class, float.class, float.class, boolean.class, boolean.class)
                    .invoke(null, player, (float) range, (float) damage, slaughter, lightning);
            player.getCooldowns().addCooldown(stack.getItem(), 20);
            player.level().playSound(null, player.getOnPos(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 5.0F);
            return true;
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.error("Could not invoke Avaritia area attack", exception);
            return false;
        }
    }

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        GroupACompatDataComponents.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCKS.register(modEventBus);
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
        neoForgeEventBus.addListener(AvaritiaModule::onLivingDamage);
        neoForgeEventBus.addListener(AvaritiaModule::onEntityJoinLevel);
        neoForgeEventBus.addListener(AvaritiaModule::onProjectileImpact);
        neoForgeEventBus.addListener(AvaritiaModule::onBreakSpeed);
        neoForgeEventBus.addListener(AvaritiaModule::onAnvilUpdate);
        neoForgeEventBus.addListener(AvaritiaModule::onItemTooltip);
    }

    @Override
    public void initializeClient(IEventBus modEventBus) {
        try {
            Class<?> hook = Class.forName(
                    "hmjn023.sgex.module.compat.avaritia.AvaritiaWingRenderHook",
                    true,
                    AvaritiaModule.class.getClassLoader()
            );
            hook.getMethod("register", IEventBus.class).invoke(null, modEventBus);
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.error("Failed to initialize optional Avaritia client hooks", exception);
        }
    }

    private static void onLivingDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }

        // Omnipotence: invulnerable while using an Omnipotence tool/weapon
        if (victim.isUsingItem() && CoreEffectHandlers.effectiveTraitLevel(victim.getUseItem(), "omnipotence") > 0) {
            event.setNewDamage(0.0F);
            return;
        }

        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            ItemStack weapon = attacker.getMainHandItem();
            if (!OMNIPOTENCE_EXPLOSION.get()
                    && CoreEffectHandlers.effectiveTraitLevel(weapon, "omnipotence") > 0 && hasInfinityArmor(victim)) {
                boolean pvpAllowed = !(victim instanceof Player p)
                        || p.getServer() == null
                        || p.getServer().isPvpAllowed();
                if (pvpAllowed) {
                    OMNIPOTENCE_EXPLOSION.set(true);
                    try {
                        victim.level().explode(
                                attacker,
                                victim.getBlockX(),
                                victim.getBlockY(),
                                victim.getBlockZ(),
                                25.0F,
                                Level.ExplosionInteraction.MOB
                        );
                    } finally {
                        OMNIPOTENCE_EXPLOSION.remove();
                    }
                    victim.invulnerableTime = 0;
                    float lethal = Math.max(20.0F, event.getNewDamage());
                    victim.setHealth(Math.max(0.0F, victim.getHealth() - lethal));
                    if (victim.getHealth() <= 0.0F) {
                        victim.die(attacker.damageSources().genericKill());
                    }
                    event.setNewDamage(0.0F);
                    return;
                }
            }

            // Eternity Core Over-Grade EX offensive scaling
            int eternity = CoreEffectHandlers.level(weapon, ETERNITY_FAMILY);
            if (eternity > 0) {
                event.setNewDamage(event.getNewDamage() * (1.0F + 0.15F * eternity));
            }
        }

        // Eternity Core Over-Grade EX armor scaling
        int armorEternity = 0;
        for (ItemStack armor : victim.getArmorSlots()) {
            armorEternity += CoreEffectHandlers.level(armor, ETERNITY_FAMILY);
        }
        if (armorEternity > 0) {
            float reduction = Math.min(0.45F, 0.05F * armorEternity);
            event.setNewDamage(event.getNewDamage() * (1.0F - reduction));
        }
    }

    private static boolean hasInfinityArmor(LivingEntity entity) {
        for (ItemStack armor : entity.getArmorSlots()) {
            if (armor.isEmpty()) {
                continue;
            }
            if (CoreEffectHandlers.effectiveTraitLevel(armor, "transcendental") > 0) {
                return true;
            }
            Optional<ResourceLocation> id = CompatReflection.itemId(armor);
            if (id.isPresent()
                    && id.get().getNamespace().equals("avaritia")
                    && id.get().getPath().contains("infinity")) {
                return true;
            }
        }
        return false;
    }

    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof net.minecraft.world.entity.projectile.Projectile projectile)
                || !(projectile.getOwner() instanceof LivingEntity owner)) {
            return;
        }
        ItemStack weapon = projectile instanceof AbstractArrow arrow ? arrow.getWeaponItem() : null;
        if (weapon == null || weapon.isEmpty()) {
            weapon = owner.getMainHandItem();
        }
        if (!CoreHelper.hasCore(weapon, ENDESTSHOT_FAMILY)
                && CoreHelper.hasCore(owner.getOffhandItem(), ENDESTSHOT_FAMILY)) {
            weapon = owner.getOffhandItem();
        }
        if (CoreHelper.hasCore(weapon, ENDESTSHOT_FAMILY)) {
            projectile.addTag(ENDESTSHOT_TAG);
        }
    }

    private static void onProjectileImpact(ProjectileImpactEvent event) {
        var projectile = event.getProjectile();
        if (projectile.level().isClientSide() || !projectile.getTags().contains(ENDESTSHOT_TAG)) {
            return;
        }
        if (event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult entityHit
                && hmjn023.sgex.trait.SGEXTraitEventHandlers.isProjectileShieldBlocked(projectile, entityHit.getEntity())) {
            return;
        }
        projectile.removeTag(ENDESTSHOT_TAG);
        Vec3 pos = event.getRayTraceResult().getLocation();
        if (event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult entityHit
                && entityHit.getEntity() instanceof LivingEntity target) {
            var direction = target.getDirection();
            pos = target.position().add(direction.getStepX() * 0.25D,
                    direction.getStepY() * 0.25D, direction.getStepZ() * 0.25D);
        } else if (event.getRayTraceResult() instanceof net.minecraft.world.phys.BlockHitResult blockHit) {
            var block = blockHit.getBlockPos();
            var direction = blockHit.getDirection();
            pos = new Vec3(block.getX() + direction.getStepX() * 0.25D,
                    block.getY() + direction.getStepY() * 0.25D, block.getZ() + direction.getStepZ() * 0.25D);
        }
        if (projectile.getOwner() instanceof LivingEntity owner) {
            trySpawnGapingVoid(projectile.level(), pos, owner);
        }
        projectile.remove(Entity.RemovalReason.KILLED);
    }

    private static boolean trySpawnGapingVoid(Level level, Vec3 pos, Entity owner) {
        try {
            Optional<EntityType<?>> entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(GAPING_VOID_ID);
            if (entityType.isPresent()) {
                Entity voidEntity = entityType.get().create(level);
                if (voidEntity != null) {
                    voidEntity.setPos(pos.x, pos.y, pos.z);
                    if (owner instanceof LivingEntity living) {
                        try {
                            voidEntity.getClass().getMethod("setUser", LivingEntity.class).invoke(voidEntity, living);
                        } catch (ReflectiveOperationException ignored) {
                            // Optional setter varies across Avaritia forks.
                        }
                    }
                    return level.addFreshEntity(voidEntity);
                }
            }
            Class<?> voidClass = Class.forName(
                    "committee.nova.mods.avaritia.common.entity.GapingVoidEntity",
                    true,
                    AvaritiaModule.class.getClassLoader()
            );
            if (owner instanceof LivingEntity living) {
                Constructor<?> ctor = voidClass.getConstructor(Level.class, LivingEntity.class);
                Entity voidEntity = (Entity) ctor.newInstance(level, living);
                voidEntity.setPos(pos.x, pos.y, pos.z);
                return level.addFreshEntity(voidEntity);
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Re:Avaritia entity class absent or incompatible; fallback explosion handles impact.
        }
        return false;
    }

    private static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        int eternity = CoreEffectHandlers.level(event.getEntity().getMainHandItem(), ETERNITY_FAMILY);
        if (eternity > 0) {
            event.setNewSpeed(event.getNewSpeed() * (1.0F + 0.15F * eternity));
        }
    }

    private static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack gear = event.getLeft();
        ItemStack book = event.getRight();
        if (!CoreHelper.isSilentGearItem(gear) || !(book.getItem() instanceof EnchantedBookItem)) {
            return;
        }
        int eternity = CoreEffectHandlers.level(gear, ETERNITY_FAMILY);
        if (eternity <= 0) {
            return;
        }
        int maxStarcharged = Math.min(SGEXConfig.MAXIMUM_STARCHARGED_LEVEL.get(), 3 + eternity);
        ItemEnchantments stored = book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(
                gear.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY)
        );
        boolean changed = false;
        for (var entry : stored.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            if (!enchantment.unwrapKey().map(key -> key.location().equals(STARCHARGED_ID)).orElse(false)) {
                continue;
            }
            int current = merged.getLevel(enchantment);
            int incoming = entry.getIntValue();
            int combined = current == incoming ? current + 1 : Math.max(current, incoming);
            int capped = Math.min(maxStarcharged, combined);
            if (capped > current) {
                merged.set(enchantment, capped);
                changed = true;
            }
        }
        if (changed) {
            ItemStack output = gear.copy();
            output.set(DataComponents.ENCHANTMENTS, merged.toImmutable());
            event.setOutput(output);
            event.setCost(Math.max(5, event.getCost() + eternity * 5));
            event.setMaterialCost(1);
        }
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        int eternity = CoreEffectHandlers.level(stack, ETERNITY_FAMILY);
        if (eternity <= 0) {
            return;
        }
        int maxStarcharged = Math.min(SGEXConfig.MAXIMUM_STARCHARGED_LEVEL.get(), 3 + eternity);
        event.getToolTip().add(
                Component.translatable("tooltip.sgex.eternity_grade", eternity, maxStarcharged)
                        .withStyle(ChatFormatting.LIGHT_PURPLE)
        );
    }

    private static DeferredHolder<FluidType, FluidType> fluidType(String id, int temperature, int light) {
        return FLUID_TYPES.register(id, () -> new FluidType(FluidType.Properties.create()
                .density(3_000)
                .viscosity(6_000)
                .temperature(temperature)
                .lightLevel(light)));
    }

    private static DeferredHolder<Fluid, BaseFlowingFluid> flowing(
            String id,
            DeferredHolder<FluidType, FluidType> type,
            String sourceId,
            String flowingId
    ) {
        return FLUIDS.register(id, () -> new BaseFlowingFluid.Flowing(properties(type, sourceId, flowingId)));
    }

    private static DeferredHolder<Fluid, BaseFlowingFluid> source(
            String id,
            DeferredHolder<FluidType, FluidType> type,
            String sourceId,
            String flowingId
    ) {
        return FLUIDS.register(id, () -> new BaseFlowingFluid.Source(properties(type, sourceId, flowingId)));
    }

    private static BaseFlowingFluid.Properties properties(
            DeferredHolder<FluidType, FluidType> type,
            String sourceId,
            String flowingId
    ) {
        String bucketId = sourceId + "_bucket";
        return new BaseFlowingFluid.Properties(
                type,
                () -> FLUIDS.getEntries().stream()
                        .filter(entry -> entry.getId().getPath().equals(sourceId))
                        .findFirst().orElseThrow().get(),
                () -> FLUIDS.getEntries().stream()
                        .filter(entry -> entry.getId().getPath().equals(flowingId))
                        .findFirst().orElseThrow().get()
        ).block(() -> BLOCKS.getEntries().stream()
                .filter(entry -> entry.getId().getPath().equals(sourceId))
                .map(entry -> (LiquidBlock) entry.get())
                .findFirst().orElseThrow())
                .bucket(() -> ITEMS.getEntries().stream()
                        .filter(entry -> entry.getId().getPath().equals(bucketId))
                        .findFirst().orElseThrow().get());
    }

    private static DeferredHolder<Block, LiquidBlock> fluidBlock(
            String id,
            DeferredHolder<Fluid, BaseFlowingFluid> fluid
    ) {
        return BLOCKS.register(id, () -> new LiquidBlock(
                fluid.get(),
                BlockBehaviour.Properties.of().noCollission().strength(100.0F)
        ));
    }

    private static DeferredHolder<Item, Item> bucket(String id, DeferredHolder<Fluid, BaseFlowingFluid> fluid) {
        return ITEMS.register(id, () -> new BucketItem(fluid.get(), new Item.Properties()
                .craftRemainder(Items.BUCKET)
                .stacksTo(1)));
    }
}
