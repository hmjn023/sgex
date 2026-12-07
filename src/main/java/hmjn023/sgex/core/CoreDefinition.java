package hmjn023.sgex.core;

import hmjn023.sgex.data.CoreAttachment;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

public record CoreDefinition(
        ResourceLocation coreId,
        ResourceLocation familyId,
        int level,
        int maximumLevel,
        boolean removable,
        boolean recoverable,
        boolean allowOverwrite,
        Predicate<ItemStack> targetPredicate
) {
    public CoreDefinition {
        if (level < 1 || maximumLevel < level) {
            throw new IllegalArgumentException("Invalid Core progression level");
        }
    }

    public boolean accepts(ItemStack gear) {
        return !gear.isEmpty() && targetPredicate.test(gear);
    }

    public CoreAttachment attachment(ItemStack coreStack) {
        if (coreStack.isEmpty() || coreStack.getCount() != 1
                || !coreId.equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(coreStack.getItem()))) {
            throw new IllegalArgumentException("ItemStack does not match Core " + coreId);
        }
        return new CoreAttachment(
                coreId,
                familyId,
                level,
                removable,
                recoverable,
                allowOverwrite,
                coreStack.getComponentsPatch()
        );
    }
}
