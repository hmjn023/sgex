package hmjn023.sgex.gametest;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.entity.EntityKineticBullet;
import hmjn023.sgex.module.compat.tacz.TaCZModule;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.common.NeoForge;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;
import net.silentchaos512.gear.util.GearHelper;
import org.apache.commons.lang3.tuple.Pair;

import java.util.List;

/** Loaded only when the optional TaCZ mod is present. */
public final class TaCZEnchantmentChecks {
    private TaCZEnchantmentChecks() {}

    public static void run(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, 2, 1, 2);
        MaterialInstance iron = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "iron")));
        MaterialInstance wood = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "wood")));
        PartInstance main = PartInstance.from(GearItemSets.CROSSBOW.mainPart().create(iron));
        PartInstance rod = PartInstance.from(SgItems.ROD.get().create(wood));
        helper.assertTrue(main != null && rod != null, "Gun test needs valid gear parts");
        ItemStack gun = ((GearItem) TaCZModule.BLITZ_GUN.get()).construct(List.of(main, rod));
        helper.assertTrue(!GearHelper.isBroken(gun), "Test gun must be usable Silent Gear");
        ResourceLocation gunId = ResourceLocation.fromNamespaceAndPath("tacz", "ak47");
        com.tacz.guns.api.item.IGun.getIGunOrNull(gun).setGunId(gun, gunId);
        player.setItemSlot(EquipmentSlot.MAINHAND, gun);

        EntityKineticBullet bullet = new EntityKineticBullet(EntityKineticBullet.TYPE, helper.getLevel());
        bullet.setOwner(player);
        bullet.getPersistentData().put("sgex:blitz_firing_gun", gun.save(helper.getLevel().registryAccess()));
        DamageSource source = helper.getLevel().damageSources().indirectMagic(bullet, player);
        var sources = Pair.of(source, source);
        var baseline = new EntityHurtByGunEvent.Pre(bullet, zombie, player, gunId, gunId,
                10.0F, sources, false, 1.0F, LogicalSide.SERVER);
        NeoForge.EVENT_BUS.post(baseline);
        Player playerTarget = helper.makeMockPlayer(GameType.SURVIVAL);
        var playerBaseline = new EntityHurtByGunEvent.Pre(bullet, playerTarget, player, gunId, gunId,
                10.0F, sources, false, 1.0F, LogicalSide.SERVER);
        NeoForge.EVENT_BUS.post(playerBaseline);

        var enchantments = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        gun.enchant(enchantments.getHolderOrThrow(Enchantments.SHARPNESS), 2);
        gun.enchant(enchantments.getHolderOrThrow(Enchantments.FIRE_ASPECT), 1);
        bullet.getPersistentData().put("sgex:blitz_firing_gun", gun.save(helper.getLevel().registryAccess()));
        var enchanted = new EntityHurtByGunEvent.Pre(bullet, zombie, player, gunId, gunId,
                10.0F, sources, false, 1.0F, LogicalSide.SERVER);
        NeoForge.EVENT_BUS.post(enchanted);
        helper.assertTrue(Math.abs(enchanted.getBaseAmount() - baseline.getBaseAmount() - 1.5F) < 0.001F,
                "Sharpness II must add its damage bonus exactly once to a gun hit");
        var enchantedPlayer = new EntityHurtByGunEvent.Pre(bullet, playerTarget, player, gunId, gunId,
                10.0F, sources, false, 1.0F, LogicalSide.SERVER);
        NeoForge.EVENT_BUS.post(enchantedPlayer);
        helper.assertTrue(Math.abs(enchantedPlayer.getBaseAmount() - playerBaseline.getBaseAmount()) < 0.001F,
                "TiCEX's melee enchantment damage bonus must not be added to player targets");

        zombie.clearFire();
        NeoForge.EVENT_BUS.post(new EntityHurtByGunEvent.Post(bullet, zombie, player, gunId, gunId,
                10.0F, sources, false, 1.0F, LogicalSide.SERVER));
        helper.assertTrue(zombie.isOnFire(), "Fire Aspect must ignite a surviving gun-hit victim");
        zombie.clearFire();
        NeoForge.EVENT_BUS.post(new EntityKillByGunEvent(bullet, zombie, player, gunId, gunId,
                10.0F, sources, false, 1.0F, LogicalSide.SERVER));
        helper.assertTrue(zombie.isOnFire(), "Fire Aspect must run for TaCZ's separate killing-hit event");
        zombie.clearFire();
        bullet.getPersistentData().put("sgex:blitz_firing_gun", gun.save(helper.getLevel().registryAccess()));
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        NeoForge.EVENT_BUS.post(new EntityHurtByGunEvent.Post(bullet, zombie, player, gunId, gunId,
                10.0F, sources, false, 1.0F, LogicalSide.SERVER));
        helper.assertTrue(zombie.isOnFire(), "The firing gun's enchantments must survive switching items");
        helper.succeed();
    }
}
