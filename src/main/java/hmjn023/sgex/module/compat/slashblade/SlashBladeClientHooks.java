package hmjn023.sgex.module.compat.slashblade;

import hmjn023.sgex.config.SGEXConfig;
import mods.flammpfeil.slashblade.client.ClientHandler;
import mods.flammpfeil.slashblade.registry.SlashBladeItems;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.silentchaos512.gear.item.CompoundPartItem;

/** Registers SlashBlade client renderers and Koshirae icon decorator when SlashBlade is loaded. */
public final class SlashBladeClientHooks {
    private SlashBladeClientHooks() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(SlashBladeClientHooks::onRegisterRenderers);
        modEventBus.addListener(SlashBladeClientHooks::onBakeModels);
        modEventBus.addListener(SlashBladeClientHooks::onRegisterExtensions);
        modEventBus.addListener(SlashBladeClientHooks::onRegisterItemDecorations);
        modEventBus.addListener(SlashBladeClientHooks::onRegisterItemColors);
    }

    private static void onBakeModels(ModelEvent.ModifyBakingResult event) {
        ClientHandler.bakeBlade(SlashBladeModule.REFORGED_SLASHBLADE.get(), event);
    }

    private static void onRegisterExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                // Resolve after registration so this works in either mod loading order.
                return IClientItemExtensions.of(SlashBladeItems.SLASHBLADE.get()).getCustomRenderer();
            }
        }, SlashBladeModule.REFORGED_SLASHBLADE.get());
    }

    private static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> ((CompoundPartItem) stack.getItem()).getColor(stack, tintIndex),
                SlashBladeModule.SLASHBLADE_BLADE.get(), SlashBladeModule.SLASHBLADE_SAYA.get());
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SlashBladeModule.SB_TOOL_ENTITY.get(), SBToolBladeItemRenderer::new);
    }

    private static void onRegisterItemDecorations(RegisterItemDecorationsEvent event) {
        event.register(SlashBladeModule.REFORGED_SLASHBLADE.get(), new KoshiraeIconDecorator());
    }

    private static final class KoshiraeIconDecorator implements IItemDecorator {
        @Override
        public boolean render(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
            if (!SGEXConfig.SHOW_TOOL_ICON.get() || !SlashBladeModule.hasKoshirae(stack)) {
                return false;
            }
            // Gold Koshirae seal indicator at bottom-right corner
            guiGraphics.fill(xOffset + 11, yOffset + 11, xOffset + 15, yOffset + 15, 0xCC1A1200);
            guiGraphics.fill(xOffset + 12, yOffset + 12, xOffset + 14, yOffset + 14, 0xFFFFD166);
            return false;
        }
    }
}
