package hmjn023.sgex.module.compat.curios;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class CuriosClientHooks {
    private static final KeyMapping LAUNCH_KEY = new KeyMapping(
            "key.sgex.launch_gauntlet",
            InputConstants.Type.MOUSE,
            GLFW.GLFW_MOUSE_BUTTON_MIDDLE,
            "key.categories.sgex"
    );

    private CuriosClientHooks() {
    }

    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(CuriosClientHooks::renderFloatingTools);
        NeoForge.EVENT_BUS.addListener(CuriosClientHooks::onClientTick);
        modEventBus.addListener(CuriosClientHooks::registerProjectileRenderer);
        modEventBus.addListener(CuriosClientHooks::registerKeyMappings);
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(LAUNCH_KEY);
    }

    private static void registerProjectileRenderer(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CuriosModule.RESONANCE_PROJECTILE.get(), context ->
                new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 0.8F, true));
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.screen != null) {
            return;
        }
        while (LAUNCH_KEY.consumeClick()) {
            ItemStack gauntlet = findGauntlet(player);
            if (!gauntlet.isEmpty() && !ResonanceGauntletItem.contents(gauntlet).isEmpty()) {
                PacketDistributor.sendToServer(LaunchGauntletPayload.INSTANCE);
            }
        }
    }

    private static void renderFloatingTools(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        ItemStack gauntlet = findGauntlet(player);
        if (gauntlet.isEmpty()) {
            return;
        }
        var contents = ResonanceGauntletItem.contents(gauntlet);
        if (contents.isEmpty()) {
            return;
        }
        var renderer = Minecraft.getInstance().getItemRenderer();
        var pose = event.getPoseStack();
        for (int index = 0; index < contents.size(); index++) {
            double angle = (player.tickCount + event.getPartialTick()) * 0.06D + Math.PI * 2.0D * index / contents.size();
            pose.pushPose();
            pose.translate(Math.cos(angle) * 0.7D, 1.0D + Math.sin(angle * 1.7D) * 0.12D, Math.sin(angle) * 0.7D);
            pose.mulPose(Axis.YP.rotation((float) -angle));
            renderer.renderStatic(
                    contents.get(index),
                    ItemDisplayContext.GROUND,
                    event.getPackedLight(),
                    OverlayTexture.NO_OVERLAY,
                    pose,
                    event.getMultiBufferSource(),
                    player.level(),
                    player.getId() + index
            );
            pose.popPose();
        }
    }

    private static ItemStack findGauntlet(Player player) {
        for (ItemStack stack : player.getHandSlots()) {
            if (stack.getItem() instanceof ResonanceGauntletItem) {
                return stack;
            }
        }
        if (ModList.get().isLoaded("curios")) {
            return CuriosApiBridge.findEquippedGauntlet(player);
        }
        return ItemStack.EMPTY;
    }
}
