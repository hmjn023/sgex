package hmjn023.sgex.gametest;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.trait.SGEXTraitEventHandlers;
import hmjn023.sgex.trait.SGEXMaterialTraitEffect;
import hmjn023.sgex.trait.TraitAttackDamageContext;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.event.GearEvents;
import net.silentchaos512.gear.util.TraitHelper;

import java.util.List;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class TraitParityGameTests {
    private TraitParityGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(TraitParityGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void telescopeUsesOriginalAttackDamage(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absolutePos(new BlockPos(2, 2, 1)).getCenter());
        var od = MaterialInstance.of(DataResource.material(ResourceLocation.fromNamespaceAndPath("sgex", "od")));
        var astral = MaterialInstance.of(DataResource.material(ResourceLocation.fromNamespaceAndPath("sgex", "astral")));
        ItemStack sword = GearItemSets.SWORD.gearItem().construct(List.of(
                PartInstance.from(GearItemSets.SWORD.mainPart().create(od)),
                PartInstance.from(SgItems.ROD.get().create(astral))));
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        var boat = new Boat(level, player.getX(), player.getY(), player.getZ());
        level.addFreshEntity(boat);
        player.startRiding(boat, true);
        Zombie target = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        boolean underground = !level.canSeeSky(player.blockPosition());
        boolean stars = SGEXMaterialTraitEffect.canSeeStars(player, 0);
        var seen = new java.util.ArrayList<String>();
        float expected = TraitHelper.activateTraits(sword, 3.0F, (trait, current) -> {
            String name = trait.getTraitId().getPath();
            seen.add(name);
            return switch (name) {
                case "afloat" -> current + 5.0F;
                case "dungeon_master" -> underground ? current + 5.0F : current;
                case "telescope" -> SGEXMaterialTraitEffect.telescopeMeleeDamage(3.0F, trait.getLevel(), stars);
                default -> current;
            };
        });
        helper.assertTrue(seen.contains("afloat") && seen.contains("telescope"), "Sword needs both test traits");
        var attack = new LivingIncomingDamageEvent(target, new DamageContainer(level.damageSources().playerAttack(player), 3.0F));
        GearEvents.onLivingIncomingDamage(attack);
        helper.assertTrue(Math.abs(attack.getAmount() - expected) < 0.001F,
                "Telescope must use the incoming base value within the actual trait chain; expected "
                        + expected + ", got " + attack.getAmount());
        var projectile = new Snowball(level, player);
        var ranged = new LivingIncomingDamageEvent(target,
                new DamageContainer(level.damageSources().thrown(projectile, player), 3.0F));
        GearEvents.onLivingIncomingDamage(ranged);
        float rangedExpected = 8.0F + (underground ? 5.0F : 0.0F);
        helper.assertTrue(Math.abs(ranged.getAmount() - rangedExpected) < 0.001F,
                "Melee Telescope must not reapply to projectile damage; expected " + rangedExpected
                        + ", got " + ranged.getAmount());
        float nested = TraitAttackDamageContext.withAttack(3.0F, true, () -> {
            float inner = TraitAttackDamageContext.withAttack(7.0F, false,
                    () -> TraitAttackDamageContext.baseDamageOr(99.0F));
            return inner + TraitAttackDamageContext.baseDamageOr(99.0F);
        });
        helper.assertTrue(nested == 10.0F && TraitAttackDamageContext.baseDamageOr(99.0F) == 99.0F,
                "Nested attack contexts must restore their outer value and clean up afterward");
        player.stopRiding();
        boat.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void endestShotHandlesNonArrowAndConsumesProjectile(GameTestHelper helper) {
        if (!ModList.get().isLoaded("avaritia")) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var material = MaterialInstance.of(DataResource.material(ResourceLocation.fromNamespaceAndPath("sgex", "etheric")));
        var part = PartInstance.from(GearItemSets.BOW.mainPart().create(material));
        ItemStack bow = GearItemSets.BOW.gearItem().construct(List.of(part));
        var pearl = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("avaritia", "endest_pearl"))
                .orElseThrow();
        bow = CoreHelper.installCore(bow, new ItemStack(pearl), CoreInstallMode.PROGRESSION).orElseThrow();
        helper.assertTrue(hmjn023.sgex.core.CoreEffectHandlers.effectiveTraitLevel(bow, "deflection") > 0,
                "Test bow must carry Deflection alongside EndestShot");
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        var snowball = new Snowball(level, player);
        snowball.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        level.addFreshEntity(snowball);
        helper.assertTrue(snowball.getTags().contains("sgex_endestshot"),
                "EndestShot must mark non-arrow projectiles from the enhanced weapon");
        Zombie target = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 3));
        NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(snowball, new EntityHitResult(target)));
        helper.assertTrue(snowball.isRemoved(), "EndestShot must consume its original projectile on impact");
        var voidId = ResourceLocation.fromNamespaceAndPath("avaritia", "gaping_void");
        var spawned = level.getEntities((net.minecraft.world.entity.Entity) null, target.getBoundingBox().inflate(4.0D),
                entity -> voidId.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType())));
        helper.assertTrue(!spawned.isEmpty(), "EndestShot must summon an Avaritia Gaping Void");
        spawned.forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void omnipotenceUsesAvaritiaSweep(GameTestHelper helper) {
        if (!ModList.get().isLoaded("avaritia")) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absolutePos(new BlockPos(2, 2, 1)).getCenter());
        player.setYRot(0.0F);
        Zombie target = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        Zombie neighbor = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 2));
        neighbor.setDeltaMovement(0.0D, 0.0D, 0.0D);
        hmjn023.sgex.trait.SGEXMaterialTraitEffect.inflictInfinityDamage(player, target);
        helper.assertTrue(!target.isAlive(), "Omnipotence must kill the original target");
        helper.assertTrue(neighbor.getDeltaMovement().lengthSqr() > 0.0D,
                "Avaritia's sweep must knock back a nearby non-allied entity");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aftershockPreservesInvulnerabilityAndCumulativeDamage(GameTestHelper helper) {
        var level = helper.getLevel();
        Zombie target = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        var access = (hmjn023.sgex.mixin.LivingEntityLastHurtAccessor) target;
        target.setHealth(20.0F);
        target.invulnerableTime = 7;
        access.sgex$setLastHurt(4.0F);
        SGEXTraitEventHandlers.applyAftershockDamage(target, level.damageSources().magic(), 2.0F);
        helper.assertTrue(Math.abs(target.getHealth() - 18.0F) < 0.001F,
                "Aftershock must deal its secondary damage despite the invulnerability window");
        helper.assertTrue(target.invulnerableTime == 7 && Math.abs(access.sgex$getLastHurt() - 6.0F) < 0.001F,
                "Aftershock must restore invulnerability and accumulate lastHurt as TConstruct does");
        var resistance = target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        helper.assertTrue(resistance == null || !resistance.hasModifier(
                        ResourceLocation.fromNamespaceAndPath("sgex", "aftershock_no_knockback")),
                "Aftershock's temporary knockback suppression must always be removed");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void projectileShieldDirectionMatchesTinkers(GameTestHelper helper) {
        var level = helper.getLevel();
        var blocker = new Zombie(EntityType.ZOMBIE, level) {
            @Override
            public boolean isBlocking() {
                return true;
            }
        };
        blocker.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        blocker.setYRot(0.0F);
        var projectile = new Snowball(level, blocker);
        projectile.setPos(blocker.getX(), blocker.getY(), blocker.getZ() + 1.0D);
        helper.assertTrue(SGEXTraitEventHandlers.isProjectileShieldBlocked(projectile, blocker),
                "A projectile approaching the front of an active shield must be blocked");
        projectile.setPos(blocker.getX(), blocker.getY(), blocker.getZ() - 1.0D);
        helper.assertTrue(!SGEXTraitEventHandlers.isProjectileShieldBlocked(projectile, blocker),
                "A projectile approaching from behind must not be blocked");
        helper.succeed();
    }
}
