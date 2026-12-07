package hmjn023.sgex.module.compat.botania;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.module.compat.mekanism.GroupACompatCoreItem;
import hmjn023.sgex.module.compat.mekanism.GroupACompatDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.setup.gear.GearProperties;
import net.silentchaos512.gear.util.GearData;

import java.util.List;
import java.util.UUID;

public final class BotaniaModule implements SGEXModule {
    private static final String VERAC_PIERCE_UUID = "sgex_verac_pierce_attacker";
    private static final String VERAC_PIERCE_TICK = "sgex_verac_pierce_tick";
    private static final ResourceLocation NECTAR_ARMOR_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "nectar_armor_synergy");
    private static final ResourceLocation NECTAR_TOUGHNESS_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "nectar_toughness_synergy");
    private static final List<String> WILL_FAMILIES =
            List.of("ahrim", "dharok", "guthan", "torag", "verac", "karil");

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> NECTAR_CORE =
            core("nectar_core", "nectar", GroupACompatCoreItem.Target.ARMOR, 1);
    public static final DeferredHolder<Item, Item> AHRIM_CORE =
            core("ahrim_core", "ahrim", GroupACompatCoreItem.Target.HELMET, 1);
    public static final DeferredHolder<Item, Item> DHAROK_CORE =
            core("dharok_core", "dharok", GroupACompatCoreItem.Target.HELMET, 1);
    public static final DeferredHolder<Item, Item> GUTHAN_CORE =
            core("guthan_core", "guthan", GroupACompatCoreItem.Target.HELMET, 1);
    public static final DeferredHolder<Item, Item> TORAG_CORE =
            core("torag_core", "torag", GroupACompatCoreItem.Target.HELMET, 1);
    public static final DeferredHolder<Item, Item> VERAC_CORE =
            core("verac_core", "verac", GroupACompatCoreItem.Target.HELMET, 1);
    public static final DeferredHolder<Item, Item> KARIL_CORE =
            core("karil_core", "karil", GroupACompatCoreItem.Target.HELMET, 1);

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        GroupACompatDataComponents.register(modEventBus);
        ITEMS.register(modEventBus);
        neoForgeEventBus.addListener(BotaniaModule::onCriticalHit);
        neoForgeEventBus.addListener(BotaniaModule::onLivingDamage);
        neoForgeEventBus.addListener(BotaniaModule::onItemAttributes);
        neoForgeEventBus.addListener(BotaniaModule::onItemTooltip);
        if (ModList.get().isLoaded("botania")) {
            BotaniaApiBridge.register(modEventBus, neoForgeEventBus);
        }
    }

    private static DeferredHolder<Item, Item> core(
            String id,
            String family,
            GroupACompatCoreItem.Target target,
            int tier
    ) {
        return ITEMS.register(id, () -> new GroupACompatCoreItem(new Item.Properties(), family, tier, target));
    }

    private static void onItemAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!CoreHelper.isSilentGearItem(stack)) {
            return;
        }
        int nectarLevel = CoreEffectHandlers.level(stack, id("nectar"));
        if (nectarLevel <= 0) {
            return;
        }
        EquipmentSlotGroup slotGroup = EquipmentSlotGroup.ARMOR;
        if (stack.getItem() instanceof ArmorItem armorItem) {
            slotGroup = EquipmentSlotGroup.bySlot(armorItem.getEquipmentSlot());
        }
        float baseArmor = GearData.getProperties(stack).getNumber(GearProperties.ARMOR, 0.0F);
        double armorBonus = Math.max(1.5D * nectarLevel, baseArmor * 0.12D * nectarLevel);
        double toughnessBonus = 0.75D * nectarLevel;
        event.addModifier(
                Attributes.ARMOR,
                new AttributeModifier(NECTAR_ARMOR_MODIFIER, armorBonus, AttributeModifier.Operation.ADD_VALUE),
                slotGroup
        );
        event.addModifier(
                Attributes.ARMOR_TOUGHNESS,
                new AttributeModifier(NECTAR_TOUGHNESS_MODIFIER, toughnessBonus, AttributeModifier.Operation.ADD_VALUE),
                slotGroup
        );
    }

    private static void onLivingDamage(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }

        // Verac true armor-piercing damage (ignores armor/protection reduction)
        if (event.getSource().getEntity() instanceof Player attacker) {
            var data = entity.getPersistentData();
            if (data.hasUUID(VERAC_PIERCE_UUID)) {
                UUID markedAttacker = data.getUUID(VERAC_PIERCE_UUID);
                long markedTick = data.getLong(VERAC_PIERCE_TICK);
                data.remove(VERAC_PIERCE_UUID);
                data.remove(VERAC_PIERCE_TICK);
                if (markedAttacker.equals(attacker.getUUID())
                        && entity.level().getGameTime() - markedTick <= 1L) {
                    event.setNewDamage(Math.max(event.getNewDamage(), event.getOriginalDamage()));
                }
            }
        }

        // Nectar Core: armor Synergy & defense scaling (consumes Botania mana when loaded)
        int totalNectar = 0;
        for (ItemStack armor : entity.getArmorSlots()) {
            totalNectar += CoreEffectHandlers.level(armor, id("nectar"));
        }
        if (totalNectar > 0) {
            boolean manaPaid = !(entity instanceof Player player)
                    || !ModList.get().isLoaded("botania")
                    || BotaniaApiBridge.consumeManaForSynergy(player, totalNectar);
            if (manaPaid) {
                float reduction = Math.min(0.45F, totalNectar * 0.04F);
                event.setNewDamage(event.getNewDamage() * (1.0F - reduction));
            }
        }
    }

    private static void onCriticalHit(CriticalHitEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !event.isCriticalHit()) {
            return;
        }
        boolean ahrim = false;
        boolean dharok = false;
        boolean guthan = false;
        boolean torag = false;
        boolean verac = false;
        boolean karil = false;

        for (ItemStack armor : player.getArmorSlots()) {
            for (String family : WILL_FAMILIES) {
                if (!hasAncientWill(armor, family)) {
                    continue;
                }
                switch (family) {
                    case "ahrim" -> ahrim = true;
                    case "dharok" -> dharok = true;
                    case "guthan" -> guthan = true;
                    case "torag" -> torag = true;
                    case "verac" -> verac = true;
                    case "karil" -> karil = true;
                    default -> {
                    }
                }
            }
        }

        float multiplier = event.getDamageMultiplier();
        if (dharok) {
            multiplier *= 1.0F + (1.0F - player.getHealth() / player.getMaxHealth()) * 0.5F;
        }
        event.setDamageMultiplier(multiplier);

        if (guthan) {
            player.heal((float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier * 0.25F));
        }
        if (event.getTarget() instanceof LivingEntity target) {
            if (verac) {
                target.getPersistentData().putUUID(VERAC_PIERCE_UUID, player.getUUID());
                target.getPersistentData().putLong(VERAC_PIERCE_TICK, target.level().getGameTime());
            }
            if (ahrim) {
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 1));
            }
            if (torag) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            }
            if (karil) {
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
            }
        }
    }

    private static boolean hasAncientWill(ItemStack armor, String family) {
        if (armor.isEmpty()) {
            return false;
        }
        return CoreHelper.hasCore(armor, id(family))
                || CoreEffectHandlers.effectiveTraitLevel(armor, family) > 0
                || CompatReflection.getCustomBoolean(armor, "botania", "will_" + family, false)
                || (ModList.get().isLoaded("botania") && BotaniaApiBridge.hasAncientWill(armor, family));
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        int nectarLevel = CoreEffectHandlers.level(stack, id("nectar"));
        if (nectarLevel > 0 && stack.getItem() instanceof GearItem) {
            event.getToolTip().add(
                    Component.translatable("tooltip.sgex.nectar_synergy", nectarLevel, nectarLevel * 12)
                            .withStyle(ChatFormatting.GREEN)
            );
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
    }
}
