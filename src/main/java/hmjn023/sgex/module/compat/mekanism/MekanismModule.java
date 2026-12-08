package hmjn023.sgex.module.compat.mekanism;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.MekanismIMC;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.gear.IModuleHelper;
import mekanism.common.capabilities.radiation.item.RadiationShieldingHandler;
import mekanism.common.config.MekanismConfig;
import mekanism.common.content.gear.Module;
import mekanism.common.integration.energy.EnergyCompatUtils;
import mekanism.common.item.gear.ItemHazmatSuitArmor;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.StorageUtils;
import mekanism.common.util.UnitDisplayUtils.EnergyUnit;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Locale;
import java.util.function.LongSupplier;

public final class MekanismModule implements SGEXModule {
    private static final Logger LOGGER = LoggerFactory.getLogger("sgex");
    private static final ResourceLocation MEKANIC_FAMILY = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "mekanic");
    private static final ResourceLocation RADIATION_SHIELDING_FAMILY =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "radiation_shielding");
    private static final ResourceLocation SGEAR_GRAV_FLIGHT_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "sgear_grav_flight");
    private static final int MEKAPLATE_ENERGY_CAPACITY = 4_000_000;
    private static final int MEKAPLATE_TRANSFER_RATE = 100_000;
    private static final int MEKANIC_ARROW_ENERGY_COST = 200;

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, SGEX.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<MekanicProjectile>> MEKANIC_PROJECTILE =
            ENTITY_TYPES.register(
                    "mekanic_arrow",
                    () -> EntityType.Builder.<MekanicProjectile>of(MekanicProjectile::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(10)
                            .updateInterval(20)
                            .build("mekanic_arrow")
            );
    public static final DeferredHolder<Item, Item> MEKANIC_ARROW =
            ITEMS.register("mekanic_arrow", () -> new MekanicArrowItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MEKAPLATE_HELMET = armor("mekaplate_helmet", ArmorItem.Type.HELMET);
    public static final DeferredHolder<Item, Item> MEKAPLATE_CHESTPLATE = armor("mekaplate_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredHolder<Item, Item> MEKAPLATE_LEGGINGS = armor("mekaplate_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredHolder<Item, Item> MEKAPLATE_BOOTS = armor("mekaplate_boots", ArmorItem.Type.BOOTS);
    public static final DeferredHolder<Item, Item> MEKA_EDGE = ITEMS.register(
            "meka_edge",
            () -> new MekanismMekaEdgeItem(
                    IModuleHelper.INSTANCE.applyModuleContainerProperties(new Item.Properties()),
                    GearTypes.SWORD::get
            )
    );
    public static final DeferredHolder<Item, Item> MEKA_TOOL = ITEMS.register(
            "meka_tool",
            () -> new MekanismMekaEdgeItem(
                    IModuleHelper.INSTANCE.applyModuleContainerProperties(new Item.Properties()),
                    GearTypes.PAXEL::get
            )
    );
    public static final DeferredHolder<Item, Item> CATALYST_MEKA_EDGE = item("catalyst_meka_edge");
    public static final DeferredHolder<Item, Item> CATALYST_MEKA_TOOL = ITEMS.register(
            "catalyst_meka_tool",
            () -> new MekanicCoreItem(new Item.Properties(), GroupACompatCoreItem.Target.TOOL)
    );
    public static final DeferredHolder<Item, Item> CATALYST_MEKA_TANA = ITEMS.register(
            "catalyst_meka_tana",
            () -> new MekanicCoreItem(new Item.Properties(), GroupACompatCoreItem.Target.WEAPON)
    );
    public static final DeferredHolder<Item, Item> CATALYST_MEKA_BOW = ITEMS.register(
            "catalyst_meka_bow",
            () -> new MekanicCoreItem(new Item.Properties(), GroupACompatCoreItem.Target.RANGED)
    );
    public static final DeferredHolder<Item, Item> MEKANIC_CORE = ITEMS.register(
            "mekanic_core",
            () -> new MekanicCoreItem(new Item.Properties(), GroupACompatCoreItem.Target.ARMOR)
    );
    public static final DeferredHolder<Item, Item> CATALYST_MEKAPLATE_HELMET = ITEMS.register(
            "catalyst_mekaplate_helmet",
            () -> new MekanicCoreItem(new Item.Properties(), GroupACompatCoreItem.Target.HELMET)
    );
    public static final DeferredHolder<Item, Item> CATALYST_MEKAPLATE_CHESTPLATE = ITEMS.register(
            "catalyst_mekaplate_chestplate",
            () -> new MekanicCoreItem(new Item.Properties(), GroupACompatCoreItem.Target.CHESTPLATE)
    );
    public static final DeferredHolder<Item, Item> CATALYST_MEKAPLATE_LEGGINGS = ITEMS.register(
            "catalyst_mekaplate_leggings",
            () -> new MekanicCoreItem(new Item.Properties(), GroupACompatCoreItem.Target.LEGGINGS)
    );
    public static final DeferredHolder<Item, Item> CATALYST_MEKAPLATE_BOOTS = ITEMS.register(
            "catalyst_mekaplate_boots",
            () -> new MekanicCoreItem(new Item.Properties(), GroupACompatCoreItem.Target.BOOTS)
    );
    public static final DeferredHolder<Item, Item> RADIATION_SHIELDING_CORE = ITEMS.register(
            "radiation_shielding_core",
            () -> new GroupACompatCoreItem(new Item.Properties(), "radiation_shielding", 1, GroupACompatCoreItem.Target.ARMOR)
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        GroupACompatDataComponents.register(modEventBus);
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(MekanismModule::onInterModEnqueue);
        modEventBus.addListener(MekanismModule::registerCapabilities);
        neoForgeEventBus.addListener(MekanismModule::onPlayerTick);
        neoForgeEventBus.addListener(MekanismModule::onItemAttributeModifiers);
        neoForgeEventBus.addListener(MekanismModule::onDamagePre);
        neoForgeEventBus.addListener(MekanismModule::onDamagePost);
        neoForgeEventBus.addListener(MekanismModule::onBreakSpeed);
        neoForgeEventBus.addListener(MekanismModule::onBlockBreak);
        neoForgeEventBus.addListener(MekanismModule::onItemTooltip);
        neoForgeEventBus.addListener(MekanismModule::onGetProjectile);
        neoForgeEventBus.addListener(MekanismModule::onArrowLoose);
        neoForgeEventBus.addListener(MekanismModule::onUseItemTick);
        neoForgeEventBus.addListener(MekanismModule::onEntityJoinLevel);
    }

    @Override
    public void initializeClient(IEventBus modEventBus) {
        invokeClientHook("hmjn023.sgex.module.compat.mekanism.MekanismArmorRenderHook");
        try {
            Class<?> hook = Class.forName(
                    "hmjn023.sgex.module.compat.mekanism.MekanismClientHooks",
                    true,
                    MekanismModule.class.getClassLoader()
            );
            hook.getMethod("register", IEventBus.class).invoke(null, modEventBus);
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.error("Failed to initialize optional Mekanism entity renderers", exception);
        }
    }

    private static void invokeClientHook(String className) {
        try {
            Class<?> hook = Class.forName(className, true, MekanismModule.class.getClassLoader());
            hook.getMethod("register").invoke(null);
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.error("Failed to initialize optional Mekanism client hooks", exception);
        }
    }

    private static DeferredHolder<Item, Item> item(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    private static DeferredHolder<Item, Item> armor(String id, ArmorItem.Type type) {
        java.util.function.Supplier<GearType> gearTypeSupplier = switch (type) {
            case HELMET -> GearTypes.HELMET::get;
            case CHESTPLATE -> GearTypes.CHESTPLATE::get;
            case LEGGINGS -> GearTypes.LEGGINGS::get;
            case BOOTS -> GearTypes.BOOTS::get;
            default -> GearTypes.ARMOR::get;
        };
        return ITEMS.register(id, () -> new MekanismMekaPlateArmorItem(
                ArmorMaterials.NETHERITE,
                type,
                gearTypeSupplier,
                IModuleHelper.INSTANCE.applyModuleContainerProperties(new Item.Properties().stacksTo(1))
        ));
    }

    private static void onInterModEnqueue(InterModEnqueueEvent event) {
        MekanismIMC.addModuleContainer(MEKAPLATE_HELMET.get(), MekanismIMC.ADD_MEKA_SUIT_HELMET_MODULES);
        MekanismIMC.addModuleContainer(MEKAPLATE_CHESTPLATE.get(), MekanismIMC.ADD_MEKA_SUIT_BODYARMOR_MODULES);
        MekanismIMC.addModuleContainer(MEKAPLATE_LEGGINGS.get(), MekanismIMC.ADD_MEKA_SUIT_PANTS_MODULES);
        MekanismIMC.addModuleContainer(MEKAPLATE_BOOTS.get(), MekanismIMC.ADD_MEKA_SUIT_BOOTS_MODULES);
        MekanismIMC.addModuleContainer(MEKA_EDGE.get(), MekanismIMC.ADD_MEKA_TOOL_MODULES);
        MekanismIMC.addModuleContainer(MEKA_TOOL.get(), MekanismIMC.ADD_MEKA_TOOL_MODULES);

        for (Item candidate : BuiltInRegistries.ITEM) {
            if (candidate instanceof GearItem gearItem && !isOwnEnergyItem(candidate)) {
                GearType type = gearItem.getGearType();
                if (type.matches(GearTypes.HELMET.get())) {
                    MekanismIMC.addModuleContainer(candidate, MekanismIMC.ADD_MEKA_SUIT_HELMET_MODULES);
                } else if (type.matches(GearTypes.CHESTPLATE.get())) {
                    MekanismIMC.addModuleContainer(candidate, MekanismIMC.ADD_MEKA_SUIT_BODYARMOR_MODULES);
                } else if (type.matches(GearTypes.LEGGINGS.get())) {
                    MekanismIMC.addModuleContainer(candidate, MekanismIMC.ADD_MEKA_SUIT_PANTS_MODULES);
                } else if (type.matches(GearTypes.BOOTS.get())) {
                    MekanismIMC.addModuleContainer(candidate, MekanismIMC.ADD_MEKA_SUIT_BOOTS_MODULES);
                } else if (type.matches(GearTypes.HARVEST_TOOL.get())
                        || type.matches(GearTypes.TOOL.get())
                        || type.matches(GearTypes.WEAPON.get())
                        || type.matches(GearTypes.RANGED_WEAPON.get())) {
                    MekanismIMC.addModuleContainer(candidate, MekanismIMC.ADD_MEKA_TOOL_MODULES);
                }
            }
        }
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        LongSupplier armorBaseCapacity = () -> EnergyUnit.FORGE_ENERGY.convertFrom(MEKAPLATE_ENERGY_CAPACITY);
        LongSupplier armorBaseRate = () -> EnergyUnit.FORGE_ENERGY.convertFrom(MEKAPLATE_TRANSFER_RATE);

        registerMekaPlateCapabilities(event, MEKAPLATE_HELMET.get(), ArmorItem.Type.HELMET, armorBaseCapacity, armorBaseRate);
        registerMekaPlateCapabilities(event, MEKAPLATE_CHESTPLATE.get(), ArmorItem.Type.CHESTPLATE, armorBaseCapacity, armorBaseRate);
        registerMekaPlateCapabilities(event, MEKAPLATE_LEGGINGS.get(), ArmorItem.Type.LEGGINGS, armorBaseCapacity, armorBaseRate);
        registerMekaPlateCapabilities(event, MEKAPLATE_BOOTS.get(), ArmorItem.Type.BOOTS, armorBaseCapacity, armorBaseRate);

        event.registerItem(
                mekanism.common.capabilities.Capabilities.FLUID.item(),
                (stack, context) -> new MekanismFluidAndChemicalHandlers.NutritionalPasteFluidHandler(stack),
                MEKAPLATE_HELMET.get()
        );
        event.registerItem(
                mekanism.common.capabilities.Capabilities.CHEMICAL.item(),
                (stack, context) -> new MekanismFluidAndChemicalHandlers.JetpackHydrogenHandler(stack),
                MEKAPLATE_CHESTPLATE.get()
        );

        EnergyCompatUtils.registerItemCapabilities(
                event,
                MEKA_EDGE.get(),
                (stack, context) -> new MekanismStrictEnergyHandler(
                        stack,
                        () -> EnergyUnit.FORGE_ENERGY.convertFrom(SGEXConfig.KONDENSATOR_ENERGY_CAPACITY.get()),
                        () -> EnergyUnit.FORGE_ENERGY.convertFrom(SGEXConfig.KONDENSATOR_TRANSFER_RATE.get())
                )
        );
        EnergyCompatUtils.registerItemCapabilities(
                event,
                MEKA_TOOL.get(),
                (stack, context) -> new MekanismStrictEnergyHandler(
                        stack,
                        () -> EnergyUnit.FORGE_ENERGY.convertFrom(SGEXConfig.KONDENSATOR_ENERGY_CAPACITY.get()),
                        () -> EnergyUnit.FORGE_ENERGY.convertFrom(SGEXConfig.KONDENSATOR_TRANSFER_RATE.get())
                )
        );

        event.registerItem(
                Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new GroupACompatEnergyStorage(stack, MEKAPLATE_ENERGY_CAPACITY, MEKAPLATE_TRANSFER_RATE),
                MEKANIC_CORE.get(),
                CATALYST_MEKAPLATE_HELMET.get(),
                CATALYST_MEKAPLATE_CHESTPLATE.get(),
                CATALYST_MEKAPLATE_LEGGINGS.get(),
                CATALYST_MEKAPLATE_BOOTS.get(),
                CATALYST_MEKA_TOOL.get(),
                CATALYST_MEKA_TANA.get(),
                CATALYST_MEKA_BOW.get()
        );

        for (Item candidate : BuiltInRegistries.ITEM) {
            if (candidate instanceof GearItem gearItem && !isOwnEnergyItem(candidate)) {
                EnergyCompatUtils.registerItemCapabilities(
                        event,
                        candidate,
                        (stack, context) -> CoreHelper.hasCore(stack, MEKANIC_FAMILY)
                                ? new MekanismStrictEnergyHandler(stack, armorBaseCapacity, armorBaseRate)
                                : null
                );
                ArmorItem.Type armorType = toArmorType(gearItem.getGearType());
                if (armorType != null) {
                    event.registerItem(
                            mekanism.common.capabilities.Capabilities.RADIATION_SHIELDING,
                            (stack, context) -> (CoreHelper.hasCore(stack, RADIATION_SHIELDING_FAMILY)
                                    || (CoreHelper.hasCore(stack, MEKANIC_FAMILY)
                                    && IModuleHelper.INSTANCE.isEnabled(stack, MekanismModules.RADIATION_SHIELDING_UNIT)))
                                    ? RadiationShieldingHandler.create(ItemHazmatSuitArmor.getShieldingByArmor(armorType))
                                    : null,
                            candidate
                    );
                    if (armorType == ArmorItem.Type.HELMET) {
                        event.registerItem(
                                mekanism.common.capabilities.Capabilities.FLUID.item(),
                                (stack, context) -> CoreHelper.hasCore(stack, MEKANIC_FAMILY)
                                        ? new MekanismFluidAndChemicalHandlers.NutritionalPasteFluidHandler(stack)
                                        : null,
                                candidate
                        );
                    } else if (armorType == ArmorItem.Type.CHESTPLATE) {
                        event.registerItem(
                                mekanism.common.capabilities.Capabilities.CHEMICAL.item(),
                                (stack, context) -> CoreHelper.hasCore(stack, MEKANIC_FAMILY)
                                        ? new MekanismFluidAndChemicalHandlers.JetpackHydrogenHandler(stack)
                                        : null,
                                candidate
                        );
                    }
                }
            }
        }
    }

    private static void registerMekaPlateCapabilities(
            RegisterCapabilitiesEvent event,
            Item item,
            ArmorItem.Type armorType,
            LongSupplier armorBaseCapacity,
            LongSupplier armorBaseRate
    ) {
        EnergyCompatUtils.registerItemCapabilities(
                event,
                item,
                (stack, context) -> new MekanismStrictEnergyHandler(stack, armorBaseCapacity, armorBaseRate)
        );
        event.registerItem(
                mekanism.common.capabilities.Capabilities.RADIATION_SHIELDING,
                (stack, context) -> (IModuleHelper.INSTANCE.isEnabled(stack, MekanismModules.RADIATION_SHIELDING_UNIT)
                        || CoreHelper.hasCore(stack, RADIATION_SHIELDING_FAMILY))
                        ? RadiationShieldingHandler.create(ItemHazmatSuitArmor.getShieldingByArmor(armorType))
                        : null,
                item
        );
    }

    private static ArmorItem.Type toArmorType(GearType gearType) {
        if (gearType.matches(GearTypes.HELMET.get())) {
            return ArmorItem.Type.HELMET;
        }
        if (gearType.matches(GearTypes.CHESTPLATE.get())) {
            return ArmorItem.Type.CHESTPLATE;
        }
        if (gearType.matches(GearTypes.LEGGINGS.get())) {
            return ArmorItem.Type.LEGGINGS;
        }
        if (gearType.matches(GearTypes.BOOTS.get())) {
            return ArmorItem.Type.BOOTS;
        }
        return null;
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        for (ItemStack armor : player.getInventory().armor) {
            tickMekanicGear(armor, player);
        }
        tickMekanicGear(player.getMainHandItem(), player);
        tickMekanicGear(player.getOffhandItem(), player);
    }

    private static void tickMekanicGear(ItemStack stack, Player player) {
        if (stack.isEmpty()
                || stack.getItem() instanceof MekanismMekaPlateArmorItem
                || stack.getItem() instanceof MekanismMekaEdgeItem) {
            return;
        }
        if (!CoreHelper.hasCore(stack, MEKANIC_FAMILY)) {
            return;
        }
        IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(stack);
        if (container != null) {
            for (IModule<?> module : container.modules()) {
                if (module instanceof Module<?> concrete) {
                    concrete.tick(container, stack, player);
                }
            }
        }
    }

    private static void onItemAttributeModifiers(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()
                || stack.getItem() instanceof MekanismMekaPlateArmorItem
                || stack.getItem() instanceof MekanismMekaEdgeItem) {
            return;
        }
        if (!CoreHelper.hasCore(stack, MEKANIC_FAMILY)) {
            return;
        }
        IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(stack);
        if (container == null) {
            return;
        }
        for (IModule<?> module : container.modules()) {
            if (module.isEnabled()) {
                adjustModuleAttributes(module, event);
            }
        }
        if (stack.getItem() instanceof GearItem gearItem && gearItem.getGearType().matches(GearTypes.CHESTPLATE.get())) {
            IModule<?> grav = container.getIfEnabled(MekanismModules.GRAVITATIONAL_MODULATING_UNIT);
            if (grav != null && (!MekanismConfig.gear.isLoaded()
                    || grav.hasEnoughEnergy(stack, MekanismConfig.gear.mekaSuitEnergyUsageGravitationalModulation))) {
                event.addModifier(
                        NeoForgeMod.CREATIVE_FLIGHT,
                        new AttributeModifier(
                                SGEAR_GRAV_FLIGHT_MODIFIER_ID,
                                1.0D,
                                AttributeModifier.Operation.ADD_VALUE
                        ),
                        EquipmentSlotGroup.CHEST
                );
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <MODULE extends ICustomModule<MODULE>> void adjustModuleAttributes(
            IModule<MODULE> module,
            ItemAttributeModifierEvent event
    ) {
        module.getCustomInstance().adjustAttributes(module, event);
    }

    private static boolean isOwnEnergyItem(Item item) {
        return item == MEKAPLATE_HELMET.get()
                || item == MEKAPLATE_CHESTPLATE.get()
                || item == MEKAPLATE_LEGGINGS.get()
                || item == MEKAPLATE_BOOTS.get()
                || item == MEKA_EDGE.get()
                || item == MEKA_TOOL.get();
    }

    public static boolean isMekaToolOrEdge(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() == MEKA_EDGE.get() || stack.getItem() == MEKA_TOOL.get());
    }

    public static boolean isMekaHelmet(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == MEKAPLATE_HELMET.get()) {
            return true;
        }
        return stack.getItem() instanceof GearItem gearItem
                && gearItem.getGearType().matches(GearTypes.HELMET.get())
                && CoreHelper.hasCore(stack, MEKANIC_FAMILY);
    }

    public static boolean isMekaArmorStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof MekanismMekaPlateArmorItem) {
            return true;
        }
        return stack.getItem() instanceof GearItem gearItem
                && gearItem.getGearType().isArmor()
                && CoreHelper.hasCore(stack, MEKANIC_FAMILY);
    }

    public static boolean isMekanicCoreAllowed(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof MekanismMekaPlateArmorItem
                || stack.getItem() instanceof MekanismMekaEdgeItem) {
            return true;
        }
        if (stack.getItem() instanceof GearItem) {
            return CoreHelper.hasCore(stack, MEKANIC_FAMILY);
        }
        return true;
    }

    private static boolean isMekaArmor(ItemStack stack) {
        Item item = stack.getItem();
        return item == MEKAPLATE_HELMET.get()
                || item == MEKAPLATE_CHESTPLATE.get()
                || item == MEKAPLATE_LEGGINGS.get()
                || item == MEKAPLATE_BOOTS.get()
                || CoreHelper.hasCore(stack, MEKANIC_FAMILY);
    }

    private static boolean isRadiationDamage(LivingDamageEvent.Pre event) {
        String damageType = event.getSource().getMsgId().toLowerCase(Locale.ROOT);
        if (damageType.contains("radiation")) {
            return true;
        }
        return CompatReflection.damageTypeId(event.getSource())
                .map(id -> id.getPath().toLowerCase(Locale.ROOT).contains("radiation"))
                .orElse(false);
    }

    private static void onDamagePre(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }

        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            ItemStack weapon = attacker.getMainHandItem();
            if (isMekaToolOrEdge(weapon)) {
                var energy = weapon.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy != null && energy.getEnergyStored() > 0) {
                    MekaEdgeItem.Mode mode = MekaEdgeItem.getMode(weapon);
                    int cost = mode == MekaEdgeItem.Mode.EXTENDED ? 50 : 20;
                    if (energy.extractEnergy(cost, false) >= cost) {
                        event.setNewDamage(event.getNewDamage() * mode.damageMultiplier());
                    }
                }
            } else if (CoreHelper.hasCore(weapon, MEKANIC_FAMILY)) {
                IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(weapon);
                if (container != null) {
                    IModule<?> amp = container.getIfEnabled(MekanismModules.ATTACK_AMPLIFICATION_UNIT);
                    if (amp != null && amp.getCustomInstance() instanceof mekanism.common.content.gear.mekatool.ModuleAttackAmplificationUnit unit) {
                        int bonus = unit.getDamage();
                        var energy = weapon.getCapability(Capabilities.EnergyStorage.ITEM);
                        if (bonus > 0 && energy != null && energy.extractEnergy(Math.max(20, bonus * 10), false) > 0) {
                            event.setNewDamage(event.getNewDamage() + bonus);
                        }
                    }
                }
            }
        }

        if (isRadiationDamage(event)) {
            for (ItemStack armor : event.getEntity().getArmorSlots()) {
                if (CoreHelper.hasCore(armor, RADIATION_SHIELDING_FAMILY)
                        || IModuleHelper.INSTANCE.isEnabled(armor, MekanismModules.RADIATION_SHIELDING_UNIT)) {
                    event.setNewDamage(0.0F);
                    return;
                }
                if (CoreHelper.hasCore(armor, MEKANIC_FAMILY)) {
                    var energy = armor.getCapability(Capabilities.EnergyStorage.ITEM);
                    if (energy != null && energy.extractEnergy(100, false) == 100) {
                        event.setNewDamage(0.0F);
                        return;
                    }
                }
            }
        }

        float remaining = absorbWithModules(event.getEntity(), event.getSource(), event.getNewDamage());

        if (SGEXConfig.MEKAPLATE_USE_SHIELD.get() && remaining > 0.0F) {
            for (ItemStack armor : event.getEntity().getArmorSlots()) {
                if (!isMekaArmor(armor)) {
                    continue;
                }
                var energy = armor.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy != null && energy.extractEnergy(200, false) == 200) {
                    remaining = Math.max(0.0F, remaining - 2.0F);
                }
            }
        }
        event.setNewDamage(remaining);
    }

    private static float absorbWithModules(LivingEntity entity, DamageSource source, float damage) {
        if (damage <= 0.0F) {
            return damage;
        }
        float remaining = damage;
        for (ItemStack armor : entity.getArmorSlots()) {
            if (!isMekaArmor(armor)) {
                continue;
            }
            IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(armor);
            IEnergyContainer energy = StorageUtils.getEnergyContainer(armor, 0);
            if (container == null || energy == null || energy.isEmpty()) {
                continue;
            }
            for (IModule<?> module : container.modules()) {
                if (!module.isEnabled()) {
                    continue;
                }
                ICustomModule.ModuleDamageAbsorbInfo info = getDamageAbsorbInfo(module, source);
                if (info == null) {
                    continue;
                }
                float ratio = Math.min(1.0F, Math.max(0.0F, info.absorptionRatio().getAsFloat()));
                long energyPerDamage = info.energyCost().getAsLong();
                if (ratio <= 0.0F || energyPerDamage <= 0L) {
                    continue;
                }
                float maxAbsorb = remaining * ratio;
                long needed = Math.max(1L, Math.round(maxAbsorb * energyPerDamage));
                long extracted = energy.extract(needed, Action.EXECUTE, AutomationType.MANUAL);
                if (extracted > 0L) {
                    float absorbed = Math.min(maxAbsorb, (float) extracted / (float) energyPerDamage);
                    remaining = Math.max(0.0F, remaining - absorbed);
                    if (remaining <= 0.0F) {
                        return 0.0F;
                    }
                }
            }
        }
        return remaining;
    }

    @SuppressWarnings("unchecked")
    private static <MODULE extends ICustomModule<MODULE>> ICustomModule.ModuleDamageAbsorbInfo getDamageAbsorbInfo(
            IModule<MODULE> module,
            DamageSource source
    ) {
        return module.getCustomInstance().getDamageAbsorbInfo(module, source);
    }

    private static void onDamagePost(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        for (ItemStack armor : event.getEntity().getArmorSlots()) {
            if (!CoreHelper.hasCore(armor, MEKANIC_FAMILY) || !armor.isDamaged()) {
                continue;
            }
            var energy = armor.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy != null && energy.extractEnergy(100, false) == 100) {
                armor.setDamageValue(Math.max(0, armor.getDamageValue() - 1));
            }
        }
    }

    private static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack held = event.getEntity().getMainHandItem();
        if (isMekaToolOrEdge(held)) {
            var energy = held.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy != null && energy.getEnergyStored() > 0) {
                event.setNewSpeed(event.getNewSpeed() * MekaEdgeItem.getMode(held).miningMultiplier());
            }
            return;
        }
        if (CoreHelper.hasCore(held, MEKANIC_FAMILY)) {
            IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(held);
            if (container != null) {
                IModule<?> exc = container.getIfEnabled(MekanismModules.EXCAVATION_ESCALATION_UNIT);
                if (exc != null && exc.getCustomInstance() instanceof mekanism.common.content.gear.mekatool.ModuleExcavationEscalationUnit unit) {
                    var energy = held.getCapability(Capabilities.EnergyStorage.ITEM);
                    if (energy != null && energy.getEnergyStored() > 0) {
                        event.setNewSpeed(Math.max(event.getNewSpeed(), unit.getEfficiency()));
                    }
                }
            }
        }
    }

    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        ItemStack held = event.getPlayer().getMainHandItem();
        if (!isMekaToolOrEdge(held) && !CoreHelper.hasCore(held, MEKANIC_FAMILY)) {
            return;
        }
        var energy = held.getCapability(Capabilities.EnergyStorage.ITEM);
        if (energy != null) {
            energy.extractEnergy(10, false);
        }
    }

    private static boolean isMekanicRangedWeapon(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof GearItem gearItem
                && gearItem.getGearType().matches(GearTypes.RANGED_WEAPON.get())
                && CoreHelper.hasCore(stack, MEKANIC_FAMILY);
    }

    private static void onGetProjectile(LivingGetProjectileEvent event) {
        ItemStack bow = event.getProjectileWeaponItemStack();
        if (!isMekanicRangedWeapon(bow)) {
            return;
        }
        var energy = bow.getCapability(Capabilities.EnergyStorage.ITEM);
        if (energy == null || energy.getEnergyStored() < MEKANIC_ARROW_ENERGY_COST) {
            return;
        }
        if (event.getProjectileItemStack().isEmpty() || MekaWeaponsBridge.hasEnergyArrowModule(bow)) {
            event.setProjectileItemStack(new ItemStack(MEKANIC_ARROW.get()));
        }
    }

    private static void onArrowLoose(ArrowLooseEvent event) {
        ItemStack bow = event.getBow();
        if (!isMekanicRangedWeapon(bow) || event.getLevel().isClientSide()) {
            return;
        }
        var energy = bow.getCapability(Capabilities.EnergyStorage.ITEM);
        if (energy == null || energy.extractEnergy(MEKANIC_ARROW_ENERGY_COST, false) < MEKANIC_ARROW_ENERGY_COST) {
            return;
        }
        int drawTicks = MekaWeaponsBridge.getDrawSpeedTicks(bow);
        if (drawTicks < 20 && event.getCharge() >= drawTicks) {
            event.setCharge(Math.max(event.getCharge(), 20));
        }
    }

    private static void onUseItemTick(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        ItemStack bow = event.getItem();
        if (!isMekanicRangedWeapon(bow) || !MekaWeaponsBridge.hasAutoFireModule(bow)) {
            return;
        }
        int useDuration = bow.getUseDuration(player);
        int elapsed = useDuration - event.getDuration();
        if (elapsed >= MekaWeaponsBridge.getDrawSpeedTicks(bow)) {
            var hand = player.getUsedItemHand();
            player.releaseUsingItem();
            bow.use(player.level(), player, hand);
        }
    }

    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof MekanicProjectile projectile)) {
            return;
        }
        if (!(projectile.getOwner() instanceof LivingEntity shooter)) {
            return;
        }
        ItemStack bow = shooter.getMainHandItem();
        if (!isMekanicRangedWeapon(bow)) {
            bow = shooter.getOffhandItem();
        }
        if (!isMekanicRangedWeapon(bow)) {
            return;
        }
        double bonus = MekaWeaponsBridge.getAttackAmplifierBonus(bow);
        IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(bow);
        if (container != null) {
            IModule<?> amp = container.getIfEnabled(MekanismModules.ATTACK_AMPLIFICATION_UNIT);
            if (amp != null && amp.getCustomInstance() instanceof mekanism.common.content.gear.mekatool.ModuleAttackAmplificationUnit unit) {
                bonus = Math.max(bonus, unit.getDamage() * 0.5D);
            }
        }
        if (bonus > 0.0D) {
            projectile.setBaseDamage(projectile.getBaseDamage() + bonus);
        }
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof MekanismMekaPlateArmorItem || isMekaToolOrEdge(stack)) {
            return;
        }
        if (!isMekaArmor(stack)) {
            return;
        }
        var fe = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (fe != null) {
            event.getToolTip().add(Component.literal("FE: " + fe.getEnergyStored() + " / " + fe.getMaxEnergyStored())
                    .withStyle(ChatFormatting.AQUA));
        } else {
            int energy = stack.getOrDefault(GroupACompatDataComponents.ENERGY.get(), 0);
            event.getToolTip().add(Component.literal("FE: " + energy + " / " + MEKAPLATE_ENERGY_CAPACITY)
                    .withStyle(ChatFormatting.AQUA));
        }
        IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(stack);
        if (container != null && container.installedCount() > 0) {
            event.getToolTip().add(Component.literal("Mekanism Modules: " + container.installedCount())
                    .withStyle(ChatFormatting.GRAY));
        } else {
            List<String> modules = stack.getOrDefault(GroupACompatDataComponents.MEKANISM_MODULES.get(), List.of());
            if (!modules.isEmpty()) {
                event.getToolTip().add(Component.literal("Mekanism Modules: " + modules.size())
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
