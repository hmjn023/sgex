package hmjn023.sgex.client;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.silentchaos512.gear.api.item.GearItem;

import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SGEXItemDecorations {
    private static final Set<String> RECONSTRUCTED_IDS = Set.of(
            "reforged_slashblade",
            "blitz_gun",
            "revival_spellbook",
            "singular_gem_helmet",
            "singular_gem_chestplate",
            "singular_gem_leggings",
            "singular_gem_boots",
            "meka_edge",
            "mekaplate_helmet",
            "mekaplate_chestplate",
            "mekaplate_leggings",
            "mekaplate_boots",
            "resonance_gauntlet"
    );

    private SGEXItemDecorations() {
    }

    @SubscribeEvent
    public static void onRegisterItemDecorations(RegisterItemDecorationsEvent event) {
        IItemDecorator decorator = SGEXItemDecorations::renderDecoration;
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (item instanceof GearItem || (id.getNamespace().equals(SGEX.MODID) && RECONSTRUCTED_IDS.contains(id.getPath()))) {
                event.register(item, decorator);
            }
        }
    }

    private static boolean renderDecoration(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        if (!SGEXConfig.SHOW_TOOL_ICON.get() || stack.isEmpty()) {
            return false;
        }

        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        boolean isReconstructed = itemId.getNamespace().equals(SGEX.MODID) && RECONSTRUCTED_IDS.contains(itemId.getPath());
        boolean hasRebirth = CoreEffectHandlers.effectiveTraitLevel(stack, "rebirth") > 0;

        if (isReconstructed || hasRebirth) {
            // Top-left reconstruction diamond badge (bright cyan/gold)
            int x = xOffset + 1;
            int y = yOffset + 1;
            guiGraphics.fill(x, y, x + 4, y + 4, 0xCC0D1B2A);
            guiGraphics.fill(x + 1, y + 1, x + 3, y + 3, 0xFF33E6FF);
        }

        List<CoreAttachment> cores = CoreHelper.getInstalledCores(stack).entries();
        if (!cores.isEmpty()) {
            // Top-right core indicator(s)
            int maxDots = Math.min(3, cores.size());
            for (int i = 0; i < maxDots; i++) {
                int color = coreBadgeColor(cores.get(i));
                int cx = xOffset + 12;
                int cy = yOffset + 1 + (i * 3);
                guiGraphics.fill(cx, cy, cx + 3, cy + 2, 0xCC000000);
                guiGraphics.fill(cx + 1, cy, cx + 3, cy + 2, color);
            }
        }

        return false;
    }

    private static int coreBadgeColor(CoreAttachment core) {
        String family = core.familyId().getPath();
        return switch (family) {
            case "celestial", "eternity", "endestshot" -> 0xFFFFD54F; // Gold / Cosmic
            case "evolved", "inject" -> switch (core.level()) {
                case 2 -> 0xFFE040FB; // Wyvern Magenta
                case 3 -> 0xFFFF9100; // Draconic Orange
                case 4 -> 0xFFFF1744; // Chaotic Crimson
                default -> 0xFF9C4DFF; // Draconium Purple
            };
            case "mekanic", "radiation_shielding" -> 0xFF26E6FF; // Mekanism Cyan
            case "overload", "override" -> 0xFFFF5252; // Apotheosis Crimson
            case "reactive", "alterative" -> 0xFFBA68C8; // Ars Nouveau Violet
            case "psionizing_radiation", "sensor" -> 0xFF448AFF; // Psi Blue
            case "embossment" -> 0xFF69F0AE; // Emerald Green
            case "cardboard" -> 0xFFD7A86E; // Create Cardboard
            case "modem" -> 0xFFFFB74D; // CC:Tweaked Amber
            default -> 0xFFB0BEC5; // Neutral Silver
        };
    }
}
