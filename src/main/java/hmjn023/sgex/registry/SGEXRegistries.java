package hmjn023.sgex.registry;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.block.entity.SGEXBlockEntities;
import hmjn023.sgex.core.SGEXEmbossmentInstallationRecipe;
import hmjn023.sgex.item.SGEXItems;
import hmjn023.sgex.menu.SGEXMenuTypes;
import hmjn023.sgex.recipe.CatalystSmithingRecipe;
import hmjn023.sgex.recipe.CoreInstallationRecipe;
import hmjn023.sgex.recipe.CoreRemovalRecipe;
import hmjn023.sgex.recipe.CoreSmithingRecipe;
import hmjn023.sgex.recipe.ReconstructionRecipe;
import hmjn023.sgex.recipe.ReconstructionPartRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class SGEXRegistries {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SGEX.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SGEX.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, SGEX.MODID);
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, SGEX.MODID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SGEX.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SGEX.MODID);
    public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU, SGEX.MODID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, SGEX.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, SGEX.MODID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> CORE_INSTALLATION_SERIALIZER =
            RECIPE_SERIALIZERS.register("core_installation", () -> CoreInstallationRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> CORE_REMOVAL_SERIALIZER =
            RECIPE_SERIALIZERS.register("core_removal", () -> CoreRemovalRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> EMBOSSMENT_INSTALLATION_SERIALIZER =
            RECIPE_SERIALIZERS.register("embossment_installation", () -> SGEXEmbossmentInstallationRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> CORE_SMITHING_SERIALIZER =
            RECIPE_SERIALIZERS.register("core_smithing", () -> CoreSmithingRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> CATALYST_SMITHING_SERIALIZER =
            RECIPE_SERIALIZERS.register("catalyst_smithing", () -> CatalystSmithingRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> RECONSTRUCTION_SHAPELESS_SERIALIZER =
            RECIPE_SERIALIZERS.register("reconstruction_shapeless", () -> ReconstructionRecipe.SHAPELESS_SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> RECONSTRUCTION_SHAPED_SERIALIZER =
            RECIPE_SERIALIZERS.register("reconstruction_shaped", () -> ReconstructionRecipe.SHAPED_SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> RECONSTRUCTION_PART_SERIALIZER =
            RECIPE_SERIALIZERS.register("reconstruction_parts", () -> ReconstructionPartRecipe.SERIALIZER);
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, SGEX.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, SGEX.MODID);

    public static final DeferredHolder<Attribute, Attribute> HEALING_RECEIVED = ATTRIBUTES.register(
            "healing_received",
            () -> new RangedAttribute("attribute.sgex.healing_received", 1.0, 0.0, 1.0)
    );
    public static final DeferredHolder<Attribute, Attribute> DAMAGE_TAKEN = ATTRIBUTES.register(
            "damage_taken",
            () -> new RangedAttribute("attribute.sgex.damage_taken", 1.0, Float.MIN_NORMAL, 1.0).setSyncable(true)
    );

    private SGEXRegistries() {
    }

    public static void register(IEventBus modEventBus) {
        SGEXBlocks.register();
        SGEXItems.register();
        SGEXBlockEntities.register();
        SGEXDataComponents.register();
        SGEXMenuTypes.register();
        SGEXCreativeTabs.register();

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
        FLUID_TYPES.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        MENU_TYPES.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        ATTRIBUTES.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
    }
}
