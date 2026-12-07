package hmjn023.sgex.event;

import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.block.entity.SGEXBlockEntities;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.core.EmbossmentTraitData;
import hmjn023.sgex.core.SGEXCoreDefinitions;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.registry.SGEXRegistries;
import hmjn023.sgex.trait.SGEXTraitEventHandlers;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.fluids.FluidUtil;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SGEXEventHandlers {
    private static final ResourceLocation CELESTIAL_FAMILY = ResourceLocation.fromNamespaceAndPath("sgex", "celestial");
    private static final Set<UUID> FLIGHT_GRANTED_PLAYERS = ConcurrentHashMap.newKeySet();

    private SGEXEventHandlers() {
    }

    public static void onEntityAttributeModification(EntityAttributeModificationEvent event) {
        event.getTypes().forEach(entityType -> {
            event.add(entityType, SGEXRegistries.HEALING_RECEIVED);
            event.add(entityType, SGEXRegistries.DAMAGE_TAKEN);
        });
    }

    public static void onLivingHeal(LivingHealEvent event) {
        float original = event.getAmount();
        if (!Float.isFinite(original)) {
            return;
        }
        AttributeInstance attribute = event.getEntity().getAttribute(SGEXRegistries.HEALING_RECEIVED);
        if (attribute == null) {
            return;
        }

        double multiplier = attribute.getValue();
        if (!Double.isFinite(multiplier) || multiplier == 1.0D) {
            return;
        }
        if (multiplier < 1.0D && SGEXTraitEventHandlers.hasFullTranscendental(event.getEntity())) {
            return;
        }
        double scaled = original * multiplier;
        if (!Double.isFinite(scaled)) {
            return;
        }
        float amount = (float) scaled;
        if (!Float.isFinite(amount)) {
            return;
        }
        if (amount < 0.0001F) {
            event.setCanceled(true);
        } else {
            event.setAmount(amount);
        }
    }

    /**
     * Applies the sgex:damage_taken damage reduction multiplier. This uses LivingDamageEvent.Pre and clamps damage to
     * 0.0F instead of cancelling LivingIncomingDamageEvent, which avoids the DamageContainer stack leak in
     * NeoForge 21.1.268. Zero damage here does not suppress knockback or hurt effects; full invulnerability and hit
     * suppression belong to the later invulnerability trait.
     */
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        float original = event.getNewDamage();
        if (!Float.isFinite(original)) {
            return;
        }
        AttributeInstance attribute = event.getEntity().getAttribute(SGEXRegistries.DAMAGE_TAKEN);
        if (attribute == null) {
            return;
        }

        double multiplier = attribute.getValue();
        if (!Double.isFinite(multiplier) || multiplier == 1.0D) {
            return;
        }
        if (multiplier < 1.0D && SGEXTraitEventHandlers.hasFullTranscendental(event.getEntity())) {
            return;
        }
        double scaled = original * multiplier;
        if (!Double.isFinite(scaled)) {
            return;
        }
        float amount = (float) scaled;
        if (!Float.isFinite(amount)) {
            return;
        }
        event.setNewDamage(amount < 0.01F ? 0.0F : amount);
    }

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                SGEXBlockEntities.FLUID_TRANSMUTER.get(),
                (blockEntity, side) -> blockEntity.fluidHandler()
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                SGEXBlockEntities.FLUID_TRANSMUTER.get(),
                (blockEntity, side) -> blockEntity.energyStorage()
        );
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getUseBlock().isDefault()
                || !event.getEntity().isSecondaryUseActive()
                || !event.getLevel().getBlockState(event.getPos()).is(SGEXBlocks.FLUID_TRANSMUTER.get())
                || FluidUtil.getFluidHandler(event.getItemStack()).isEmpty()) {
            return;
        }
        event.setUseBlock(TriState.TRUE);
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.isCreative() || player.isSpectator()) {
            return;
        }
        boolean shouldFly = hasFlightGrantingGear(player);
        UUID playerId = player.getUUID();
        if (shouldFly) {
            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                player.onUpdateAbilities();
                FLIGHT_GRANTED_PLAYERS.add(playerId);
            }
        } else if (FLIGHT_GRANTED_PLAYERS.remove(playerId)) {
            if (player.getAbilities().mayfly || player.getAbilities().flying) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        FLIGHT_GRANTED_PLAYERS.remove(event.getEntity().getUUID());
    }

    private static boolean hasFlightGrantingGear(Player player) {
        if (CoreHelper.hasCore(player.getItemBySlot(EquipmentSlot.FEET), CELESTIAL_FAMILY)) {
            return true;
        }
        return SGEXTraitEventHandlers.hasFullTranscendental(player);
    }

    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!CoreHelper.isSilentGearItem(stack)) {
            return;
        }

        InstalledCores installed = stack.getOrDefault(SGEXDataComponents.CORES.get(), InstalledCores.EMPTY);
        if (installed.entries().isEmpty()) {
            return;
        }

        event.getToolTip().add(Component.translatable("tooltip.sgex.installed_cores", installed.entries().size())
                .withStyle(ChatFormatting.GOLD));
        installed.entries().forEach(core -> {
            String itemKey = "item." + core.coreId().getNamespace() + "." + core.coreId().getPath();
            Component coreName = Component.translatable(itemKey);
            ChatFormatting color = colorForCore(core);
            if (core.familyId().equals(SGEXCoreDefinitions.EMBOSSMENT_FAMILY)) {
                var embossed = EmbossmentTraitData.read(core.recoveryPayload());
                if (embossed.isPresent()) {
                    String traitKey = "trait." + embossed.orElseThrow().traitId().getNamespace()
                            + "." + embossed.orElseThrow().traitId().getPath();
                    event.getToolTip().add(Component.translatable("tooltip.sgex.core_entry", coreName, core.level())
                            .append(Component.literal(" ["))
                            .append(Component.translatable(traitKey))
                            .append(Component.literal(" Lv." + embossed.orElseThrow().level() + "]"))
                            .withStyle(color));
                    return;
                }
            }
            event.getToolTip().add(Component.translatable("tooltip.sgex.core_entry", coreName, core.level())
                    .withStyle(color));
        });
    }

    private static ChatFormatting colorForCore(CoreAttachment core) {
        String corePath = core.coreId().getPath();
        return switch (core.familyId().getPath()) {
            case "celestial", "endestshot", "eternity" -> ChatFormatting.LIGHT_PURPLE;
            case "evolved" -> {
                if (corePath.startsWith("chaotic")) {
                    yield ChatFormatting.DARK_RED;
                }
                if (corePath.startsWith("draconic")) {
                    yield ChatFormatting.GOLD;
                }
                if (corePath.startsWith("wyvern")) {
                    yield ChatFormatting.DARK_PURPLE;
                }
                yield ChatFormatting.AQUA;
            }
            case "inject" -> ChatFormatting.DARK_RED;
            case "mekanic", "radiation_shielding" -> ChatFormatting.AQUA;
            case "abyssal", "infernal", "gravity", "hurricane" -> ChatFormatting.RED;
            case "overload", "override" -> ChatFormatting.DARK_AQUA;
            case "nectar", "ahrim", "dharok", "guthan", "torag", "verac", "karil" -> ChatFormatting.GREEN;
            case "reactive", "alterative", "psionizing_radiation", "socket", "sensor" -> ChatFormatting.BLUE;
            case "konpaku", "koshirae", "hidden_proud", "cardboard", "modem", "embossment" -> ChatFormatting.YELLOW;
            default -> ChatFormatting.GRAY;
        };
    }
}
