package hmjn023.sgex.module.compat.slashblade;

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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.setup.gear.GearTypes;

import java.util.Set;

/** Preserves SlashBlade custom stack data and integrates SGear stats/traits and 3 inheritance gimmicks. */
public final class SlashBladeModule implements SGEXModule {
    private static final ResourceLocation KONPAKU_FAMILY = ResourceLocation.fromNamespaceAndPath("sgex", "konpaku");
    private static final ResourceLocation KOSHIRAE_FAMILY = ResourceLocation.fromNamespaceAndPath("sgex", "koshirae");
    private static final ResourceLocation HIDDEN_PROUD_FAMILY =
            ResourceLocation.fromNamespaceAndPath("sgex", "hidden_proud");
    private static final TagKey<Item> PROUDSOULS_TAG =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("slashblade", "proudsouls"));

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> REFORGED_SLASHBLADE =
            ITEMS.register("reforged_slashblade", () -> new ReforgedSlashBladeItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> REFORGED_SLASHBLADE_BLUEPRINT =
            ITEMS.register("reforged_slashblade_blueprint", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> SLASHBLADE_BLADE = item("slashblade_blade");
    public static final DeferredHolder<Item, Item> SLASHBLADE_SAYA = item("slashblade_saya");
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
        neoForgeEventBus.addListener(SlashBladeModule::onBladeDamage);
        neoForgeEventBus.addListener(SlashBladeModule::onAnvilUpdate);
    }

    public static boolean isSlashBlade(ItemStack stack) {
        return stack != null && !stack.isEmpty() && (stack.getItem() instanceof ReforgedSlashBladeItem
                || CompatReflection.itemId(stack).map(id -> id.getNamespace().equals("slashblade")).orElse(false));
    }

    /** Copies SlashBlade data onto a catalyst or reforged blade, respecting SGEXConfig.SHOULD_CONSUME_SLASHBLADE. */
    public static boolean copyBladeData(ItemStack source, ItemStack target) {
        if (!isSlashBlade(source) || target == null || target.isEmpty()) {
            return false;
        }
        CustomData sourceData = source.get(DataComponents.CUSTOM_DATA);
        if (sourceData == null) {
            return false;
        }
        boolean fullInherit = SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get();
        if (fullInherit) {
            target.set(DataComponents.CUSTOM_DATA, sourceData);
            ItemEnchantments enchantments = source.get(DataComponents.ENCHANTMENTS);
            if (enchantments != null && !enchantments.isEmpty()) {
                EnchantmentHelper.setEnchantments(target, enchantments);
            }
            return true;
        }

        CompoundTag sourceTag = sourceData.copyTag();
        CompoundTag filtered = new CompoundTag();
        if (sourceTag.contains("bladeState")) {
            CompoundTag bladeState = sourceTag.getCompound("bladeState");
            CompoundTag appearanceState = new CompoundTag();
            for (String key : new String[]{"ModelName", "TextureName", "SpecialAttackType", "SpecialEffects"}) {
                if (bladeState.contains(key)) {
                    appearanceState.put(key, bladeState.get(key).copy());
                }
            }
            filtered.put("bladeState", appearanceState);
        }
        target.set(DataComponents.CUSTOM_DATA, CustomData.of(filtered));
        return true;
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
        int refine = CompatReflection.getCustomInt(weapon, "slashblade", "refine", 0);
        float baseDamage = slashBladeSource
                ? (float) Math.hypot(Math.max(0.0F, event.getNewDamage()), Math.max(0.0D, gearAttack + refine * 0.5D))
                : Math.max(event.getNewDamage(), (float) (gearAttack + refine * 0.5D));
        float finalDamage = CompatReflection.applyGearAttack(player, weapon, target, baseDamage, false);
        event.setNewDamage(finalDamage);
    }

    private static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!CoreHelper.isSilentGearItem(left) || right.isEmpty()) {
            return;
        }

        boolean isBladeHost = left.getItem() instanceof ReforgedSlashBladeItem;
        if ((isBladeHost || CoreHelper.hasCore(left, KOSHIRAE_FAMILY))
                && right.is(CATALYST_SLASHBLADE.get())) {
            ItemStack output = left.copy();
            CustomData catalystData = right.get(DataComponents.CUSTOM_DATA);
            if (catalystData != null) {
                output.set(DataComponents.CUSTOM_DATA, catalystData);
            }
            if (SGEXConfig.SHOULD_CONSUME_SLASHBLADE.get()) {
                mergeEnchantments(output, right.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
            }
            event.setOutput(output);
            event.setCost(3);
            event.setMaterialCost(1);
            return;
        }

        if ((isBladeHost || CoreHelper.hasCore(left, HIDDEN_PROUD_FAMILY)) && isProudSoul(right)) {
            ItemStack output = left.copy();
            int count = right.getCount();
            int currentProud = CompatReflection.getCustomInt(output, "slashblade", "proud_soul", 0);
            int currentRefine = CompatReflection.getCustomInt(output, "slashblade", "refine", 0);
            CompatReflection.setCustomInt(output, "slashblade", "proud_soul", currentProud + 100 * count);
            CompatReflection.setCustomInt(output, "slashblade", "refine", currentRefine + 1);
            if (right.isEnchanted()) {
                double chance = proudSoulEnchantChance(right);
                if (chance >= 1.0D || event.getPlayer().getRandom().nextDouble() < chance) {
                    mergeEnchantments(output, EnchantmentHelper.getEnchantmentsForCrafting(right));
                }
            }
            event.setOutput(output);
            event.setCost(Math.max(1, count));
            event.setMaterialCost(count);
            return;
        }

        if ((isBladeHost || CoreHelper.hasCore(left, KONPAKU_FAMILY))
                && right.getItem() instanceof EnchantedBookItem) {
            ItemEnchantments bookEnchants = EnchantmentHelper.getEnchantmentsForCrafting(right);
            if (!bookEnchants.isEmpty()) {
                ItemStack output = left.copy();
                mergeEnchantments(output, bookEnchants);
                event.setOutput(output);
                event.setCost(Math.max(1, bookEnchants.size() * 2));
                event.setMaterialCost(1);
            }
        }
    }

    private static boolean isReforgedOrSlashBladeHost(ItemStack stack) {
        if (!CoreHelper.isSilentGearItem(stack)) {
            return false;
        }
        return stack.getItem() instanceof ReforgedSlashBladeItem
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
