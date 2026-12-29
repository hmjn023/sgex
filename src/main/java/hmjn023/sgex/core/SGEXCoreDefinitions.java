package hmjn023.sgex.core;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

public final class SGEXCoreDefinitions {
    public static final ResourceLocation EMBOSSMENT_CORE_ID = id("embossment_core");
    public static final ResourceLocation CELESTIAL_CORE_ID = id("celestial_core");
    public static final ResourceLocation EMBOSSMENT_FAMILY = id("embossment");
    public static final ResourceLocation EVOLVED_FAMILY = id("evolved");
    public static final ResourceLocation ALTERATIVE_FAMILY = id("alterative");

    private static final AtomicBoolean INITIALIZED = new AtomicBoolean();
    private static volatile Map<ResourceLocation, CoreDefinition> definitions = Map.of();

    private SGEXCoreDefinitions() {
    }

    public static synchronized void init() {
        if (!INITIALIZED.compareAndSet(false, true)) {
            return;
        }

        Map<ResourceLocation, CoreDefinition> map = new LinkedHashMap<>();
        add(map, "embossment_core", "embossment", 1, 1, true, true, true, SGEXCoreDefinitions::isGear);
        add(map, "draconium_evolved_core", "evolved", 1, 4, true, true, false, SGEXCoreDefinitions::isGear);
        add(map, "wyvern_evolved_core", "evolved", 2, 4, true, true, false, SGEXCoreDefinitions::isGear);
        add(map, "draconic_evolved_core", "evolved", 3, 4, true, true, false, SGEXCoreDefinitions::isGear);
        add(map, "chaotic_evolved_core", "evolved", 4, 4, true, true, false, SGEXCoreDefinitions::isGear);
        add(map, "inject_core", "inject", 1, 1, true, true, false, SGEXCoreDefinitions::isGear);
        add(map, "radiation_shielding_core", "radiation_shielding", 1, 1, true, true, false,
                SGEXCoreDefinitions::isArmor);
        add(map, "mekanic_core", "mekanic", 1, 1, true, true, false, SGEXCoreDefinitions::isArmor);
        add(map, "catalyst_mekaplate_helmet", "mekanic", 1, 1, true, true, false, SGEXCoreDefinitions::isHelmet);
        add(map, "catalyst_mekaplate_chestplate", "mekanic", 1, 1, true, true, false, SGEXCoreDefinitions::isChestplate);
        add(map, "catalyst_mekaplate_leggings", "mekanic", 1, 1, true, true, false, SGEXCoreDefinitions::isLeggings);
        add(map, "catalyst_mekaplate_boots", "mekanic", 1, 1, true, true, false, SGEXCoreDefinitions::isBoots);
        add(map, "catalyst_meka_tool", "mekanic", 1, 1, true, true, false, SGEXCoreDefinitions::isHarvestToolOrWeapon);
        add(map, "catalyst_meka_tana", "mekanic", 1, 1, true, true, false, SGEXCoreDefinitions::isMeleeWeapon);
        add(map, "catalyst_meka_bow", "mekanic", 1, 1, true, true, false, SGEXCoreDefinitions::isRangedWeapon);
        add(map, "overload_core", "overload", 1, 1, false, false, false, SGEXCoreDefinitions::isGear);
        add(map, "override_core", "override", 1, 1, false, false, false, SGEXCoreDefinitions::isGear);
        add(map, "reactive_core", "reactive", 1, 1, true, true, false, SGEXCoreDefinitions::isGear);
        add(map, "alterative_core", "alterative", 1, 3, true, true, false, SGEXCoreDefinitions::isArmor);
        add(map, ArcaneArmorCore.ITEM_PATH, ArcaneArmorCore.FAMILY_PATH, 1, 1, true, true, false,
                SGEXCoreDefinitions::isArmor);
        add(map, "psionizing_radiation_core", "psionizing_radiation", 1, 1, true, true, false,
                SGEXCoreDefinitions::isGear);
        addForeign(map, ResourceLocation.fromNamespaceAndPath("psi", "cad_socket_basic"),
                "socket", 1, 5, true, true, false, SGEXCoreDefinitions::isGear);
        add(map, "sensor_core", "sensor", 1, 1, true, true, false, SGEXCoreDefinitions::isHelmet);
        add(map, "cardboard_core", "cardboard", 1, 1, true, true, false, SGEXCoreDefinitions::isArmor);
        add(map, "modem_core", "modem", 1, 1, true, true, false, SGEXCoreDefinitions::isChestplate);
        add(map, "celestial_core", "celestial", 1, 1, true, true, false, SGEXCoreDefinitions::isBoots);
        addForeign(map, ResourceLocation.fromNamespaceAndPath("avaritia", "endest_pearl"),
                "endestshot", 1, 1, true, true, false, SGEXCoreDefinitions::isRangedWeapon);
        add(map, "nectar_core", "nectar", 1, 4, true, true, false, SGEXCoreDefinitions::isArmor);
        add(map, "eternity_core", "eternity", 1, 3, true, true, false, SGEXCoreDefinitions::isGear);
        add(map, "konpaku_core", "konpaku", 1, 1, false, false, false, SGEXCoreDefinitions::isGear);
        add(map, "koshirae_core", "koshirae", 1, 1, true, true, false, SGEXCoreDefinitions::isGear);
        add(map, "hidden_proud_core", "hidden_proud", 1, 1, true, true, false, SGEXCoreDefinitions::isGear);
        add(map, "ahrim_core", "ahrim", 1, 1, true, true, false, SGEXCoreDefinitions::isHelmet);
        add(map, "dharok_core", "dharok", 1, 1, true, true, false, SGEXCoreDefinitions::isHelmet);
        add(map, "guthan_core", "guthan", 1, 1, true, true, false, SGEXCoreDefinitions::isHelmet);
        add(map, "torag_core", "torag", 1, 1, true, true, false, SGEXCoreDefinitions::isHelmet);
        add(map, "verac_core", "verac", 1, 1, true, true, false, SGEXCoreDefinitions::isHelmet);
        add(map, "karil_core", "karil", 1, 1, true, true, false, SGEXCoreDefinitions::isHelmet);
        add(map, "abyssal_core", "abyssal", 1, 1, true, true, false, SGEXCoreDefinitions::isHelmet);
        add(map, "infernal_core", "infernal", 1, 1, true, true, false, SGEXCoreDefinitions::isChestplate);
        add(map, "gravity_core", "gravity", 1, 1, true, true, false, SGEXCoreDefinitions::isLeggings);
        add(map, "hurricane_core", "hurricane", 1, 1, true, true, false, SGEXCoreDefinitions::isBoots);
        add(map, "dark_cluster_core", "cluster", 1, 2, true, true, false, SGEXCoreDefinitions::isHarvestToolOrWeapon);
        add(map, "red_cluster_core", "cluster", 2, 2, true, true, false, SGEXCoreDefinitions::isHarvestToolOrWeapon);
        add(map, "fantasy_ending_damage_core", "fantasy_ending_damage", 1, 5, true, true, false,
                SGEXCoreDefinitions::isNonArmorGear);
        add(map, "fade_power_core", "fade_power", 1, 5, true, true, false, SGEXCoreDefinitions::isNonArmorGear);
        add(map, "runic_shield_core", "runic_shield", 1, 1, true, true, false, SGEXCoreDefinitions::isArmor);
        add(map, "last_stand_core", "last_stand", 1, 1, true, true, false, SGEXCoreDefinitions::isArmor);

        definitions = Map.copyOf(map);
    }

    public static Map<ResourceLocation, CoreDefinition> all() {
        init();
        return definitions;
    }

    public static Optional<CoreDefinition> get(ResourceLocation coreId) {
        return Optional.ofNullable(all().get(coreId));
    }

    public static Optional<CoreDefinition> forStack(ItemStack coreStack) {
        if (coreStack.isEmpty()) {
            return Optional.empty();
        }
        ResourceLocation itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(coreStack.getItem());
        return get(itemId);
    }

    public static Optional<CoreAttachment> attachmentFor(ItemStack coreStack) {
        return forStack(coreStack)
                .filter(definition -> coreStack.getCount() == 1)
                .map(definition -> definition.attachment(coreStack));
    }

    public static boolean accepts(ItemStack gear, ItemStack coreStack) {
        return forStack(coreStack).map(definition -> definition.accepts(gear)).orElse(false);
    }

    public static boolean isCelestialCore(ItemStack stack) {
        return !stack.isEmpty() && CELESTIAL_CORE_ID.equals(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem())
        );
    }

    public static boolean isGear(ItemStack stack) {
        return CoreHelper.isSilentGearItem(stack);
    }

    private static void add(
            Map<ResourceLocation, CoreDefinition> map,
            String corePath,
            String familyPath,
            int level,
            int maximumLevel,
            boolean removable,
            boolean recoverable,
            boolean allowOverwrite,
            Predicate<ItemStack> targetPredicate
    ) {
        addForeign(map, id(corePath), familyPath, level, maximumLevel, removable, recoverable, allowOverwrite,
                targetPredicate);
    }

    private static void addForeign(
            Map<ResourceLocation, CoreDefinition> map,
            ResourceLocation coreId,
            String familyPath,
            int level,
            int maximumLevel,
            boolean removable,
            boolean recoverable,
            boolean allowOverwrite,
            Predicate<ItemStack> targetPredicate
    ) {
        CoreDefinition definition = new CoreDefinition(
                coreId,
                id(familyPath),
                level,
                maximumLevel,
                removable,
                recoverable,
                allowOverwrite,
                targetPredicate
        );
        if (map.put(coreId, definition) != null) {
            throw new IllegalStateException("Duplicate Core definition: " + coreId);
        }
    }

    private static boolean matches(
            ItemStack stack,
            net.neoforged.neoforge.registries.DeferredHolder<GearType, GearType> type
    ) {
        return stack.getItem() instanceof GearItem gearItem && gearItem.getGearType().matches(type.get());
    }

    private static boolean isArmor(ItemStack stack) {
        return matches(stack, GearTypes.ARMOR);
    }

    private static boolean isBoots(ItemStack stack) {
        return matches(stack, GearTypes.BOOTS);
    }

    private static boolean isHelmet(ItemStack stack) {
        return matches(stack, GearTypes.HELMET);
    }

    private static boolean isChestplate(ItemStack stack) {
        return matches(stack, GearTypes.CHESTPLATE);
    }

    private static boolean isLeggings(ItemStack stack) {
        return matches(stack, GearTypes.LEGGINGS);
    }

    private static boolean isRangedWeapon(ItemStack stack) {
        return matches(stack, GearTypes.RANGED_WEAPON);
    }

    private static boolean isMeleeWeapon(ItemStack stack) {
        return matches(stack, GearTypes.MELEE_WEAPON) || matches(stack, GearTypes.WEAPON);
    }

    private static boolean isHarvestToolOrWeapon(ItemStack stack) {
        return matches(stack, GearTypes.HARVEST_TOOL) || matches(stack, GearTypes.TOOL) || isMeleeWeapon(stack);
    }

    private static boolean isNonArmorGear(ItemStack stack) {
        return isGear(stack) && !isArmor(stack);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
    }
}
