// SPDX-License-Identifier: GPL-3.0-only
// Integration based on TicEXTaczModule (GPL-3.0-only), (c) 2025, 2026 Moffy.
// Adapted for Silent Gear by hmjn023, 2026-12-30. See THIRD_PARTY_NOTICES.md.

package hmjn023.sgex.module.compat.tacz;

import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.HolderLookup;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.common.GunDamageSourcePart;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.api.event.common.GunMeleeEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.entity.EntityKineticBullet;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.SGEXModule;
import hmjn023.sgex.module.SGEXModuleRegistry;
import hmjn023.sgex.module.compat.draconicevolution.DraconicDamageSources;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import hmjn023.sgex.module.compat.fantasyending.FantasyEndingModule;
import hmjn023.sgex.module.compat.draconicevolution.DraconicEvolutionModule;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.api.property.GearPropertyGroups;
import net.silentchaos512.gear.setup.SgRegistries;
import net.silentchaos512.gear.setup.gear.GearTypes;
import net.silentchaos512.gear.util.GearHelper;

import java.util.Set;

/** Combines TaCZ bullet and gunstock melee damage with SGear attack stats, crits, and traits. */
public final class TaCZModule implements SGEXModule {
    public static ItemStack exampleSource(HolderLookup.Provider access) {
        return GunItemBuilder.create().setId(ResourceLocation.parse("tacz:ak47"))
                .setAmmoCount(7).setFireMode(FireMode.AUTO).build(access);
    }

    // Server-only. Never debit a copy, or a different gun with the same TaCZ id.
    private static final java.util.Map<Entity, ItemStack> LIVE_GUNS = new java.util.WeakHashMap<>();
    private static final String FIRING_GUN = "sgex:blitz_firing_gun";
    // Standard ranged gear omits ATTACK_DAMAGE. Keep ranged matching and calculate
    // the material attack stat alongside the projectile properties for Blitz Guns.
    private static final DeferredRegister<GearType> GEAR_TYPES =
            DeferredRegister.create(SgRegistries.GEAR_TYPE_KEY, SGEX.MODID);
    static final DeferredHolder<GearType, GearType> BLITZ_TYPE = GEAR_TYPES.register("blitz_gun",
            () -> GearType.Builder.of(GearTypes.RANGED_WEAPON)
                    .relevantPropertyGroups(GearPropertyGroups.SPECIAL, GearPropertyGroups.GENERAL,
                            GearPropertyGroups.PROJECTILE, GearPropertyGroups.ATTACK)
                    .build());

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGEX.MODID);
    public static final DeferredHolder<Item, Item> BLITZ_GUN =
            ITEMS.register("blitz_gun", BlitzGunItem::new);
    public static final DeferredHolder<Item, Item> BLITZ_GUN_BLUEPRINT =
            ITEMS.register("blitz_gun_blueprint", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> CATALYST_KINETIC_GUN =
            ITEMS.register("catalyst_kinetic_gun", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final SGEXModuleRegistry.ModuleSpec SPEC = new SGEXModuleRegistry.ModuleSpec(
            "tacz", Set.of("tacz"), null, TaCZModule.class.getName()
    );

    @Override
    public void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus) {
        GEAR_TYPES.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(TaCZModule::addGearComponents);
        neoForgeEventBus.addListener(TaCZModule::onGunDamage);
        neoForgeEventBus.addListener(TaCZModule::onBulletHit);
        neoForgeEventBus.addListener(TaCZModule::onBulletHitPost);
        neoForgeEventBus.addListener(TaCZModule::onDamageApplied);
        neoForgeEventBus.addListener(TaCZModule::onBulletKill);
        neoForgeEventBus.addListener(TaCZModule::onShoot);
        neoForgeEventBus.addListener(TaCZModule::onMelee);
        neoForgeEventBus.addListener(TaCZModule::onFire);
        neoForgeEventBus.addListener(TaCZModule::onBulletJoin);
    }

    @Override
    public void initializeClient(IEventBus modEventBus) {
        modEventBus.addListener(TaCZClientHooks::onClientSetup);
    }

    private static void addGearComponents(ModifyDefaultComponentsEvent event) {
        event.modify(BLITZ_GUN.get(), builder -> builder.set(DataComponents.MAX_DAMAGE, 1).set(DataComponents.DAMAGE, 0));
    }

    private static void onShoot(GunShootEvent event) {
        ItemStack gun = event.getGunItemStack();
        if (gun.getItem() instanceof BlitzGunItem && GearHelper.isBroken(gun)) {
            event.setCanceled(true);
        }
    }

    private static void onMelee(GunMeleeEvent event) {
        ItemStack gun = event.getGunItemStack();
        if (gun != null && gun.getItem() instanceof BlitzGunItem && GearHelper.isBroken(gun)) {
            event.setCanceled(true);
        }
    }

    private static void onFire(GunFirePostEvent event) {
        ItemStack gun = event.getGunItemStack();
        if (event.getLogicalSide().isServer() && gun.getItem() instanceof BlitzGunItem) {
            GearHelper.attemptDamage(gun, 1, event.getShooter(), InteractionHand.MAIN_HAND);
        }
    }

    private static void onBulletJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()
                || !(event.getEntity() instanceof EntityKineticBullet bullet)
                || bullet.getPersistentData().contains(FIRING_GUN)
                || !(bullet.getOwner() instanceof Player player)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof BlitzGunItem gun && !GearHelper.isBroken(held)
                && gun.getGunId(held).equals(bullet.getGunId())) {
            LIVE_GUNS.put(bullet, held);
            bullet.getPersistentData().put(FIRING_GUN, held.copyWithCount(1).save(bullet.registryAccess()));
        }
    }

    private static void onBulletHit(EntityHurtByGunEvent.Pre event) {
        if (!event.getLogicalSide().isServer()
                || !(event.getAttacker() instanceof Player player)) {
            return;
        }
        Entity hit = event.getHurtEntity();
        if (hit instanceof PartEntity<?> part) {
            hit = part.getParent();
        }
        if (!(hit instanceof LivingEntity target)) {
            return;
        }
        ItemStack held = firingGun(event.getBullet());
        if (!(held.getItem() instanceof BlitzGunItem gun) || GearHelper.isBroken(held)
                || !gun.getGunId(held).equals(event.getGunId())) {
            return;
        }
        ItemStack live = liveGun(event.getBullet(), player);
        float bulletDamage = live.isEmpty() ? event.getBaseAmount()
                : DraconicEvolutionModule.projectileDamage(player, live, event.getBaseAmount());
        float combined = combineDamage(bulletDamage, CompatReflection.gearAttackDamage(held));
        DamageSource source = event.getDamageSource(GunDamageSourcePart.NON_ARMOR_PIERCING);
        // TiCEX's enchantment supplier applies melee damage bonuses to mobs only.
        if (source != null && target instanceof Mob && player.level() instanceof ServerLevel serverLevel) {
            combined = EnchantmentHelper.modifyDamage(serverLevel, held, target, source, combined);
        }
        event.setBaseAmount(CompatReflection.applyGearAttackTraits(player, held, target, combined));
        if (source != null) {
            event.setDamageSource(GunDamageSourcePart.NON_ARMOR_PIERCING,
                    DraconicDamageSources.forExternalGear(player, held, source));
        }
        // TaCZ applies two independent hurt calls. Preserve the piercing damage type
        // and dispatch the upgrades once in the gun's post event.
        var piercing = event.getDamageSource(GunDamageSourcePart.ARMOR_PIERCING);
        if (piercing != null) {
            event.setDamageSource(GunDamageSourcePart.ARMOR_PIERCING, DraconicDamageSources.markExternal(piercing, held));
        }
        if (!event.isHeadShot() && CompatReflection.isGearCrit(player, held, false)) {
            event.setHeadshot(true);
            event.setHeadshotMultiplier(1.5F);
        }
    }

    private static void onDamageApplied(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0) DraconicDamageSources.recordHit(event.getSource());
    }

    private static void onBulletHitPost(EntityHurtByGunEvent.Post event) {
        if (!event.getLogicalSide().isServer() || !(event.getAttacker() instanceof Player player)) {
            return;
        }
        Entity hit = event.getHurtEntity();
        if (hit instanceof PartEntity<?> part) {
            hit = part.getParent();
        }
        if (!(hit instanceof LivingEntity target)) {
            return;
        }
        ItemStack shotGun = firingGun(event.getBullet());
        applyPostHitEnchantments(player, shotGun, target, event.getGunId());

        DamageSource source = event.getDamageSource(GunDamageSourcePart.NON_ARMOR_PIERCING);
        if (!DraconicDamageSources.dealtDamage(source)
                && !DraconicDamageSources.dealtDamage(event.getDamageSource(GunDamageSourcePart.ARMOR_PIERCING))) {
            return;
        }
        FantasyEndingModule.afterExternalHit(player, shotGun, target);
        // Energy must be debited from the live item, never the shot snapshot.
        ItemStack weapon = liveGun(event.getBullet(), player);
        if (!(weapon.getItem() instanceof BlitzGunItem gun) || GearHelper.isBroken(weapon)
                || !gun.getGunId(weapon).equals(event.getGunId())) {
            return;
        }
        if (source != null) {
            DraconicEvolutionModule.afterExternalHit(player, weapon, target, source);
        }
    }

    private static void onBulletKill(EntityKillByGunEvent event) {
        if (event.getLogicalSide().isServer() && event.getAttacker() instanceof Player player) {
            applyPostHitEnchantments(player, firingGun(event.getBullet()),
                    event.getKilledEntity(), event.getGunId());
        }
    }

    private static ItemStack liveGun(Entity bullet, Player player) {
        var gun = LIVE_GUNS.get(bullet);
        if (gun == null || gun.isEmpty() || GearHelper.isBroken(gun)) return ItemStack.EMPTY;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) == gun) return gun;
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack firingGun(Entity bullet) {
        Tag savedGun = bullet.getPersistentData().get(FIRING_GUN);
        return savedGun == null ? ItemStack.EMPTY
                : ItemStack.parse(bullet.registryAccess(), savedGun).orElse(ItemStack.EMPTY);
    }

    private static void applyPostHitEnchantments(Player player, ItemStack weapon, LivingEntity target,
                                                  net.minecraft.resources.ResourceLocation gunId) {
        if (!(player.level() instanceof ServerLevel serverLevel)
                || !(weapon.getItem() instanceof BlitzGunItem gun) || GearHelper.isBroken(weapon)
                || !gun.getGunId(weapon).equals(gunId)) {
            return;
        }
        // TiCEX explicitly invoked melee post-hit enchantments for bullets. A direct
        // player source lets 1.21 data-driven effects such as Fire Aspect match that rule.
        EnchantmentHelper.doPostAttackEffectsWithItemSource(serverLevel, target,
                player.damageSources().playerAttack(player), weapon);
    }

    public static float combineDamage(float gunDamage, double gearAttackDamage) {
        if (!Float.isFinite(gunDamage) || gunDamage < 0.0F) {
            return gunDamage;
        }
        return (float) Math.hypot(gunDamage, Math.max(0.0D, gearAttackDamage));
    }

    private static void onGunDamage(LivingDamageEvent.Pre event) {
        if (DraconicDamageSources.isExternalAttack(event.getSource())
                || hmjn023.sgex.module.compat.irons.IronsSpellbookModule.isSpell(event.getSource())
                || !(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof BlitzGunItem) || !CoreHelper.isSilentGearItem(held)
                || GearHelper.isBroken(held)) {
            return;
        }
        if (event.getSource().getDirectEntity() != player) {
            return;
        }
        double gearDamage = CompatReflection.gearAttackDamage(held);
        float combined = combineDamage(event.getNewDamage(), gearDamage);
        float finalDamage = CompatReflection.applyGearAttack(player, held, event.getEntity(), combined, false);
        event.setNewDamage(finalDamage);
    }
}
