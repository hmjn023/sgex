package hmjn023.sgex.module.compat.productivemetalworks;

import hmjn023.sgex.recipe.ReconstructionRecipe;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.minecraft.world.item.Items;
import com.mojang.logging.LogUtils;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.recipe.CatalystSmithingRecipe;
import hmjn023.sgex.registry.SGEXDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Adapts PMW's immutable, fixed-output casting recipe without linking the optional mod. */
public final class CatalystCastingBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation RECONSTRUCTION_FLUID =
            ResourceLocation.fromNamespaceAndPath("sgex", "molten_reconstruction_core");
    private static final String CAST_FINGERPRINT = "sgex:pending_cast_fingerprint";
    private static final String CAST_CONSUMES = "sgex:pending_cast_consumes";

    private CatalystCastingBridge() {
    }

    /**
     * PMW caches recipe templates by item id, not components. Copy the template per cast lookup;
     * mutating a cached result would leak one player's payload into another player's catalyst.
     */
    public static Object adapt(Object recipe, ItemStack cast, FluidStack fluid) {
        return adapt(recipe, cast, fluid, ItemStack.EMPTY);
    }

    /** Use the policy recorded on a pending output when the table finishes cooling. */
    public static Object adapt(Object recipe, ItemStack cast, FluidStack fluid, ItemStack pendingOutput) {
        return adapt(recipe, cast, fluid, pendingOutput, null);
    }

    public static Object adapt(Object recipe, ItemStack cast, FluidStack fluid, ItemStack pendingOutput,
                               HolderLookup.Provider registries) {
        if (recipe == null || cast.isEmpty()) return recipe;
        boolean glove = BuiltInRegistries.ITEM.getKey(cast.getItem()).toString().equals("sgex:exhausted_glove");
        if (!glove && !RECONSTRUCTION_FLUID.equals(BuiltInRegistries.FLUID.getKey(fluid.getFluid()))) {
            return recipe;
        }
        try {
            Class<?> recipeClass = recipe.getClass();
            Field resultField = recipeClass.getField("result");
            ItemStack template = (ItemStack) resultField.get(recipe);
            ResourceLocation resultId = BuiltInRegistries.ITEM.getKey(template.getItem());
            if (glove && resultId.toString().equals("sgex:resonance_gauntlet")) {
                var iron = MaterialInstance.from(new ItemStack(Items.IRON_INGOT));
                if (iron == null) return null;
                var gauntlet = ReconstructionRecipe.gauntlet(template, java.util.Collections.nCopies(8, iron));
                if (gauntlet.isEmpty()) return null;
                var field = recipeClass.getField("fluid");
                return recipeClass.getConstructor(Ingredient.class, field.getType(), ItemStack.class, boolean.class)
                        .newInstance(recipeClass.getField("cast").get(recipe), field.get(recipe), gauntlet, true);
            }
            if (!resultId.getNamespace().equals("sgex") || !resultId.getPath().startsWith("catalyst_")) {
                return recipe;
            }
            boolean slashblade = resultId.getPath().equals("catalyst_slashblade");
            boolean consumeCast = recipeClass.getField("consumeCast").getBoolean(recipe);
            boolean samePending = !pendingOutput.isEmpty() && ItemStack.isSameItem(pendingOutput, template);
            if (samePending && hasFingerprint(pendingOutput)) {
                consumeCast = pendingOutput.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                        .copyTag().getBoolean(CAST_CONSUMES);
            } else if (slashblade) {
                consumeCast = samePending
                        ? pendingOutput.getOrDefault(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get(),
                                pendingOutput.has(SGEXDataComponents.CATALYST_SOURCE.get()))
                        : SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get();
            }
            ItemStack result = CatalystSmithingRecipe.buildCatalyst(cast, template, slashblade,
                    !slashblade || consumeCast);
            if (registries != null) {
                String fingerprint = fingerprint(cast, registries);
                boolean pendingConsumes = consumeCast;
                CustomData.update(DataComponents.CUSTOM_DATA, result,
                        data -> {
                            data.putString(CAST_FINGERPRINT, fingerprint);
                            data.putBoolean(CAST_CONSUMES, pendingConsumes);
                        });
            }
            Field fluidField = recipeClass.getField("fluid");
            return recipeClass.getConstructor(Ingredient.class, fluidField.getType(), ItemStack.class, boolean.class)
                    .newInstance(recipeClass.getField("cast").get(recipe), fluidField.get(recipe), result, consumeCast);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            // Do not consume a player's original item if PMW changes its API and we cannot preserve it.
            LOGGER.error("Cannot safely preserve the item being cast as an SGEX catalyst", exception);
            return null;
        }
    }

    /**
     * A cooling cycle can be invalidated by a datapack reload or insufficient fluid.
     * PMW places the output in its inventory before it consumes the cast. If the
     * cycle ends without consuming it, only retain the cast and discard the output.
     */
    public static boolean discardUncommitted(IItemHandlerModifiable cast, IItemHandlerModifiable output) {
        ItemStack pending = output.getStackInSlot(0);
        if (pending.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(pending.getItem());
        if (!id.getNamespace().equals("sgex") || !id.getPath().startsWith("catalyst_")) {
            return false;
        }
        if (!hasFingerprint(pending) && (cast.getStackInSlot(0).isEmpty()
                || !pending.has(SGEXDataComponents.CATALYST_SOURCE.get()))) return false;
        output.setStackInSlot(0, ItemStack.EMPTY);
        return true;
    }

    /** Abort if an external intervention removed or replaced the captured input while cooling. */
    public static boolean discardChangedSource(IItemHandlerModifiable cast, IItemHandlerModifiable output,
                                               HolderLookup.Provider registries) {
        ItemStack pending = output.getStackInSlot(0);
        if (pending.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(pending.getItem());
        if (!id.getNamespace().equals("sgex") || !id.getPath().startsWith("catalyst_")) {
            return false;
        }
        if (hasFingerprint(pending)) {
            ItemStack current = cast.getStackInSlot(0);
            if (!current.isEmpty() && storedFingerprint(pending).equals(fingerprint(current, registries))) {
                return false;
            }
            output.setStackInSlot(0, ItemStack.EMPTY);
            return true;
        }
        // Legacy in-progress non-consuming casts did not track their input: cancel safely.
        if (id.getPath().equals("catalyst_slashblade")
                && !pending.getOrDefault(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get(),
                        pending.has(SGEXDataComponents.CATALYST_SOURCE.get()))) {
            output.setStackInSlot(0, ItemStack.EMPTY);
            return true;
        }
        if (!pending.has(SGEXDataComponents.CATALYST_SOURCE.get())) return false;
        ItemStack captured = pending.getOrDefault(SGEXDataComponents.CATALYST_SOURCE.get(),
                ItemContainerContents.EMPTY).copyOne();
        ItemStack current = cast.getStackInSlot(0);
        if (!captured.isEmpty() && !current.isEmpty() && ItemStack.isSameItemSameComponents(captured, current)) {
            return false;
        }
        output.setStackInSlot(0, ItemStack.EMPTY);
        return true;
    }

    /** Commit only after PMW consumed fluid and applied the recorded cast policy. */
    public static void finishPending(IItemHandlerModifiable cast, IItemHandlerModifiable output,
                                     HolderLookup.Provider registries, boolean fluidConsumed) {
        ItemStack pending = output.getStackInSlot(0);
        if (!hasFingerprint(pending)) return;
        ItemStack current = cast.getStackInSlot(0);
        boolean consumes = pending.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getBoolean(CAST_CONSUMES);
        boolean sourceCorrect = consumes ? current.isEmpty()
                : !current.isEmpty() && storedFingerprint(pending).equals(fingerprint(current, registries));
        if (!fluidConsumed || !sourceCorrect) {
            output.setStackInSlot(0, ItemStack.EMPTY);
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, pending, data -> {
            data.remove(CAST_FINGERPRINT);
            data.remove(CAST_CONSUMES);
        });
        output.setStackInSlot(0, pending);
    }

    private static boolean hasFingerprint(ItemStack stack) {
        return !stack.isEmpty() && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().contains(CAST_FINGERPRINT);
    }

    private static String storedFingerprint(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(CAST_FINGERPRINT);
    }

    private static String fingerprint(ItemStack stack, HolderLookup.Provider registries) {
        try {
            // CompoundTag's SNBT visitor sorts keys recursively, so this survives save/reload.
            byte[] bytes = stack.copyWithCount(1).save(registries).toString().getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required for safe casting", exception);
        }
    }
}
