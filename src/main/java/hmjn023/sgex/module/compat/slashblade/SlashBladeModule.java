package hmjn023.sgex.module.compat.slashblade;

import mods.flammpfeil.slashblade.registry.slashblade.SlashBladeDefinition;
import net.minecraft.core.HolderLookup;
import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.event.BladeMotionEvent;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import mods.flammpfeil.slashblade.event.handler.InputCommandEvent;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.item.SwordType;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.network.chat.Component;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.config.SGEXConfig;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.setup.gear.GearTypes;
import net.silentchaos512.gear.setup.gear.PartTypes;
import net.silentchaos512.gear.item.MainPartItem;
import net.silentchaos512.gear.item.CompoundPartItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * Full SlashBlade: Resharped integration for Silent Gear:
 * native {@link ItemSlashBlade} + {@link GearItem} blade, standing dropped blade entity,
 * client 3D rendering hooks, combat/summoned-sword/input events, and Koshirae / Hidden Proud / Konpaku cores.
 */
public final class SlashBladeModule implements SGEXModule {
    public static ItemStack exampleSource(HolderLookup.Provider access) {
        return access.lookup(SlashBladeDefinition.REGISTRY_KEY)
                .flatMap(registry -> registry.get(net.minecraft.resources.ResourceKey.create(
                        SlashBladeDefinition.REGISTRY_KEY, ResourceLocation.parse("slashblade:yamato"))))
                .map(holder -> holder.value().getBlade(access)).orElse(ItemStack.EMPTY);
    }

    private static final Logger LOGGER = LoggerFactory.getLogger("sgex");
    private static final Set<String> APPEARANCE_KEYS = Set.of(
            "ModelName", "TextureName", "StandbyRenderType", "adjustXYZ", "firstPersonOffsetXYZ",
            "SpecialAttackType", "SpecialEffects"
    );
    private static final ResourceLocation KONPAKU_FAMILY = ResourceLocation.fromNamespaceAndPath("sgex", "konpaku");
    private static final ResourceLocation KOSHIRAE_FAMILY = ResourceLocation.fromNamespaceAndPath("sgex", "koshirae");
    private static final ResourceLocation HIDDEN_PROUD_FAMILY =
            ResourceLocation.fromNamespaceAndPath("sgex", "hidden_proud");
    private static final TagKey<Item> PROUDSOULS_TAG =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("slashblade", "proudsouls"));
    private static final Set<net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment>>
            DISALLOWED_ENCHANTMENTS = Set.of(
                    Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.SHARPNESS,
                    Enchantments.BANE_OF_ARTHROPODS, Enchantments.SMITE, Enchantments.FIRE_ASPECT,
                    Enchantments.KNOCKBACK, Enchantments.LOOTING
            );

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, SGEX.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<SBToolItemEntity>> SB_TOOL_ENTITY =
            ENTITY_TYPES.register(
                    "reforged_slashblade",
                    () -> EntityType.Builder.<SBToolItemEntity>of(SBToolItemEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(6)
                            .updateInterval(20)
                            .build("reforged_slashblade")
            );

    public static final DeferredHolder<Item, Item> REFORGED_SLASHBLADE =
            ITEMS.register("reforged_slashblade", () -> new NativeReforgedSlashBladeItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> REFORGED_SLASHBLADE_BLUEPRINT =
            ITEMS.register("reforged_slashblade_blueprint", () -> new ReusableSlashBladeBlueprintItem(new Item.Properties()));
    public static final DeferredHolder<Item, MainPartItem> SLASHBLADE_BLADE = ITEMS.register("slashblade_blade",
            () -> new MainPartItem(GearTypes.SWORD::get, new Item.Properties()));
    public static final DeferredHolder<Item, CompoundPartItem> SLASHBLADE_SAYA = ITEMS.register("slashblade_saya",
            () -> new CompoundPartItem(PartTypes.ROD::get, new Item.Properties()));
    public static final DeferredHolder<Item, Item> CATALYST_SLASHBLADE = item("catalyst_slashblade");
    public static final DeferredHolder<Item, Item> KONPAKU_CORE = core("konpaku_core", "konpaku");
    public static final DeferredHolder<Item, Item> KOSHIRAE_CORE = core("koshirae_core", "koshirae");
    public static final DeferredHolder<Item, Item> HIDDEN_PROUD_CORE = core("hidden_proud_core", "hidden_proud");
    public static final SGEXModuleRegistry.ModuleSpec SPEC = new SGEXModuleRegistry.ModuleSpec(
            "slashblade", Set.of("slashblade"), null, SlashBladeModule.class.getName()
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        neoForgeEventBus.addListener(SlashBladeModule::onBladeDamage);
        neoForgeEventBus.addListener(SlashBladeModule::onAnvilUpdate);
        neoForgeEventBus.addListener(SlashBladeModule::onSummonedSwordHit);
        neoForgeEventBus.addListener(SlashBladeModule::onInputCommand);
        neoForgeEventBus.addListener(SlashBladeModule::onBladeMotion);
    }

    @Override
    public void initializeClient(IEventBus modEventBus) {
        try {
            Class<?> hook = Class.forName(
                    "hmjn023.sgex.module.compat.slashblade.SlashBladeClientHooks",
                    true,
                    SlashBladeModule.class.getClassLoader()
            );
            hook.getMethod("register", IEventBus.class).invoke(null, modEventBus);
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.error("Failed to initialize SlashBlade client hooks", exception);
        }
    }

    public static boolean isSlashBlade(ItemStack stack) {
        return stack != null && !stack.isEmpty() && (stack.getItem() instanceof ReforgedSlashBladeItem
                || stack.getItem() instanceof NativeReforgedSlashBladeItem
                || stack.getItem() instanceof ItemSlashBlade
                || CompatReflection.itemId(stack).map(id -> id.getNamespace().equals("slashblade")).orElse(false));
    }

    public static boolean hasKoshirae(ItemStack stack) {
        return stack != null && !stack.isEmpty() && (CoreHelper.hasCore(stack, KOSHIRAE_FAMILY)
                || stack.getOrDefault(SGEXDataComponents.RECONSTRUCTION_CATALYST.get(),
                        ItemContainerContents.EMPTY).copyOne().is(CATALYST_SLASHBLADE.get()));
    }

    /** Copies SlashBlade data onto a catalyst or reforged blade, respecting SGEXConfig.SHOULD_CONSUME_SLASHBLADE. */
    public static boolean copyBladeData(ItemStack source, ItemStack target) {
        return copyBladeData(source, target, SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get());
    }

    public static boolean copyBladeData(ItemStack source, ItemStack target, boolean fullInherit) {
        if (!isSlashBlade(source) || target == null || target.isEmpty()) {
            return false;
        }
        if (target.is(CATALYST_SLASHBLADE.get())) {
            target.set(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get(), fullInherit);
        }
        // Koshirae compares each counter even when the original blade stays in the smithing table.
        if (target.is(CATALYST_SLASHBLADE.get())) {
            BladeStateAccess.of(source).ifPresent(state -> CustomData.update(DataComponents.CUSTOM_DATA, target, tag -> {
                CompoundTag progress = new CompoundTag();
                progress.putInt("souls", state.getProudSoulCount());
                progress.putInt("kills", state.getKillCount());
                progress.putInt("refine", state.getRefine());
                tag.put("sgex_koshirae_progress", progress);
            }));
        }
        boolean copied = false;

        // Native 1.21.1 SlashBlade DataComponent state transfer
        var sourceStateOpt = BladeStateAccess.of(source);
        if (sourceStateOpt.isPresent()) {
            ISlashBladeState srcState = sourceStateOpt.get();
            var targetStateOpt = BladeStateAccess.of(target);
            if (targetStateOpt.isPresent()) {
                copyNativeState(srcState, targetStateOpt.get(), fullInherit);
                copied = true;
            } else {
                // Store serialized bladeState inside catalyst CUSTOM_DATA for later Koshirae/forging transfer
                CompoundTag tag = target.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                CompoundTag serialized = srcState.serializeNBT();
                if (!fullInherit) {
                    CompoundTag appearance = new CompoundTag();
                    for (String key : APPEARANCE_KEYS) {
                        if (serialized.contains(key)) {
                            appearance.put(key, serialized.get(key).copy());
                        }
                    }
                    tag.put("bladeState", appearance);
                } else {
                    tag.put("bladeState", serialized);
                }
                target.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                copied = true;
            }
        }

        CustomData sourceData = source.get(DataComponents.CUSTOM_DATA);
        if (sourceData != null) {
            if (fullInherit) {
                CompoundTag targetTag = target.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                // Do not discard the serialized native state already placed on a catalyst.
                CompoundTag serialized = targetTag.contains("bladeState")
                        ? targetTag.getCompound("bladeState").copy() : null;
                targetTag.merge(sourceData.copyTag());
                if (serialized != null) {
                    targetTag.put("bladeState", serialized);
                }
                target.set(DataComponents.CUSTOM_DATA, CustomData.of(targetTag));
            } else if (!copied) {
                CompoundTag sourceTag = sourceData.copyTag();
                CompoundTag filtered = new CompoundTag();
                if (sourceTag.contains("bladeState")) {
                    CompoundTag bladeState = sourceTag.getCompound("bladeState");
                    CompoundTag appearanceState = new CompoundTag();
                    for (String key : APPEARANCE_KEYS) {
                        if (bladeState.contains(key)) {
                            appearanceState.put(key, bladeState.get(key).copy());
                        }
                    }
                    filtered.put("bladeState", appearanceState);
                }
                target.set(DataComponents.CUSTOM_DATA, CustomData.of(filtered));
            }
            copied = true;
        }

        if (fullInherit) {
            ItemEnchantments enchantments = source.get(DataComponents.ENCHANTMENTS);
            if (enchantments != null && !enchantments.isEmpty()) {
                EnchantmentHelper.setEnchantments(target, enchantments);
            }
        }
        return copied;
    }

    private static void copyNativeState(ISlashBladeState src, ISlashBladeState dst, boolean fullInherit) {
        applySerializedBladeState(src.serializeNBT(), dst, fullInherit);
    }

    private static void applySerializedBladeState(CompoundTag source, ISlashBladeState dst, boolean fullInherit) {
        // Deserialize a complete state: old catalysts and non-consuming catalysts may contain
        // only appearance keys, while SlashBlade's deserializer expects several other keys.
        CompoundTag merged = dst.serializeNBT();
        int proud = dst.getProudSoulCount();
        int kills = dst.getKillCount();
        int refine = dst.getRefine();
        if (fullInherit) {
            merged.merge(source);
            merged.putInt("proudSoul", Math.max(proud, source.getInt("proudSoul")));
            merged.putInt("killCount", Math.max(kills, source.getInt("killCount")));
            merged.putInt("RepairCounter", Math.max(refine, source.getInt("RepairCounter")));
        } else {
            for (String key : APPEARANCE_KEYS) {
                if (source.contains(key)) {
                    merged.put(key, source.get(key).copy());
                }
            }
        }
        dst.deserializeNBT(merged);
        // An absent list means an empty set; do not retain effects from the old blade.
        dst.setSpecialEffects(source.getList("SpecialEffects", Tag.TAG_STRING));
    }

    public static void applyCatalystStateToBlade(ItemStack catalyst, ItemStack blade) {
        boolean fullInherit = catalyst.getOrDefault(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get(),
                catalyst.has(SGEXDataComponents.CATALYST_SOURCE.get()));
        var catalystState = BladeStateAccess.of(catalyst);
        var bladeState = BladeStateAccess.of(blade);
        if (catalystState.isPresent() && bladeState.isPresent()) {
            copyNativeState(catalystState.get(), bladeState.get(), fullInherit);
        } else {
            CustomData catalystData = catalyst.get(DataComponents.CUSTOM_DATA);
            if (catalystData != null) {
                CompoundTag tag = catalystData.copyTag();
                if (bladeState.isPresent() && tag.contains("bladeState")) {
                    CompoundTag serialized = tag.getCompound("bladeState");
                    applySerializedBladeState(serialized, bladeState.get(), fullInherit);
                }
                CompoundTag bladeTag = blade.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                bladeTag.put("bladeState", tag.getCompound("bladeState").copy());
                blade.set(DataComponents.CUSTOM_DATA, CustomData.of(bladeTag));
            }
        }
    }

    private static void onBladeDamage(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (!isReforgedOrSlashBladeHost(weapon)) {
            return;
        }
        boolean slashBladeSource = CompatReflection.matchesModSource(event.getSource(), "slashblade");
        boolean directMelee = event.getSource().getDirectEntity() == player;
        if (!slashBladeSource && !directMelee) {
            return;
        }
        LivingEntity target = event.getEntity();
        double gearAttack = CompatReflection.gearAttackDamage(weapon);
        int refine = getEffectiveRefine(weapon);
        float baseDamage = slashBladeSource
                ? (float) Math.hypot(Math.max(0.0F, event.getNewDamage()), Math.max(0.0D, gearAttack + refine * 0.5D))
                : Math.max(event.getNewDamage(), (float) (gearAttack + refine * 0.5D));
        float finalDamage = CompatReflection.applyGearAttack(player, weapon, target, baseDamage, false);
        event.setNewDamage(finalDamage);
    }

    private static void onSummonedSwordHit(SlashBladeEvent.SummonedSwordOnHitEntityEvent event) {
        if (!(event.getTarget() instanceof LivingEntity target)) {
            return;
        }
        if (!(event.getSummonedSword().getShooter() instanceof Player player)) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (!isReforgedOrSlashBladeHost(weapon)) {
            return;
        }
        float baseDamage = (float) Math.max(1.0D, event.getSummonedSword().getDamage());
        float adjusted = CompatReflection.applyGearAttack(player, weapon, target, baseDamage, false);
        if (adjusted > baseDamage) {
            event.getSummonedSword().setDamage(adjusted);
        }
    }

    private static void onInputCommand(InputCommandEvent event) {
        ItemStack mainHand = event.getEntity().getMainHandItem();
        if (mainHand.getItem() instanceof NativeReforgedSlashBladeItem) {
            syncGearStatsToBladeState(mainHand);
        }
    }

    private static void onBladeMotion(BladeMotionEvent event) {
        ItemStack mainHand = event.getEntity().getMainHandItem();
        if (mainHand.getItem() instanceof NativeReforgedSlashBladeItem) {
            syncGearStatsToBladeState(mainHand);
        }
    }

    private static void syncGearStatsToBladeState(ItemStack stack) {
        BladeStateAccess.of(stack).ifPresent(state -> {
            double gearDamage = CompatReflection.gearAttackDamage(stack);
            if (gearDamage > 0.0D) {
                state.setBaseAttackModifier((float) gearDamage);
            }
            int customRefine = CompatReflection.getCustomInt(stack, "slashblade", "refine", 0);
            if (customRefine > state.getRefine()) {
                state.setRefine(customRefine);
            }
        });
    }

    public static int getEffectiveRefine(ItemStack weapon) {
        int customRefine = CompatReflection.getCustomInt(weapon, "slashblade", "refine", 0);
        int nativeRefine = BladeStateAccess.of(weapon).map(ISlashBladeState::getRefine).orElse(0);
        return Math.max(customRefine, nativeRefine);
    }

    public static ItemStack bewitchedExample(ItemStack blade, HolderLookup.Provider access) {
        ItemStack example = blade.copy();
        example.set(DataComponents.CUSTOM_NAME, Component.translatable("tooltip.sgex.koshirae.input"));
        example.enchant(access.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 1);
        return example;
    }

    public static ItemStack applyKoshirae(ItemStack left, ItemStack right) {
        if (!left.is(REFORGED_SLASHBLADE.get()) || !right.is(CATALYST_SLASHBLADE.get())
                || !SwordType.from(left).contains(SwordType.BEWITCHED)
                || !right.has(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get())
                        && !right.has(SGEXDataComponents.CATALYST_SOURCE.get())) return ItemStack.EMPTY;
        ItemStack output = left.copy();
        var before = BladeStateAccess.of(left).orElseThrow();
        var progress = right.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
                .getCompound("sgex_koshirae_progress");
        applyCatalystStateToBlade(right, output);
        var after = BladeStateAccess.of(output).orElseThrow();
        after.setProudSoulCount(Math.max(after.getProudSoulCount(),
                Math.max(before.getProudSoulCount(), progress.getInt("souls"))));
        after.setKillCount(Math.max(after.getKillCount(), Math.max(before.getKillCount(), progress.getInt("kills"))));
        after.setRefine(Math.max(after.getRefine(), Math.max(before.getRefine(), progress.getInt("refine"))));
        if (right.getOrDefault(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get(),
                right.has(SGEXDataComponents.CATALYST_SOURCE.get()))) {
            mergeEnchantments(output, right.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        }
        output.set(SGEXDataComponents.RECONSTRUCTION_CATALYST.get(),
                ItemContainerContents.fromItems(java.util.List.of(right.copyWithCount(1))));
        return output;
    }

    private static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!CoreHelper.isSilentGearItem(left) || right.isEmpty()) {
            return;
        }

        boolean isBladeHost = left.getItem() instanceof ReforgedSlashBladeItem
                || left.getItem() instanceof NativeReforgedSlashBladeItem;
        if (right.is(CATALYST_SLASHBLADE.get())) {
            ItemStack output;
            if (isBladeHost) {
                output = applyKoshirae(left, right);
                if (output.isEmpty()) return;
            } else if (CoreHelper.hasCore(left, KOSHIRAE_FAMILY)) {
                output = left.copy();
                applyCatalystStateToBlade(right, output);
                if (right.getOrDefault(SGEXDataComponents.SLASHBLADE_FULL_INHERIT.get(),
                        right.has(SGEXDataComponents.CATALYST_SOURCE.get()))) {
                    mergeEnchantments(output, right.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
                }
            } else {
                return;
            }
            event.setOutput(output);
            event.setCost(3);
            event.setMaterialCost(1);
            return;
        }

        if ((isBladeHost || CoreHelper.hasCore(left, HIDDEN_PROUD_FAMILY)) && isProudSoul(right)) {
            ItemStack output = left.copy();
            int count = right.getCount();
            ItemEnchantments soulEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(right);
            if (hasDisallowedEnchantment(soulEnchantments)) {
                return;
            }
            int enchantability = Math.max(0, right.getItem().getEnchantmentValue());
            int currentProud = Math.max(CompatReflection.getCustomInt(output, "slashblade", "proud_soul", 0),
                    BladeStateAccess.of(output).map(ISlashBladeState::getProudSoulCount).orElse(0));
            int currentRefine = getEffectiveRefine(output);
            int newProud = (int) Math.min(Integer.MAX_VALUE,
                    (long) currentProud + (long) Math.min(5000, enchantability * 10L) * count);
            int refineLimit = Math.max(10, enchantability);
            int newRefine = currentRefine < refineLimit ? Math.min(refineLimit, currentRefine + count) : currentRefine;
            CompatReflection.setCustomInt(output, "slashblade", "proud_soul", newProud);
            CompatReflection.setCustomInt(output, "slashblade", "refine", newRefine);
            BladeStateAccess.of(output).ifPresent(state -> {
                state.setProudSoulCount(newProud);
                state.setRefine(newRefine);
                if (newRefine > currentRefine && newRefine < 200) {
                    state.setMaxDamage(state.getMaxDamage() + 1);
                }
                CustomData soulData = right.get(DataComponents.CUSTOM_DATA);
                if (soulData != null) {
                    CompoundTag soulTag = soulData.copyTag();
                    if (soulTag.contains("SpecialAttackType")) {
                        ResourceLocation sa = ResourceLocation.tryParse(soulTag.getString("SpecialAttackType"));
                        if (sa != null) {
                            state.setSlashArtsKey(sa);
                        }
                    } else if (soulTag.contains("SpecialEffectType")) {
                        ResourceLocation effect = ResourceLocation.tryParse(soulTag.getString("SpecialEffectType"));
                        if (effect != null) {
                            state.addSpecialEffect(effect);
                        }
                    }
                }
            });
            if (!soulEnchantments.isEmpty()) {
                double chance = proudSoulEnchantChance(right);
                ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(
                        EnchantmentHelper.getEnchantmentsForCrafting(output));
                for (var entry : soulEnchantments.entrySet()) {
                    for (int i = 0; i < count; i++) {
                        if (chance >= 1.0D || event.getPlayer().getRandom().nextDouble() < chance) {
                            int current = enchantments.getLevel(entry.getKey());
                            int incoming = entry.getIntValue();
                            int combined = current == incoming ? current + 1 : Math.max(current, incoming);
                            enchantments.set(entry.getKey(), Math.min(combined, entry.getKey().value().getMaxLevel()));
                        }
                    }
                }
                EnchantmentHelper.setEnchantments(output, enchantments.toImmutable());
            }
            event.setOutput(output);
            event.setCost(Math.max(1, count));
            event.setMaterialCost(count);
            return;
        }

        if ((isBladeHost || CoreHelper.hasCore(left, KONPAKU_FAMILY))
                && right.getItem() instanceof EnchantedBookItem) {
            ItemEnchantments bookEnchants = EnchantmentHelper.getEnchantmentsForCrafting(right);
            if (!bookEnchants.isEmpty() && !hasDisallowedEnchantment(bookEnchants)) {
                ItemStack output = left.copy();
                mergeBladeEnchantments(output, bookEnchants);
                event.setOutput(output);
                event.setCost(Math.max(1, bookEnchants.size() * 2));
                event.setMaterialCost(1);
            }
        }
    }

    public static boolean isReforgedOrSlashBladeHost(ItemStack stack) {
        if (!CoreHelper.isSilentGearItem(stack)) {
            return false;
        }
        return stack.getItem() instanceof ReforgedSlashBladeItem
                || stack.getItem() instanceof NativeReforgedSlashBladeItem
                || CoreHelper.hasCore(stack, KONPAKU_FAMILY)
                || CoreHelper.hasCore(stack, KOSHIRAE_FAMILY)
                || CoreHelper.hasCore(stack, HIDDEN_PROUD_FAMILY);
    }

    private static boolean isProudSoul(ItemStack stack) {
        return stack.is(PROUDSOULS_TAG) || CompatReflection.itemId(stack)
                .map(id -> id.getNamespace().equals("slashblade") && id.getPath().contains("proudsoul"))
                .orElse(false);
    }

    private static double proudSoulEnchantChance(ItemStack stack) {
        String path = CompatReflection.itemId(stack).map(ResourceLocation::getPath).orElse("");
        if (path.contains("trapezohedron") || path.contains("sphere")) {
            return 1.0D;
        }
        if (path.contains("ingot")) {
            return 0.75D;
        }
        if (path.contains("tiny")) {
            return 0.25D;
        }
        return 0.5D;
    }

    private static void mergeEnchantments(ItemStack target, ItemEnchantments additions) {
        if (additions.isEmpty()) {
            return;
        }
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(target));
        additions.entrySet().forEach(entry -> {
            int existing = mutable.getLevel(entry.getKey());
            int incoming = entry.getIntValue();
            mutable.set(entry.getKey(), existing == incoming ? existing + 1 : Math.max(existing, incoming));
        });
        EnchantmentHelper.setEnchantments(target, mutable.toImmutable());
    }

    private static boolean hasDisallowedEnchantment(ItemEnchantments enchantments) {
        return enchantments.keySet().stream().anyMatch(holder -> DISALLOWED_ENCHANTMENTS.stream().anyMatch(holder::is));
    }

    private static void mergeBladeEnchantments(ItemStack target, ItemEnchantments additions) {
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(target));
        additions.entrySet().forEach(entry -> {
            int existing = merged.getLevel(entry.getKey());
            int incoming = entry.getIntValue();
            int combined = existing == incoming ? existing + 1 : Math.max(existing, incoming);
            merged.set(entry.getKey(), Math.min(combined, entry.getKey().value().getMaxLevel()));
        });
        EnchantmentHelper.setEnchantments(target, merged.toImmutable());
    }

    private static DeferredHolder<Item, Item> item(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1)));
    }

    private static DeferredHolder<Item, Item> core(String id, String family) {
        return ITEMS.register(id, () -> new SlashBladeCoreItem(new Item.Properties(), family));
    }

    private static final class SlashBladeCoreItem extends Item {
        private final String family;

        private SlashBladeCoreItem(Properties properties, String family) {
            super(properties.stacksTo(1));
            this.family = family;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack coreStack = player.getItemInHand(hand);
            ItemStack gearStack = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                    ? InteractionHand.OFF_HAND
                    : InteractionHand.MAIN_HAND);
            if (!CoreHelper.isSilentGearItem(gearStack)
                    || !((GearItem) gearStack.getItem()).getGearType().matches(GearTypes.WEAPON.get())) {
                return InteractionResultHolder.pass(coreStack);
            }
            if (level.isClientSide) {
                return InteractionResultHolder.success(coreStack);
            }

            CoreAttachment attachment = new CoreAttachment(
                    BuiltInRegistries.ITEM.getKey(this),
                    ResourceLocation.fromNamespaceAndPath("sgex", family),
                    1,
                    true,
                    true,
                    false,
                    coreStack.getComponentsPatch()
            );
            InstalledCores installed = CoreHelper.getInstalledCores(gearStack)
                    .with(attachment, CoreInstallMode.PROGRESSION)
                    .orElse(null);
            if (installed == null) {
                return InteractionResultHolder.fail(coreStack);
            }
            gearStack.set(SGEXDataComponents.CORES.get(), installed);
            coreStack.shrink(1);
            player.getCooldowns().addCooldown(this, 5);
            return InteractionResultHolder.sidedSuccess(coreStack, false);
        }
    }
}
