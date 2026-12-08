package hmjn023.sgex.gametest;

import com.mega.uom.common.attribute.ModAttributes;
import com.mega.uom.common.capability.ModCapabilities;
import com.mega.uom.common.capability.entity.runic.IRunicShieldCapability;
import com.mega.uom.util.entity.EntityASMUtil;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.module.compat.fantasyending.FantasyEndingModule;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Real runtime verification for Fantasy Ending / Fantasy Construct integration. */
public final class RealFantasyEndingCompatChecks {
    private RealFantasyEndingCompatChecks() {
    }

    public static void run(GameTestHelper helper) {
        verifyAttributes(helper);
        verifyAttackEffectsAndShockwave(helper);
        verifyRunicShieldAndDreamShadowDefense(helper);
        verifyLastStandStagedRevive(helper);
    }

    private static void verifyAttributes(GameTestHelper helper) {
        ItemStack feSword = buildSword("fantasy_ending");
        ItemStack dsSword = buildSword("dream_shadow");
        ItemStack starSword = buildSword("star_particle");
        ItemStack feChest = buildArmor(EquipmentSlot.CHEST, "fantasy_ending");

        helper.assertTrue(hasAttribute(feSword, EquipmentSlot.MAINHAND, ModAttributes.getFeDamage()),
                "Fantasy Ending sword should expose ModAttributes.FANTASY_ENDING_DAMAGE");
        helper.assertTrue(hasAttribute(dsSword, EquipmentSlot.MAINHAND, ModAttributes.getDsDamage()),
                "Dream Shadow sword should expose ModAttributes.DREAM_SHADOW_DAMAGE");
        helper.assertTrue(hasAttribute(starSword, EquipmentSlot.MAINHAND, ModAttributes.FANTASY_SPELL_POWER),
                "Star Particle sword should expose ModAttributes.FANTASY_SPELL_POWER");
        helper.assertTrue(hasAttribute(starSword, EquipmentSlot.MAINHAND, ModAttributes.EVASION),
                "Star Particle sword should expose ModAttributes.EVASION");
        helper.assertTrue(hasAttribute(feChest, EquipmentSlot.CHEST, ModAttributes.getFeDamageResistance()),
                "Fantasy Ending armor should expose ModAttributes.FANTASY_ENDING_DAMAGE_RESISTANCE");
        helper.assertTrue(hasAttribute(feChest, EquipmentSlot.CHEST, Attributes.MAX_HEALTH),
                "Fantasy Ending armor should expose Attributes.MAX_HEALTH");
    }

    private static void verifyAttackEffectsAndShockwave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer attacker = FakePlayerFactory.getMinecraft(level);
        ItemStack feSword = buildSword("fantasy_ending");
        attacker.setItemInHand(InteractionHand.MAIN_HAND, feSword);
        attacker.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getCenter());

        IronGolem golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(2, 2, 3));
        Zombie bystander = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 3));
        float golemHpBefore = golem.getHealth();
        float deltaBefore = EntityASMUtil.getHealthDelta(golem);
        float bystanderHpBefore = bystander.getHealth();

        // Trigger 1st hit: verify Fade Power reduces healthDelta and FantasyEnding Damage hurts target
        golem.hurt(level.damageSources().playerAttack(attacker), 2.0F);
        float deltaAfter = EntityASMUtil.getHealthDelta(golem);
        helper.assertTrue(deltaAfter < deltaBefore,
                "Fade Power should reduce target healthDelta, before=" + deltaBefore + " after=" + deltaAfter);
        helper.assertTrue(golem.getHealth() < golemHpBefore - 2.0F || !golem.isAlive(),
                "FantasyEnding Damage should deal extra direct health damage beyond base 2.0");

        // Trigger remaining hits up to 7 to verify 7-hit AoE shockwave hits nearby bystander
        for (int i = 0; i < 6; i++) {
            IronGolem dummyTarget = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(2, 2, 3));
            NeoForge.EVENT_BUS.post(new LivingDamageEvent.Post(
                    dummyTarget,
                    new DamageContainer(level.damageSources().playerAttack(attacker), 1.0F)
            ));
            dummyTarget.discard();
        }
        helper.assertTrue(bystander.getHealth() < bystanderHpBefore || !bystander.isAlive(),
                "7th hit should trigger AoE shockwave damaging nearby bystander");

        attacker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void verifyRunicShieldAndDreamShadowDefense(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        clearArmor(player);

        // 1-piece Runic Shield Core on arbitrary armor -> 32 resistance, 60t cooldown
        ItemStack chest = CoreHelper.installCore(
                buildArmor(EquipmentSlot.CHEST, "etheric"),
                new ItemStack(FantasyEndingModule.RUNIC_SHIELD_CORE.get()),
                CoreInstallMode.PROGRESSION
        ).orElseThrow();
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.tickCount = 10;
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));

        IRunicShieldCapability shield = ModCapabilities.getCapability(player, ModCapabilities.FE_SHIELD_EC);
        helper.assertTrue(shield != null, "Player should have FE_SHIELD_EC capability");
        helper.assertTrue(Math.abs(shield.getDamageResistance() - 32.0F) < 0.01F,
                "1-piece Runic Shield should set resistance to 32, got: " + shield.getDamageResistance());
        helper.assertTrue(shield.getPerCooldowns() == 60,
                "1-piece Runic Shield should set cooldown to 60, got: " + shield.getPerCooldowns());

        // 4-piece Fantasy Ending armor -> 128 resistance, 20t cooldown, and healthDelta auto-recovery
        equipFullArmor(player, "fantasy_ending");
        EntityASMUtil.setHealthDelta(player, -5.0F);
        player.tickCount = 20;
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertTrue(Math.abs(shield.getDamageResistance() - 128.0F) < 0.01F,
                "4-piece Runic Shield should set resistance to 128, got: " + shield.getDamageResistance());
        helper.assertTrue(shield.getPerCooldowns() == 20,
                "4-piece Runic Shield should set cooldown to 20, got: " + shield.getPerCooldowns());
        helper.assertTrue(EntityASMUtil.getHealthDelta(player) > -5.0F,
                "4-piece Runic Shield should automatically recover negative healthDelta");

        // 4-piece Dream Shadow armor cancels wither damage
        equipFullArmor(player, "dream_shadow");
        LivingIncomingDamageEvent witherEvent = new LivingIncomingDamageEvent(
                player,
                new DamageContainer(level.damageSources().wither(), 10.0F)
        );
        NeoForge.EVENT_BUS.post(witherEvent);
        helper.assertTrue(witherEvent.isCanceled(),
                "4-piece Dream Shadow armor should cancel wither incoming damage");

        clearArmor(player);
        EntityASMUtil.setHealthDelta(player, 0.0F);
    }

    private static void verifyLastStandStagedRevive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        clearArmor(player);

        // 1-piece Last Stand Core: revives once, then goes on 20s cooldown
        ItemStack helm = CoreHelper.installCore(
                buildArmor(EquipmentSlot.HEAD, "etheric"),
                new ItemStack(FantasyEndingModule.LAST_STAND_CORE.get()),
                CoreInstallMode.PROGRESSION
        ).orElseThrow();
        player.setItemSlot(EquipmentSlot.HEAD, helm);
        player.experienceLevel = 30;
        player.experienceProgress = 0.5F;
        player.setHealth(1.0F);
        EntityASMUtil.setHealthDelta(player, -6.0F);

        LivingDeathEvent firstDeath = new LivingDeathEvent(player, level.damageSources().generic());
        NeoForge.EVENT_BUS.post(firstDeath);
        helper.assertTrue(firstDeath.isCanceled(), "1-piece Last Stand should cancel lethal death event");
        helper.assertTrue(player.getHealth() >= 4.0F, "1-piece Last Stand should restore health, got: " + player.getHealth());
        helper.assertTrue(EntityASMUtil.getHealthDelta(player) == 0.0F,
                "Last Stand should reset healthDelta to 0, got: " + EntityASMUtil.getHealthDelta(player));

        LivingDeathEvent duringCooldown = new LivingDeathEvent(player, level.damageSources().generic());
        NeoForge.EVENT_BUS.post(duringCooldown);
        helper.assertTrue(!duringCooldown.isCanceled(),
                "1-piece Last Stand should not re-trigger immediately during its 20s cooldown");

        // 4-piece Fantasy Ending armor: no cooldown + cleanses harmful effects
        equipFullArmor(player, "fantasy_ending");
        player.experienceLevel = 30;
        player.experienceProgress = 0.5F;
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));

        LivingDeathEvent fullDeath1 = new LivingDeathEvent(player, level.damageSources().generic());
        NeoForge.EVENT_BUS.post(fullDeath1);
        helper.assertTrue(fullDeath1.isCanceled(), "4-piece Last Stand should cancel death with no cooldown");
        helper.assertTrue(!player.hasEffect(MobEffects.WITHER),
                "4-piece Last Stand should cleanse harmful debuffs upon revive");

        LivingDeathEvent fullDeath2 = new LivingDeathEvent(player, level.damageSources().generic());
        NeoForge.EVENT_BUS.post(fullDeath2);
        helper.assertTrue(fullDeath2.isCanceled(), "4-piece Last Stand should trigger consecutively with no cooldown");

        clearArmor(player);
        EntityASMUtil.setHealthDelta(player, 0.0F);
    }

    private static boolean hasAttribute(ItemStack stack, EquipmentSlot slot, Holder<Attribute> target) {
        AtomicBoolean found = new AtomicBoolean(false);
        ItemAttributeModifiers modifiers = stack.getAttributeModifiers();
        modifiers.forEach(slot, (attribute, modifier) -> {
            if (attribute.equals(target) && modifier.amount() != 0.0D) {
                found.set(true);
            }
        });
        return found.get();
    }

    private static ItemStack buildSword(String materialPath) {
        MaterialInstance mat = MaterialInstance.of(DataResource.material(ResourceLocation.fromNamespaceAndPath(SGEX.MODID, materialPath)));
        MaterialInstance rod = MaterialInstance.of(DataResource.material(ResourceLocation.fromNamespaceAndPath("silentgear", "iron")));
        return GearItemSets.SWORD.gearItem().construct(List.of(
                PartInstance.from(GearItemSets.SWORD.mainPart().create(mat)),
                PartInstance.from(SgItems.ROD.get().create(rod))
        ));
    }

    private static ItemStack buildArmor(EquipmentSlot slot, String materialPath) {
        MaterialInstance mat = MaterialInstance.of(DataResource.material(ResourceLocation.fromNamespaceAndPath(SGEX.MODID, materialPath)));
        return switch (slot) {
            case HEAD -> GearItemSets.HELMET.gearItem().construct(List.of(PartInstance.from(GearItemSets.HELMET.mainPart().create(mat))));
            case CHEST -> GearItemSets.CHESTPLATE.gearItem().construct(List.of(PartInstance.from(GearItemSets.CHESTPLATE.mainPart().create(mat))));
            case LEGS -> GearItemSets.LEGGINGS.gearItem().construct(List.of(PartInstance.from(GearItemSets.LEGGINGS.mainPart().create(mat))));
            case FEET -> GearItemSets.BOOTS.gearItem().construct(List.of(PartInstance.from(GearItemSets.BOOTS.mainPart().create(mat))));
            default -> throw new IllegalArgumentException("Unsupported armor slot: " + slot);
        };
    }

    private static void equipFullArmor(ServerPlayer player, String materialPath) {
        player.setItemSlot(EquipmentSlot.HEAD, buildArmor(EquipmentSlot.HEAD, materialPath));
        player.setItemSlot(EquipmentSlot.CHEST, buildArmor(EquipmentSlot.CHEST, materialPath));
        player.setItemSlot(EquipmentSlot.LEGS, buildArmor(EquipmentSlot.LEGS, materialPath));
        player.setItemSlot(EquipmentSlot.FEET, buildArmor(EquipmentSlot.FEET, materialPath));
    }

    private static void clearArmor(ServerPlayer player) {
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
    }
}
