package hmjn023.sgex.config;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public final class SGEXConfig {
    public static final ModConfigSpec COMMON_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    public static final ModConfigSpec.IntValue RF_FURNACE_RATE_CAPACITY;
    public static final ModConfigSpec.BooleanValue RF_FURNACE_USE_MORE_CONFIG;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> RF_FURNACE_FUEL_TEMP;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> RF_FURNACE_FUEL_RATE;
    public static final ModConfigSpec.IntValue TRANSMUTER_ENERGY_CAPACITY;
    public static final ModConfigSpec.IntValue TRANSMUTER_ENERGY_RATE;
    public static final ModConfigSpec.IntValue TRANSMUTER_ENERGY_COST;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> FLUID_TRANSMUTER_PATTERNS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> FLUID_TRANSMUTER_EXCLUDE_PATTERNS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_MODULES;

    public static final ModConfigSpec.IntValue KONDENSATOR_ENERGY_CAPACITY;
    public static final ModConfigSpec.IntValue KONDENSATOR_TRANSFER_RATE;
    public static final ModConfigSpec.ConfigValue<Double> CONDENSING_DROP_PROBABILITY;
    public static final ModConfigSpec.IntValue MAXIMUM_STARCHARGED_LEVEL;
    public static final ModConfigSpec.BooleanValue EASIER_DRAGON_FORCE;
    public static final ModConfigSpec.BooleanValue MEKAPLATE_USE_SHIELD;
    public static final ModConfigSpec.IntValue OVERRIDE_LEVEL_LIMIT;
    public static final ModConfigSpec.IntValue REACTIVE_COOLDOWN;
    public static final ModConfigSpec.BooleanValue SHOULD_CONSUME_SLASHBLADE;
    public static final ModConfigSpec.IntValue GAUNTLET_REMAIN_TICKS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> GLOVE_DROP_BLACKLIST;
    public static final ModConfigSpec.BooleanValue GLOVE_DROP_BLACKLIST_AS_WHITELIST;
    public static final ModConfigSpec.DoubleValue FANTASY_ENDING_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue FADE_POWER_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue RUNIC_SHIELD_MAX_RESISTANCE;
    public static final ModConfigSpec.BooleanValue LAST_STAND_ENABLED;

    public static final ModConfigSpec.BooleanValue USE_SHADER;
    public static final ModConfigSpec.BooleanValue USE_ARMOR_MODEL;
    public static final ModConfigSpec.BooleanValue SHOW_TOOL_ICON;

    static {
        ModConfigSpec.Builder common = new ModConfigSpec.Builder();

        common.push("rf_furnace");
        RF_FURNACE_RATE_CAPACITY = common
                .comment("Maximum FE input rate used to select an RF furnace heat level.")
                .defineInRange("rateCapacity", 100_000, 1, Integer.MAX_VALUE);
        RF_FURNACE_USE_MORE_CONFIG = common
                .comment("Apply the TiCEX per-fuel temperature and speed overrides below.")
                .define("useMoreConfig", false);
        RF_FURNACE_FUEL_TEMP = common
                .comment("TiCEX RF Furnace Temps entries: zero-based fuel index|temperature.")
                .defineListAllowEmpty("RF Furnace Temps", List.of("19|2147483647"),
                        () -> "", value -> value instanceof String);
        RF_FURNACE_FUEL_RATE = common
                .comment("TiCEX Speed Rate of RF Furnace Fuel entries: zero-based fuel index|rate (divide by 10 for multiplier).")
                .defineListAllowEmpty("Speed Rate of RF Furnace Fuel", List.of("19|655350"),
                        () -> "", value -> value instanceof String);
        common.pop();

        common.push("fluid_transmuter");
        TRANSMUTER_ENERGY_CAPACITY = common
                .comment("FE capacity of the fluid transmuter.")
                .defineInRange("energyCapacity", 100_000, 1, Integer.MAX_VALUE);
        TRANSMUTER_ENERGY_RATE = common
                .comment("Maximum FE input and output per tick.")
                .defineInRange("energyRate", 10_000, 1, Integer.MAX_VALUE);
        TRANSMUTER_ENERGY_COST = common
                .comment("FE consumed for each 20 mB conversion cycle.")
                .defineInRange("energyCostPerCycle", 1, 0, Integer.MAX_VALUE);
        FLUID_TRANSMUTER_PATTERNS = common
                .comment("Fluid tag ID prefixes eligible for transmutation.")
                .defineListAllowEmpty("tagPrefixes", List.of("c:"), () -> "", value -> value instanceof String);
        FLUID_TRANSMUTER_EXCLUDE_PATTERNS = common
                .comment("Fluid tag ID prefixes excluded from transmutation.")
                .defineListAllowEmpty(
                        "excludedTagPrefixes",
                        List.of("c:water", "c:lava"),
                        () -> "",
                        value -> value instanceof String
                );
        common.pop();

        common.push("modules");
        DISABLED_MODULES = common
                .comment("Optional SGEX module IDs to disable, such as mekanism or draconicevolution.")
                .defineListAllowEmpty("disabledModules", List.of(), () -> "", value -> value instanceof String);
        common.pop();

        common.push("avaritia");
        CONDENSING_DROP_PROBABILITY = common
                .comment("Chance for Condensing to drop a neutron pile when hit.")
                .defineInRange("condensingDropProbability", 0.003, 0.0, 1.0);
        MAXIMUM_STARCHARGED_LEVEL = common
                .comment("Maximum Starcharged level permitted by an Eternity Core.")
                .defineInRange("maximumStarchargedLevel", 5, 3, 5);
        common.pop();

        common.push("kondensator");
        KONDENSATOR_ENERGY_CAPACITY = common
                .comment("FE capacity used by future Kondensator integration.")
                .defineInRange("energyCapacity", 10_000_000, 1, Integer.MAX_VALUE);
        KONDENSATOR_TRANSFER_RATE = common
                .comment("Maximum FE transfer rate used by future Kondensator integration.")
                .defineInRange("transferRate", 100_000, 1, Integer.MAX_VALUE);
        common.pop();

        common.push("draconic_evolution");
        EASIER_DRAGON_FORCE = common
                .comment("Allow Dragon Force level IV without defeating the Chaos Guardian.")
                .define("easierDragonForce", false);
        common.pop();

        common.push("mekanism");
        MEKAPLATE_USE_SHIELD = common
                .comment("Allow MekaPlate armor to use its energy shield.")
                .define("mekaplateUseShield", true);
        common.pop();

        common.push("apotheosis");
        OVERRIDE_LEVEL_LIMIT = common
                .comment("Maximum enchantment level allowed by the Override Core.")
                .defineInRange("overrideLevelLimit", 255, 1, 255);
        common.pop();

        common.push("ars_nouveau");
        REACTIVE_COOLDOWN = common
                .comment("Internal cooldown in ticks for Reactive spellcasting.")
                .defineInRange("reactiveCooldown", 10, 0, Integer.MAX_VALUE);
        common.pop();

        common.push("slashblade");
        SHOULD_CONSUME_SLASHBLADE = common
                .comment("Consume the original SlashBlade when creating its reconstruction catalyst.")
                .define("shouldConsumeSlashblade", false);
        common.pop();

        common.push("curios");
        GAUNTLET_REMAIN_TICKS = common
                .comment("Ticks a Resonance Gauntlet projectile remains after impact; -1 means unlimited.")
                .defineInRange("gauntletRemainTicks", 40, -1, Integer.MAX_VALUE);
        GLOVE_DROP_BLACKLIST = common
                .comment("Entity IDs filtered from Exhausted Glove drops.")
                .defineListAllowEmpty(
                        "gloveDropBlacklist",
                        List.of("minecraft:armor_stand", "dummmmmmy:target_dummy"),
                        () -> "",
                        value -> value instanceof String
                );
        GLOVE_DROP_BLACKLIST_AS_WHITELIST = common
                .comment("Treat gloveDropBlacklist as an allow list instead of a block list.")
                .define("gloveDropBlacklistAsWhitelist", false);
        common.pop();

        common.push("fantasy_ending");
        FANTASY_ENDING_DAMAGE_MULTIPLIER = common
                .comment("Damage multiplier applied to SGEX FantasyEnding Damage attacks.")
                .defineInRange("fantasyEndingDamageMultiplier", 1.0, 0.0, 100.0);
        FADE_POWER_MULTIPLIER = common
                .comment("Max-health reduction multiplier applied to SGEX Fade Power attacks.")
                .defineInRange("fadePowerMultiplier", 1.0, 0.0, 100.0);
        RUNIC_SHIELD_MAX_RESISTANCE = common
                .comment("Maximum damage resistance granted by a 4-piece SGEX Runic Shield set.")
                .defineInRange("runicShieldMaxResistance", 128.0, 0.0, 10000.0);
        LAST_STAND_ENABLED = common
                .comment("Allow SGEX Last Stand to cancel lethal damage by consuming experience.")
                .define("lastStandEnabled", true);
        common.pop();

        COMMON_SPEC = common.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        client.push("client");
        USE_SHADER = client.comment("Enable Cosmic and Draconic Trace shader effects.").define("useShader", true);
        USE_ARMOR_MODEL = client.comment("Enable extra armor models and visual layers.").define("useArmorModel", true);
        SHOW_TOOL_ICON = client.comment("Show reconstruction decorations on tool icons.").define("showToolIcon", true);
        client.pop();
        CLIENT_SPEC = client.build();
    }

    private SGEXConfig() {
    }

    public static void register(ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, COMMON_SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
    }
}
