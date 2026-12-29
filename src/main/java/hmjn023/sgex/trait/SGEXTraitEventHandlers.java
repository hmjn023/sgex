package hmjn023.sgex.trait;

import com.brandon3055.draconicevolution.DEConfig;
import com.brandon3055.draconicevolution.items.MobSoul;
import hmjn023.sgex.core.AttackGear;
import hmjn023.sgex.core.CoreEffectHandlers;
import hmjn023.sgex.module.compat.cctweaked.CCTweakedModule;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Map;
import java.util.WeakHashMap;

public final class SGEXTraitEventHandlers {
    private static final String ARROW_UNRAVEL = "sgex_unravel";
    private static final String PROJECTILE_OMNIPOTENCE = "sgex_omnipotence";
    private static final Map<Player, CriticalAttack> CRITICAL_ATTACKS = new WeakHashMap<>();

    private SGEXTraitEventHandlers() {
    }

    public static boolean hasFullTranscendental(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        }) {
            if (traitLevel(entity.getItemBySlot(slot), "transcendental") < 1) {
                return false;
            }
        }
        return true;
    }

    public static void onCriticalHit(CriticalHitEvent event) {
        Player attacker = event.getEntity();
        if (attacker.level().isClientSide()) {
            return;
        }
        // TiCEX's critical hooks come from the attacking tool, not worn armor.
        ItemStack weapon = attacker.getMainHandItem();
        if (traitLevel(weapon, "sassy") > 0) {
            event.setCriticalHit(true);
            event.setDamageMultiplier(Math.max(event.getDamageMultiplier(), 1.5F));
        } else if (traitLevel(weapon, "planetarium") > 0) {
            int level = traitLevel(weapon, "planetarium");
            if (event.isCriticalHit() || isPlanetariumCritical(attacker, level)) {
                event.setCriticalHit(true);
                event.setDamageMultiplier(Math.max(event.getDamageMultiplier(), 1.5F));
            }
        }
    }

    /** Capture the final critical decision, after other critical-hit listeners have run. */
    public static void captureCriticalHit(CriticalHitEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            CRITICAL_ATTACKS.put(player, new CriticalAttack(event.getTarget().getId(), event.isCriticalHit(),
                    player.getAttackStrengthScale(0.5F) > 0.9F, player.level().getGameTime()));
        }
    }

    /** Run after Silent Gear has processed every attack trait, avoiding order-dependent double damage. */
    public static void onIncomingDeflection(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player attacker)
                || event.getSource().getDirectEntity() != attacker || attacker.level().isClientSide()
                || traitLevel(attacker.getMainHandItem(), "deflection") < 1
                || !CCTweakedModule.isFeatureEnabled(attacker, "deflection")) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target instanceof Player playerTarget && playerTarget.getServer() != null
                && !playerTarget.getServer().isPvpAllowed()) {
            event.setCanceled(true);
            return;
        }
        CriticalAttack attack = CRITICAL_ATTACKS.remove(attacker);
        if (attack != null && attack.targetId() == target.getId()
                && attack.tick() == attacker.level().getGameTime()) {
            applyMeleeHitTraits(attacker, attacker.getMainHandItem(), target, attack);
        }
        applyDeflectionDamage(attacker, target, event.getAmount());
        event.setCanceled(true);
    }

    /** The gun, spell and blade bridges invoke gear traits outside the normal melee event. */
    public static float applyCompatDeflection(Player attacker, ItemStack weapon, LivingEntity target,
                                              float damage, boolean critical) {
        boolean deflection = traitLevel(weapon, "deflection") > 0
                && CCTweakedModule.isFeatureEnabled(attacker, "deflection");
        boolean omnipotence = traitLevel(weapon, "omnipotence") > 0
                && CCTweakedModule.isFeatureEnabled(attacker, "omnipotence");
        if (!deflection && !omnipotence) {
            return damage;
        }
        if (target instanceof Player playerTarget && playerTarget.getServer() != null
                && !playerTarget.getServer().isPvpAllowed()) {
            return deflection ? 0.0F : damage;
        }
        applyMeleeHitTraits(attacker, weapon, target,
                new CriticalAttack(target.getId(), critical, true, attacker.level().getGameTime()));
        if (deflection) {
            applyDeflectionDamage(attacker, target, damage);
        }
        return 0.0F;
    }

    private static void applyDeflectionDamage(Player attacker, LivingEntity target, float damage) {
        if (target.isAlive()) {
            target.setLastHurtByPlayer(attacker);
            target.setHealth(Math.max(0.0F, target.getHealth() - Math.max(0.0F, damage)));
            if (target.getHealth() <= 0.0F) {
                target.die(attacker.damageSources().playerAttack(attacker));
            }
        }
    }

    /** Telescope scales protection points, not damage or armor values. */
    public static void onTelescopeProtection(LivingDamageEvent.Pre event) {
        LivingEntity wearer = event.getEntity();
        if (!(wearer.level() instanceof ServerLevel level) || !SGEXMaterialTraitEffect.canSeeStars(wearer, 0)
                || event.getSource().is(DamageTypeTags.BYPASSES_ENCHANTMENTS)
                || event.getSource().is(DamageTypeTags.BYPASSES_EFFECTS)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        float multiplier = 1.0F;
        for (ItemStack armor : wearer.getArmorSlots()) {
            int telescope = traitLevel(armor, "telescope");
            if (telescope > 0) {
                multiplier *= 1.0F + 0.1F * telescope;
            }
        }
        if (multiplier > 1.0F) {
            float protection = EnchantmentHelper.getDamageProtection(level, wearer, event.getSource());
            event.setNewDamage(event.getNewDamage() * telescopeProtectionScale(protection, multiplier));
        }
    }

    /** Ratio of damage after the old and new enchantment protection values. */
    public static float telescopeProtectionScale(float protection, float multiplier) {
        float previous = Mth.clamp(protection, 0.0F, 20.0F);
        float adjusted = Mth.clamp(protection * multiplier, 0.0F, 20.0F);
        return (1.0F - adjusted / 25.0F) / (1.0F - previous / 25.0F);
    }

    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof Player attacker)
                || event.getSource().getDirectEntity() != attacker || attacker.level().isClientSide()) {
            return;
        }
        CriticalAttack attack = CRITICAL_ATTACKS.remove(attacker);
        if (attack == null || attack.targetId() != event.getEntity().getId()
                || attack.tick() != attacker.level().getGameTime() || event.getNewDamage() <= 0.0F) {
            return;
        }
        applyMeleeHitTraits(attacker, attacker.getMainHandItem(), event.getEntity(), attack);
    }

    private static void applyMeleeHitTraits(Player attacker, ItemStack weapon,
                                            LivingEntity target, CriticalAttack attack) {
        if (attack.critical() && traitLevel(weapon, "unravel") > 0) {
            unravel(attacker, target);
        }
        int aftershock = traitLevel(weapon, "aftershock");
        if (attack.fullyCharged() && aftershock > 0) {
            float extraDamage = (float) (CompatReflection.gearAttackDamage(weapon) * aftershock * 0.1D);
            if (extraDamage > 0.0F) {
                applyAftershockDamage(target, attacker.damageSources().magic(), extraDamage);
                attacker.level().addParticle(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY(), target.getZ(),
                        0.0D, 5.0D, 0.0D);
            }
        }
        if (traitLevel(weapon, "omnipotence") > 0
                && CCTweakedModule.isFeatureEnabled(attacker, "omnipotence")) {
            SGEXMaterialTraitEffect.inflictInfinityDamage(attacker, target);
        }
    }

    /** Preserve the TConstruct secondary-hit invulnerability and knockback semantics. */
    public static void applyAftershockDamage(LivingEntity target, net.minecraft.world.damagesource.DamageSource source,
                                             float damage) {
        var access = (hmjn023.sgex.mixin.LivingEntityLastHurtAccessor) target;
        float previousDamage = access.sgex$getLastHurt();
        int previousInvulnerability = target.invulnerableTime;
        var resistance = target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        var modifierId = ResourceLocation.fromNamespaceAndPath("sgex", "aftershock_no_knockback");
        boolean added = resistance != null && !resistance.hasModifier(modifierId);
        if (added) {
            resistance.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                    modifierId, 1.0D, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
        }
        try {
            target.invulnerableTime = 0;
            target.hurt(source, damage);
            access.sgex$setLastHurt(access.sgex$getLastHurt() + previousDamage);
        } finally {
            target.invulnerableTime = previousInvulnerability;
            if (added) {
                resistance.removeModifier(modifierId);
            }
        }
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()
                && maxArmorTraitLevel(player, "transcendental") > 0) {
            event.setCanceled(true);
            player.setHealth(player.getMaxHealth());
        }
    }

    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        ItemStack weapon = AttackGear.weapon(event.getSource());
        if (event.isRecentlyHit() && event.getEntity() instanceof AbstractSkeleton
                && traitLevel(weapon, "skullfire") > 0
                && event.getDrops().stream().noneMatch(drop -> drop.getItem().is(Items.WITHER_SKELETON_SKULL))) {
            addDrop(event, new ItemStack(Items.WITHER_SKELETON_SKULL));
        }
        int soulRending = traitLevel(weapon, "soul_rending");
        if (soulRending > 0 && ModList.get().isLoaded("draconicevolution")) {
            SoulRendingCompat.tryDropSoul(event, soulRending);
        }
    }

    private static void addDrop(LivingDropsEvent event, ItemStack stack) {
        LivingEntity target = event.getEntity();
        ItemEntity item = new ItemEntity(target.level(), target.getX(), target.getY(), target.getZ(), stack);
        item.setDefaultPickUpDelay();
        event.getDrops().add(item);
    }

    /** Kept behind a mod-loaded guard so dedicated servers do not resolve DE classes when DE is absent. */
    private static final class SoulRendingCompat {
        private static void tryDropSoul(LivingDropsEvent event, int level) {
            LivingEntity target = event.getEntity();
            if (target instanceof Player || (!target.canChangeDimensions(target.level(), target.level())
                    && !DEConfig.allowBossSouls)) {
                return;
            }
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
            if (id == null || DEConfig.spawnerList.contains(id.toString()) != DEConfig.spawnerListWhiteList) {
                return;
            }
            int configuredChance = target instanceof Animal ? DEConfig.passiveSoulDropChance : DEConfig.soulDropChance;
            if (target.getRandom().nextInt(Math.max(configuredChance / level, 1)) != 0) {
                return;
            }
            Item soul = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("draconicevolution", "mob_soul"));
            if (soul instanceof MobSoul mobSoul) {
                ItemStack stack = mobSoul.getSoulFromEntity(target, false);
                if (!stack.isEmpty()) {
                    addDrop(event, stack);
                }
            }
        }
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Projectile projectile)
                || !(projectile.getOwner() instanceof LivingEntity owner)) {
            return;
        }
        if (hmjn023.sgex.module.compat.irons.IronsSpellbookModule.isSpellProjectile(projectile)) return;
        ItemStack weapon = projectile instanceof AbstractArrow arrow ? arrow.getWeaponItem() : null;
        if (weapon == null) {
            weapon = owner.getMainHandItem();
        }
        if (traitLevel(weapon, "omnipotence") > 0
                && (!(owner instanceof Player player) || CCTweakedModule.isFeatureEnabled(player, "omnipotence"))) {
            projectile.getPersistentData().putBoolean(PROJECTILE_OMNIPOTENCE, true);
        }
        if (!(projectile instanceof AbstractArrow arrow)) {
            return;
        }
        if (traitLevel(weapon, "unravel") > 0) {
            arrow.getPersistentData().putBoolean(ARROW_UNRAVEL, true);
        }
        if (traitLevel(weapon, "afloat") > 0 && (owner.isPassenger() || owner.getVehicle() != null)) {
            arrow.setBaseDamage(arrow.getBaseDamage() + 5.0D);
        }
        if (traitLevel(weapon, "dungeon_master") > 0 && !owner.level().canSeeSky(owner.blockPosition())) {
            arrow.setBaseDamage(arrow.getBaseDamage() + 5.0D);
        }
        int telescope = traitLevel(weapon, "telescope");
        if (telescope > 0 && SGEXMaterialTraitEffect.canSeeStars(owner, 0)) {
            arrow.setBaseDamage(arrow.getBaseDamage() * (1.0D + 0.1D * telescope));
        }
    }

    public static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide() || !(projectile.getOwner() instanceof LivingEntity attacker)
                || !(event.getRayTraceResult() instanceof EntityHitResult hit)) {
            return;
        }
        if (projectile.getPersistentData().getBoolean(PROJECTILE_OMNIPOTENCE)
                && !isProjectileShieldBlocked(projectile, hit.getEntity())
                && (!(attacker instanceof Player player) || CCTweakedModule.isFeatureEnabled(player, "omnipotence"))) {
            SGEXMaterialTraitEffect.inflictInfinityDamage(attacker, hit.getEntity());
        }
        if (projectile instanceof AbstractArrow arrow && arrow.isCritArrow()
                && arrow.getPersistentData().getBoolean(ARROW_UNRAVEL)
                && hit.getEntity() instanceof LivingEntity target) {
            unravel(attacker, target);
        }
    }

    /** Matches TConstruct's projectile hook shield/piercing check. */
    public static boolean isProjectileShieldBlocked(Projectile projectile, net.minecraft.world.entity.Entity hit) {
        net.minecraft.world.entity.Entity resolved = hit instanceof net.neoforged.neoforge.entity.PartEntity<?> part
                ? part.getParent() : hit;
        if (!(resolved instanceof LivingEntity defender) || !defender.isBlocking()
                || projectile instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
            return false;
        }
        var travel = defender.position().subtract(projectile.position()).normalize();
        return new net.minecraft.world.phys.Vec3(travel.x, 0.0D, travel.z)
                .dot(defender.getViewVector(1.0F)) < 0.0D;
    }

    private static void unravel(LivingEntity attacker, LivingEntity target) {
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        }) {
            ItemStack armor = target.getItemBySlot(slot);
            if (!armor.isEmpty() && attacker.getRandom().nextFloat() < 0.3F) {
                ItemEntity drop = new ItemEntity(target.level(), target.getX(), target.getY(), target.getZ(), armor.copy());
                if (target.level().addFreshEntity(drop)) {
                    target.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
        }
    }

    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide() || event.getEntity().isCreative()
                || traitLevel(event.getItemStack(), "bedrock_breaker") < 1) {
            return;
        }
        BlockState state = event.getLevel().getBlockState(event.getPos());
        Block fakeBedrock = optionalBlock("fake_bedrock");
        Block fakeFrame = optionalBlock("fake_end_portal_frame");
        Block fakePortal = optionalBlock("fake_end_portal");
        BlockState replacement = null;
        if (state.is(Blocks.BEDROCK) && fakeBedrock != null) {
            replacement = fakeBedrock.defaultBlockState();
        } else if (state.is(Blocks.END_PORTAL_FRAME) && fakeFrame != null) {
            replacement = copyFrameProperties(state, fakeFrame.defaultBlockState());
        } else if (state.is(Blocks.END_PORTAL) && fakePortal != null) {
            replacement = fakePortal.defaultBlockState();
        } else if (fakeBedrock != null && state.is(fakeBedrock)) {
            replacement = Blocks.BEDROCK.defaultBlockState();
        } else if (fakeFrame != null && state.is(fakeFrame)) {
            replacement = copyFrameProperties(state, Blocks.END_PORTAL_FRAME.defaultBlockState());
        } else if (fakePortal != null && state.is(fakePortal)) {
            replacement = Blocks.END_PORTAL.defaultBlockState();
        }
        if (replacement != null) {
            event.getLevel().setBlock(event.getPos(), replacement, 2);
        }
    }

    private static BlockState copyFrameProperties(BlockState source, BlockState destination) {
        if (source.hasProperty(EndPortalFrameBlock.FACING) && destination.hasProperty(EndPortalFrameBlock.FACING)) {
            destination = destination.setValue(EndPortalFrameBlock.FACING, source.getValue(EndPortalFrameBlock.FACING));
        }
        if (source.hasProperty(EndPortalFrameBlock.HAS_EYE) && destination.hasProperty(EndPortalFrameBlock.HAS_EYE)) {
            destination = destination.setValue(EndPortalFrameBlock.HAS_EYE, source.getValue(EndPortalFrameBlock.HAS_EYE));
        }
        return destination;
    }

    private static Block optionalBlock(String path) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("avaritia", path)).orElse(null);
    }

    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack mainHand = event.getEntity().getMainHandItem();
        int telescope = traitLevel(mainHand, "telescope");
        if (telescope > 0 && SGEXMaterialTraitEffect.canSeeStars(event.getEntity(), 0)) {
            event.setNewSpeed(event.getNewSpeed() * (1.0F + 0.1F * telescope));
        }
        if (traitLevel(mainHand, "omnipotence") > 0
                && CCTweakedModule.isFeatureEnabled(event.getEntity(), "omnipotence")) {
            event.setNewSpeed(Float.MAX_VALUE);
        }
        if (traitLevel(mainHand, "bedrock_breaker") > 0) {
            Block stateBlock = event.getState().getBlock();
            if (stateBlock == optionalBlock("fake_bedrock") || stateBlock == optionalBlock("fake_end_portal")
                    || stateBlock == optionalBlock("fake_end_portal_frame")) {
                event.setNewSpeed(Math.max(event.getNewSpeed(), 100.0F));
            }
        }
    }

    private static int maxArmorTraitLevel(LivingEntity entity, String name) {
        int max = 0;
        for (ItemStack armor : entity.getArmorSlots()) {
            max = Math.max(max, traitLevel(armor, name));
        }
        return max;
    }

    private static int traitLevel(ItemStack stack, String name) {
        return stack == null || stack.isEmpty() ? 0 : CoreEffectHandlers.effectiveTraitLevel(stack, name);
    }

    private static boolean isPlanetariumCritical(LivingEntity owner, int level) {
        return owner.getRandom().nextInt(Math.abs(4 - owner.level().getMoonPhase()) + 1) < level;
    }

    private record CriticalAttack(int targetId, boolean critical, boolean fullyCharged, long tick) {
    }
}
