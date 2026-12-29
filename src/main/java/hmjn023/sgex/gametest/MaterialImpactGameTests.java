package hmjn023.sgex.gametest;

import com.brandon3055.brandonscore.capability.CapabilityOP;
import com.brandon3055.draconicevolution.api.capability.DECapabilities;
import com.brandon3055.draconicevolution.api.modules.lib.StackModuleContext;
import com.brandon3055.draconicevolution.init.DEModules;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.util.TacHitResult;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.module.compat.cctweaked.CCTweakedModule;
import hmjn023.sgex.module.compat.draconicevolution.DraconicEvolutionModule;
import hmjn023.sgex.module.compat.fantasyending.FantasyEndingAccess;
import hmjn023.sgex.util.CoreHelper;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.spells.magic_missile.MagicMissileProjectile;
import java.util.HashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.core.component.GearPropertiesData;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgDataComponents;
import net.silentchaos512.gear.setup.gear.GearProperties;
import net.silentchaos512.gear.setup.gear.GearTypes;
import net.silentchaos512.gear.util.GearData;
import net.silentchaos512.gear.util.TraitHelper;

import static hmjn023.sgex.gametest.SlashBladePartsGameTests.craft;
import static hmjn023.sgex.gametest.SlashBladePartsGameTests.item;
import static hmjn023.sgex.gametest.SlashBladePartsGameTests.smith;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class MaterialImpactGameTests {
    private MaterialImpactGameTests() {}

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(MaterialImpactGameTests.class);
    }

    @GameTest(template = "empty")
    public static void blitzGunBulletImpact(GameTestHelper helper) {
        if (ModList.get().isLoaded("tacz")) verify(helper, true);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void revivalBookSpellImpact(GameTestHelper helper) {
        if (ModList.get().isLoaded("irons_spellbooks")) verify(helper, false);
        helper.succeed();
    }

    private static Player shooter(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(h.absolutePos(new BlockPos(1, 1, 1)).getCenter());
        BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse("apothic_attributes:crit_chance"))
                .map(player::getAttribute).ifPresent(attribute -> attribute.setBaseValue(0));
        return player;
    }

    private static void verify(GameTestHelper h, boolean gun) {
        var player = shooter(h);
        var catalyst = gun ? Bullet.catalyst(h) : smith(h, item("irons_spellbooks", "wimpy_spell_book"),
                "catalyst_irons_spellbook");
        var wood = item("minecraft", "oak_planks");
        var secondary = gun ? craft(h, "silentgear:rod", item("silentgear", "rod_blueprint"), wood, wood.copy())
                : craft(h, "silentgear:binding", item("silentgear", "binding_blueprint"), item("minecraft", "string"));
        String output = gun ? "blitz_gun" : "revival_spellbook";
        float previous = 0;
        for (String material : List.of("iron_ingot", "diamond", "od_ingot")) {
            var ingot = item(material.equals("od_ingot") ? "sgex" : "minecraft", material);
            var plate = craft(h, "silentgear:shield_plate", item("silentgear", "shield_blueprint"),
                    ingot, ingot.copy());
            var gear = craft(h, output, item("sgex", output + "_blueprint"), catalyst.copy(), plate,
                    secondary.copyWithCount(1));
            if (gun) player.setItemSlot(EquipmentSlot.MAINHAND, gear);
            else Missile.equip(player, gear);
            float attack = GearData.getProperties(gear).getNumber(GearProperties.ATTACK_DAMAGE, 0);
            var traits = TraitHelper.getTraits(gear).stream().map(t -> t.getTraitId().toString()).toList();
            h.assertTrue(attack > previous, output + " lost material attack on " + material + ": " + attack);
            previous = attack;
            if (gun) Bullet.verifyLegacyStats(h, gear, player, attack);
            var hit = hit(h, player, gear, gun);
            double expected = Math.hypot(hit.base(), attack);
            org.slf4j.LoggerFactory.getLogger("sgex").info("Impact {} {} attack={} traits={} base={} lost={}",
                    output, material, attack, traits, hit.base(), hit.lost());
            h.assertTrue(Math.abs(hit.lost() - expected) < 0.001, output + " " + material
                    + " expected " + expected + " damage, lost " + hit.lost());
            if (material.equals("iron_ingot")) upgrades(h, player, gear, gun, hit.lost());
            if (material.equals("od_ingot")) {
                var boat = new Boat(h.getLevel(), player.getX(), player.getY(), player.getZ());
                h.getLevel().addFreshEntity(boat);
                player.startRiding(boat, true);
                h.assertTrue(traits.contains("sgex:afloat"), "Missing OD trait");
                var mounted = hit(h, player, gear, gun);
                org.slf4j.LoggerFactory.getLogger("sgex").info("Impact {} mounted lost={}", output, mounted.lost());
                h.assertTrue(Math.abs(mounted.lost() - hit.lost() - 5) < 0.001,
                        output + " must apply Afloat exactly once on impact");
                boat.discard();
                player.stopRiding();
            }
        }
    }

    private static void upgrades(GameTestHelper h, Player player, ItemStack base, boolean gun, float baseline) {
        String name = gun ? "blitz_gun" : "revival_spellbook";
        var od = item("sgex", "od_ingot");
        var donor = craft(h, "silentgear:shield_plate", item("silentgear", "shield_blueprint"), od, od.copy());
        var embossed = craft(h, name, base.copy(), donor, item("minecraft", "diamond"));
        var rider = shooter(h);
        var boat = new Boat(h.getLevel(), rider.getX(), rider.getY(), rider.getZ());
        h.getLevel().addFreshEntity(boat);
        rider.startRiding(boat, true);
        var afloat = check(h, rider, embossed, gun, "Embossment");
        rider.stopRiding();
        boat.discard();
        h.assertTrue(Math.abs(afloat.lost() - baseline - 5) < 0.001, name + " must use embossed Afloat once");

        if (ModList.get().isLoaded("avaritia")) {
            var upgraded = craft(h, name, base.copy(), item("sgex", "eternity_core"));
            var boosted = check(h, player, upgraded, gun, "Eternity");
            close(h, boosted.lost(), baseline * 1.15F, name + " Eternity");
            var other = shooter(h);
            other.setItemSlot(EquipmentSlot.MAINHAND, upgraded);
            if (!gun) {
                Missile.equip(other, base);
                close(h, hit(h, other, base, false).lost(), baseline, "Only the equipped book may boost the spell");
                close(h, hit(h, other, base, false, () -> Missile.equip(other, upgraded)).lost(), baseline,
                        "Equipping a different book in flight must not upgrade a spell");
            } else if (ModList.get().isLoaded("irons_spellbooks")) {
                close(h, hit(h, other, base, false).lost(), 10, "Eternity gun must not boost magic");
            }
        }
        float feBonus = 0;
        float fadeDelta = 0;
        if (ModList.get().isLoaded("fantasy_ending")) {
            var fe = craft(h, name, base.copy(), item("sgex", "fantasy_ending_damage_core"));
            feBonus = check(h, player, fe, gun, "FE").lost() - baseline;
            h.assertTrue(feBonus > 0, name + " lost Fantasy Ending damage");
            var other = shooter(h);
            other.setItemSlot(EquipmentSlot.OFFHAND, fe);
            if (gun) {
                var nativeGun = Bullet.nativeGun();
                other.setItemSlot(EquipmentSlot.MAINHAND, nativeGun);
                var ordinary = hit(h, other, nativeGun, true);
                close(h, ordinary.lost(), ordinary.base(), "Offhand FE must not boost a native gun");
                close(h, hit(h, other, nativeGun, true,
                        () -> other.setItemSlot(EquipmentSlot.MAINHAND, fe)).lost(), ordinary.base(),
                        "A native bullet must not inherit FE on switching");
                other.setItemSlot(EquipmentSlot.MAINHAND, fe);
                close(h, hit(h, other, fe, true, () -> other.setItemSlot(EquipmentSlot.MAINHAND, base)).lost(),
                        baseline + feBonus, "A switched shot must still use its own FE once");
            }
            if (ModList.get().isLoaded("irons_spellbooks")) {
                Missile.equip(other, item("irons_spellbooks", "wimpy_spell_book"));
                close(h, hit(h, other, base, false).lost(), 10, "A regular spell must not borrow FE from either hand");
            }
            var fade = craft(h, name, base.copy(), item("sgex", "fade_power_core"));
            fadeDelta = check(h, player, fade, gun, "Fade").delta();
            h.assertTrue(fadeDelta < 0, name + " lost Fade Power");
        }
        if (ModList.get().isLoaded("draconicevolution")) {
            RealDECompatChecks.verifyGridProgression(h, base.copy());
            var de = craft(h, name, base.copy(), item("sgex", "draconium_evolved_core"));
            de = craft(h, name, de, item("sgex", "wyvern_evolved_core"));
            DE.install(h, de, player, gun, false);
            var evolved = check(h, player, de, gun, "Evolved");
            h.assertTrue(evolved.lost() > baseline, name + " lost the Evolved tier bonus");
            DE.install(h, de, player, gun, true);
            var module = check(h, player, de, gun, "Module");
            h.assertTrue(module.lost() > evolved.lost(), name + " DE damage module has no effect");
            if (ModList.get().isLoaded("fantasy_ending")) {
                var both = craft(h, name, de, item("sgex", "fantasy_ending_damage_core"));
                both = craft(h, name, both, item("sgex", "fade_power_core"));
                var stacked = check(h, player, both, gun, "Both");
                h.assertTrue(Math.abs(stacked.lost() - module.lost() - feBonus) < 0.001
                                && Math.abs(stacked.delta() - fadeDelta) < 0.001,
                        name + " DE bonus hit must not retrigger Fantasy Ending or Fade Power");
            }
            if (gun) verifyGunSwap(h, de, module.lost());
            if (ModList.get().isLoaded("computercraft")) verifyModem(h, de, gun, baseline, module.lost());
            DE.discharge(de);
            var empty = check(h, player, de, gun, "Discharged");
            h.assertTrue(Math.abs(empty.lost() - baseline) < 0.001, name + " free DE damage without OP");
        }
    }

    private static void close(GameTestHelper h, float observed, float expected, String message) {
        org.slf4j.LoggerFactory.getLogger("sgex").info("Attack source {} measured={} expected={}",
                message, observed, expected);
        h.assertTrue(Math.abs(observed - expected) < 0.001, message + " got " + observed + " expected " + expected);
    }

    private static void verifyGunSwap(GameTestHelper h, ItemStack gear, float boosted) {
        var player = shooter(h);
        var nativeGun = Bullet.nativeGun();
        var other = gear.copy();
        long before = DraconicEvolutionModule.getOPAmount(other)[0];
        player.setItemSlot(EquipmentSlot.MAINHAND, nativeGun);
        var plain = hit(h, player, nativeGun, true, () -> player.setItemSlot(EquipmentSlot.MAINHAND, other));
        close(h, plain.lost(), plain.base(), "Native AK must not inherit DE after switching");
        for (var replacement : List.of(other, ItemStack.EMPTY)) {
            var fired = gear.copy();
            player.setItemSlot(EquipmentSlot.MAINHAND, fired);
            var result = hit(h, player, fired, true, () -> {
                player.setItemSlot(EquipmentSlot.MAINHAND, replacement);
                player.setItemSlot(EquipmentSlot.OFFHAND, fired);
            });
            close(h, result.lost(), boosted, "DE damage must stay with the firing gun");
            var spent = before - DraconicEvolutionModule.getOPAmount(fired)[0];
            var wrong = before - DraconicEvolutionModule.getOPAmount(other)[0];
            org.slf4j.LoggerFactory.getLogger("sgex").info("Switched to {} OP firing={} other={}",
                    replacement, spent, wrong);
            h.assertTrue(spent > 0 && wrong == 0, "Only the original gun may pay OP");
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, gear);
        var gone = hit(h, player, gear, true, () -> player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY));
        close(h, gone.lost(), (float) Math.hypot(gone.base(), 2), "No free damage after removing the gun");
    }

    private static void verifyModem(GameTestHelper h, ItemStack gear, boolean gun, float base, float boosted) {
        var player = shooter(h);
        MaterialInstance mainMat = MaterialInstance.of(
                DataResource.material(ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "astral"))
        );
        PartInstance mainPart = PartInstance.from(GearItemSets.CHESTPLATE.mainPart().create(mainMat));
        ItemStack baseChest = GearItemSets.CHESTPLATE.gearItem().construct(List.of(mainPart));
        ItemStack modemChest = CoreHelper.installCore(
                baseChest,
                new ItemStack(CCTweakedModule.MODEM_CORE.get()),
                CoreInstallMode.PROGRESSION
        ).orElseThrow();
        player.setItemSlot(EquipmentSlot.CHEST, modemChest);

        var copy = gear.copy();
        if (gun) player.setItemSlot(EquipmentSlot.MAINHAND, copy);
        else Missile.equip(player, copy);
        var states = CCTweakedModule.featureStates(player);
        h.assertTrue(Boolean.TRUE.equals(states.get("evolved"))
                        && (gun || Boolean.TRUE.equals(states.get("overcasting"))), "Missing CC states " + states);
        h.assertTrue(CCTweakedModule.setFeatureEnabled(player, "evolved", false)
                        && Boolean.FALSE.equals(CCTweakedModule.featureStates(player).get("evolved")), "CC disable");
        long before = DraconicEvolutionModule.getOPAmount(copy)[0];
        close(h, hit(h, player, copy, gun).lost(), base, "CC disabled " + gear);
        h.assertTrue(DraconicEvolutionModule.getOPAmount(copy)[0] == before, "Disabled DE spent OP");
        h.assertTrue(CCTweakedModule.setFeatureEnabled(player, "evolved", true), "CC enable");
        close(h, check(h, player, copy, gun, "CC re-enabled").lost(), boosted, "CC enabled " + gear);
    }

    private static Impact check(GameTestHelper h, Player player, ItemStack gear, boolean gun, String label) {
        if (gun) player.setItemSlot(EquipmentSlot.MAINHAND, gear);
        else Missile.equip(player, gear);
        var before = DraconicEvolutionModule.getOPAmount(gear);
        var impact = hit(h, player, gear, gun);
        var live = gun ? player.getMainHandItem() : Missile.equipped(player);
        var after = DraconicEvolutionModule.getOPAmount(live);
        long spent = before.length == 0 ? 0 : before[0] - after[0];
        org.slf4j.LoggerFactory.getLogger("sgex").info("Upgrade {} {} {} OP spent={}", gear, label, impact, spent);
        if (before.length > 0 && before[0] > 0) {
            h.assertTrue(spent > 0, "Charge must be spent on the equipped item");
        }
        return impact;
    }

    private static final class DE {
        static void install(GameTestHelper h, ItemStack gear, Player player, boolean gun, boolean damage) {
            try (var host = DECapabilities.getHost(gear)) {
                var type = !damage ? DEModules.DRACONIUM_ENERGY
                        : gun ? DEModules.WYVERN_PROJ_DAMAGE : DEModules.DRACONIUM_DAMAGE;
                var module = type.get().createEntity();
                h.assertTrue(host.isModuleSupported(module), gear + " rejects " + type.getId());
                module.setHost(host);
                module.setPos(damage ? 1 : 0, 0);
                host.addModule(module, new StackModuleContext(gear, player, EquipmentSlot.MAINHAND));
            }
            gear.getCapability(CapabilityOP.ITEM).receiveOP(1000000L, false);
        }

        static void discharge(ItemStack gear) {
            var storage = gear.getCapability(CapabilityOP.ITEM);
            storage.modifyEnergyStored(-storage.getOPStored());
        }
    }

    private record Impact(float base, float lost, float delta) {}

    // Drive native projectile collision handlers at a fixed body hit, avoiding aim and tick variance.
    private static Impact hit(GameTestHelper h, Player player, ItemStack gear, boolean gun) {
        return hit(h, player, gear, gun, () -> {});
    }

    private static Impact hit(GameTestHelper h, Player player, ItemStack gear, boolean gun, Runnable inFlight) {
        var target = h.spawn(EntityType.COW, 2, 1, 2);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        target.setHealth(100);
        float base = gun ? Bullet.fire(player, gear, target, inFlight)
                : new Missile(player).impact(target, inFlight);
        float lost = 100 - target.getHealth();
        float delta = ModList.get().isLoaded("fantasy_ending") ? FantasyEndingAccess.getHealthDelta(target) : 0;
        target.discard();
        return new Impact(base, lost, delta);
    }

    private static final class Missile extends MagicMissileProjectile {
        Missile(Player player) {
            super(player.level(), player);
            setDamage(10);
        }

        static ItemStack equipped(Player player) {
            return Utils.getPlayerSpellbookStack(player);
        }

        static void equip(Player player, ItemStack book) {
            Utils.setPlayerSpellbookStack(player, book);
        }

        float impact(LivingEntity target, Runnable inFlight) {
            float base = getDamage();
            level().addFreshEntity(this);
            inFlight.run();
            onHitEntity(new EntityHitResult(target));
            discard();
            return base;
        }
    }

    private static final class Bullet extends EntityKineticBullet {
        private static final ResourceLocation AK = ResourceLocation.parse("tacz:ak47");

        Bullet(Player player, ItemStack gun, GunData data) {
            super(player.level(), player, gun, data.getAmmoId(), AK, false, data, data.getBulletData());
        }

        static ItemStack nativeGun() {
            var gun = item("tacz", "modern_kinetic_gun");
            IGun.getIGunOrNull(gun).setGunId(gun, AK);
            return gun;
        }

        static ItemStack catalyst(GameTestHelper h) {
            return smith(h, nativeGun(), "catalyst_kinetic_gun");
        }

        static void verifyLegacyStats(GameTestHelper h, ItemStack gun, Player player, float attack) {
            var old = gun.copy();
            var stats = new HashMap<>(GearData.getProperties(old).properties());
            stats.remove(GearProperties.ATTACK_DAMAGE.get());
            old.set(SgDataComponents.GEAR_PROPERTIES, new GearPropertiesData(java.util.Map.copyOf(stats)));
            old.getItem().inventoryTick(old, player.level(), player, 0, false);
            h.assertTrue(GearData.getProperties(old).getNumber(GearProperties.ATTACK_DAMAGE, 0) == attack
                            && AK.equals(IGun.getIGunOrNull(old).getGunId(old))
                            && ((net.silentchaos512.gear.api.item.GearItem) old.getItem()).getGearType()
                                    .matches(GearTypes.RANGED_WEAPON.get()),
                    "Older Blitz Guns must regain attack damage and remain ranged AK-47s");
        }

        static float fire(Player player, ItemStack gun, LivingEntity target, Runnable inFlight) {
            AttachmentPropertyManager.postChangeEvent(player, gun);
            var bullet = new Bullet(player, gun, TimelessAPI.getCommonGunIndex(AK).orElseThrow().getGunData());
            player.level().addFreshEntity(bullet);
            inFlight.run();
            var point = target.getBoundingBox().getCenter();
            float base = bullet.getDamage(point);
            bullet.onHitEntity(new TacHitResult(new EntityResult(target, point, false)), bullet.position(), point);
            bullet.discard();
            return base;
        }
    }
}
