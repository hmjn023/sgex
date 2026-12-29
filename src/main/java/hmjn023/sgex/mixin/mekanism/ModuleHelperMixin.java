package hmjn023.sgex.mixin.mekanism;

import com.google.common.collect.ImmutableSet;
import hmjn023.sgex.module.compat.mekanism.MekanismModule;
import mekanism.api.gear.ModuleData;
import mekanism.common.content.gear.ModuleContainer;
import mekanism.common.content.gear.ModuleHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Set;

@Mixin(value = ModuleHelper.class, remap = false)
public abstract class ModuleHelperMixin {
    @Shadow
    @Final
    private Map<Item, Set<ModuleData<?>>> supportedModules;

    @Shadow
    @Final
    private Map<ModuleData<?>, Set<Item>> supportedContainers;

    @Inject(method = "processIMC", at = @At("TAIL"))
    private void sgex$inheritMekanismSupportedModules(InterModProcessEvent event, CallbackInfo ci) {
        for (Map.Entry<Item, Item> entry : MekanismModule.getModuleContainerTemplates().entrySet()) {
            Item target = entry.getKey();
            Item template = entry.getValue();
            Set<ModuleData<?>> templateModules = supportedModules.get(template);
            if (templateModules == null || templateModules.isEmpty()) {
                continue;
            }
            Set<ModuleData<?>> existing = supportedModules.getOrDefault(target, Set.of());
            ImmutableSet<ModuleData<?>> mergedModules = ImmutableSet.<ModuleData<?>>builder()
                    .addAll(existing)
                    .addAll(templateModules)
                    .build();
            supportedModules.put(target, mergedModules);

            for (ModuleData<?> module : mergedModules) {
                Set<Item> currentItems = supportedContainers.getOrDefault(module, Set.of());
                if (!currentItems.contains(target)) {
                    ImmutableSet<Item> updatedItems = ImmutableSet.<Item>builder()
                            .addAll(currentItems)
                            .add(target)
                            .build();
                    supportedContainers.put(module, updatedItems);
                }
            }
        }
    }

    @Inject(
            method = "getModuleContainer(Lnet/minecraft/world/item/ItemStack;)Lmekanism/common/content/gear/ModuleContainer;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void sgex$gateSilentGearModuleContainer(ItemStack stack, CallbackInfoReturnable<ModuleContainer> cir) {
        if (!MekanismModule.isMekanicCoreAllowed(stack)) {
            cir.setReturnValue(null);
        }
    }
}
