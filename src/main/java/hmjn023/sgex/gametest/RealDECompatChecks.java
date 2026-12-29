package hmjn023.sgex.gametest;

import com.brandon3055.brandonscore.api.TechLevel;
import com.brandon3055.brandonscore.api.power.IOPStorage;
import com.brandon3055.brandonscore.capability.CapabilityOP;
import com.brandon3055.brandonscore.inventory.PlayerSlot;
import com.brandon3055.draconicevolution.api.capability.DECapabilities;
import com.brandon3055.draconicevolution.api.capability.ModuleHost;
import com.brandon3055.draconicevolution.api.modules.lib.ModuleEntity;
import com.brandon3055.draconicevolution.api.modules.lib.StackModuleContext;
import com.brandon3055.draconicevolution.init.DEModules;
import com.brandon3055.draconicevolution.init.DEContent;
import com.brandon3055.draconicevolution.init.EquipCfg;
import com.brandon3055.draconicevolution.inventory.ModularItemMenu;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.module.compat.draconicevolution.DraconicEvolutionModule;
import hmjn023.sgex.module.compat.draconicevolution.DraconicDamageSources;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.setup.GearItemSets;
import net.silentchaos512.gear.setup.SgItems;

import java.util.List;

public final class RealDECompatChecks {
    private RealDECompatChecks() {
    }

    static void verifyGridProgression(GameTestHelper helper, ItemStack gear) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        String result = BuiltInRegistries.ITEM.getKey(gear.getItem()).toString();
        var levels = List.of(TechLevel.DRACONIUM, TechLevel.WYVERN, TechLevel.DRACONIC, TechLevel.CHAOTIC);
        var cores = List.of(DraconicEvolutionModule.DRACONIUM_EVOLVED_CORE, DraconicEvolutionModule.WYVERN_EVOLVED_CORE,
                DraconicEvolutionModule.DRACONIC_EVOLVED_CORE, DraconicEvolutionModule.CHAOTIC_EVOLVED_CORE);
        int[] widths = {4, 5, 8, 10};
        int[] heights = {3, 4, 6, 8};
        for (int i = 0; i < levels.size(); i++) {
            gear = SlashBladePartsGameTests.craft(helper, result, gear, new ItemStack(cores.get(i).get()));
            var tested = gear.copy();
            verifyGrid(helper, player, tested, levels.get(i), widths[i], heights[i], false);
            var inject = new ItemStack(DraconicEvolutionModule.INJECT_CORE.get());
            var expanded = SlashBladePartsGameTests.craft(helper, result, tested, inject);
            var family = ResourceLocation.parse("sgex:inject");
            helper.assertTrue(CoreHelper.removeCore(expanded.copy(), family).isPresent(),
                    "An empty expansion column must be removable");
            verifyGrid(helper, player, expanded, levels.get(i), widths[i] + 1, heights[i], true);
            helper.assertTrue(CoreHelper.removeCore(expanded.copy(), family).isEmpty(),
                    "Removing Inject would strand a module in the extra column");
            helper.assertTrue(CoreHelper.prepareCoreRemoval(expanded).isEmpty(),
                    "Core removal would strand installed modules");
            verifySalvage(helper, expanded, cores.get(i).get());
            helper.assertTrue(CoreHelper.installCore(expanded, inject, CoreInstallMode.PROGRESSION).isEmpty(),
                    "Inject may only expand the grid once");
        }
    }

    private static void verifySalvage(GameTestHelper helper, ItemStack gear, net.minecraft.world.item.Item tier) {
        var results = SalvagerChecks.extractThenSalvage(helper, gear);
        var energy = DEModules.DRACONIUM_ENERGY.get().getItem();
        int modules = results.stream().filter(out -> out.is(energy)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(modules == 2, "Expected two energy modules from " + gear + ", got " + modules);
        SalvagerChecks.one(helper, results, tier);
        SalvagerChecks.one(helper, results, DraconicEvolutionModule.INJECT_CORE.get());
        var catalystType = hmjn023.sgex.registry.SGEXDataComponents.RECONSTRUCTION_CATALYST.get();
        var catalyst = gear.getOrDefault(catalystType,
                net.minecraft.world.item.component.ItemContainerContents.EMPTY).copyOne();
        if (!catalyst.isEmpty()) {
            var recovered = SalvagerChecks.one(helper, results, catalyst.getItem());
            var sourceType = hmjn023.sgex.registry.SGEXDataComponents.CATALYST_SOURCE.get();
            var source = recovered.get(sourceType).copyOne();
            helper.assertTrue(source.is(catalyst.get(sourceType).copyOne().getItem()), "Lost catalyst source");
            var moduleType = com.brandon3055.draconicevolution.init.ItemData.MODULE_ENTITIES.get();
            helper.assertTrue(!source.has(moduleType) && !recovered.has(moduleType), "Modules duplicated in catalyst");
        }
        for (var part : net.silentchaos512.gear.util.GearData.getConstruction(gear).parts()) {
            SalvagerChecks.one(helper, results, part.getItem().getItem());
        }
        int total = results.stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(total == (catalyst.isEmpty() ? 6 : 7), "Unexpected salvage count " + total);
    }

    private static void verifyGrid(GameTestHelper helper, Player player, ItemStack gear, TechLevel tier,
                                   int width, int height, boolean injected) {
        player.setItemInHand(InteractionHand.MAIN_HAND, gear);
        var menu = new ModularItemMenu(1, player.getInventory(), new PlayerSlot(player, InteractionHand.MAIN_HAND));
        var grid = menu.getGrid();
        int x = width - 1;
        int y = height - 1;
        var previous = player.containerMenu;
        player.containerMenu = menu;
        try (var host = DECapabilities.getHost(gear)) {
            helper.assertTrue(host != null && host.getHostTechLevel() == tier
                            && host.getGridWidth() == width && host.getGridHeight() == height
                            && menu.getGridWidth() == width && menu.getGridHeight() == height
                            && grid.getWidth() == width && grid.getHeight() == height,
                    tier + " expected " + width + "x" + height + ", got " + grid.getWidth() + "x" + grid.getHeight());
            for (int column = 0; column < width; column++) {
                for (int row = 0; row < height; row++) {
                    helper.assertTrue(grid.getCell(host, column, row).isValidCell(),
                            tier + " invalid cell at " + column + "," + row);
                }
            }
            var corner = grid.getCell(host, x, y);
            helper.assertTrue(!corner.hasEntity()
                            && !grid.getCell(host, width, y).isValidCell()
                            && !grid.getCell(host, x, height).isValidCell(), "Incorrect grid boundary " + tier);
            if (injected) {
                helper.assertTrue(grid.getCell(host, x - 1, y).hasEntity(), "Inject lost the original module");
            }
            menu.setCarried(new ItemStack(DEModules.DRACONIUM_ENERGY.get().getItem()));
            grid.cellClicked(host, corner, 0.5, 0.5, 0, ClickType.PICKUP);
            helper.assertTrue(menu.getCarried().isEmpty() && grid.getCell(host, x, y).hasEntity(),
                    tier + " cannot install a module in the last cell");
            host.save();
        } finally {
            player.containerMenu = previous;
        }
        var restored = ItemStack.parse(player.registryAccess(), gear.save(player.registryAccess()))
                .orElseThrow();
        try (var saved = DECapabilities.getHost(restored)) {
            helper.assertTrue(saved != null && saved.getGridWidth() == width && saved.getGridHeight() == height
                            && saved.getModuleEntities().size() == (injected ? 2 : 1)
                            && saved.getModuleEntities().stream().anyMatch(e -> e.getGridX() == x && e.getGridY() == y),
                    tier + " grid or module changed after reloading");
            org.slf4j.LoggerFactory.getLogger("sgex").info(
                    "DE grid {} {} inject={} {}x{} cells={} last cell ({},{}) saved, modules={}",
                    gear, tier, injected, width, height, width * height, x, y, saved.getModuleEntities().size());
        }
    }

    public static void run(GameTestHelper helper) {
        MaterialInstance mainMat = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "draconium_crystal")));
        PartInstance mainPart = PartInstance.from(GearItemSets.SWORD.mainPart().create(mainMat));
        MaterialInstance rodMat = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "wood")));
        PartInstance rodPart = PartInstance.from(SgItems.ROD.get().create(rodMat));
        ItemStack sword = GearItemSets.SWORD.gearItem().construct(List.of(mainPart, rodPart));

        verifyGridProgression(helper, sword.copy());
        sword = CoreHelper.installCore(
                sword,
                new ItemStack(DraconicEvolutionModule.DRACONIUM_EVOLVED_CORE.get()),
                CoreInstallMode.PROGRESSION
        ).orElseThrow();

        ModuleHost host = sword.getCapability(DECapabilities.Host.ITEM);
        helper.assertTrue(host != null, "SGear sword with evolved_core must expose DE ModuleHost capability");
        helper.assertTrue(host.getHostTechLevel() == TechLevel.DRACONIUM,
                "Draconium evolved_core must set DRACONIUM tech level");
        helper.assertTrue(host.getGridWidth() > 0 && host.getGridHeight() > 0,
                "DE ModuleHost grid dimensions must be positive");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);

        ModuleEntity<?> energyModule = DEModules.DRACONIUM_ENERGY.get().createEntity();
        energyModule.setHost(host);
        energyModule.setPos(0, 0);
        host.addModule(energyModule, new StackModuleContext(sword, player, EquipmentSlot.MAINHAND));
        host.save();

        ModuleHost hostAfter = sword.getCapability(DECapabilities.Host.ITEM);
        helper.assertTrue(hostAfter != null, "DE ModuleHost capability must remain present after saving");
        helper.assertTrue(!hostAfter.getModuleEntities().isEmpty(),
                "Installed DE module entity must persist in SGear item");
        helper.assertTrue(hostAfter.getModules().anyMatch(m -> m == DEModules.DRACONIUM_ENERGY.get()),
                "Installed DRACONIUM_ENERGY module must be queryable from ModuleHost");

        ModuleEntity<?> aoeModule = DEModules.DRACONIUM_AOE.get().createEntity();
        aoeModule.setHost(hostAfter);
        aoeModule.setPos(1, 0);
        hostAfter.addModule(aoeModule, new StackModuleContext(sword, player, EquipmentSlot.MAINHAND));
        hostAfter.save();
        var mixed = SalvagerChecks.extractThenSalvage(helper, sword);
        SalvagerChecks.one(helper, mixed, DEModules.DRACONIUM_AOE.get().getItem());
        SalvagerChecks.one(helper, mixed, DEModules.DRACONIUM_ENERGY.get().getItem());
        helper.assertTrue(mixed.size() == 5, "Unexpected mixed-module returns");
        try (ModuleHost aoeHost = sword.getCapability(DECapabilities.Host.ITEM)) {
            helper.assertTrue(aoeHost != null && aoeHost.hasDecimal("attack_aoe")
                            && aoeHost.hasInt("mining_aoe") && aoeHost.hasBool("aoe_safe"),
                    "Installed AoE module must expose attack, mining, and safe-mode settings");
        }
        helper.assertTrue(DraconicEvolutionModule.getOPAmount(sword).length == 2,
                "Evolved gear must expose current and maximum OP to Lua");
        helper.assertTrue(DraconicEvolutionModule.canSetDraconicModuleData(sword, "aoe_safe", true),
                "The Lua property setter must accept the correct property type");
        helper.assertTrue(DraconicEvolutionModule.setDraconicModuleData(sword, "aoe_safe", true),
                "The Lua property setter must save a valid change");
        helper.assertTrue(Boolean.TRUE.equals(DraconicEvolutionModule.getDraconicModuleData(sword).get("aoe_safe")),
                "Changed Lua properties must persist to the gear");
        helper.assertTrue(!DraconicEvolutionModule.canSetDraconicModuleData(sword, "aoe_safe", "wrong"),
                "The Lua property setter must reject mismatched value types");
        helper.assertTrue(DraconicEvolutionModule.setDraconicModuleData(sword, "attack_aoe", 0.0D),
                "The Lua property setter must be able to disable attack AoE for a single-target check");

        int damageBefore = sword.getDamageValue();
        sword.hurtAndBreak(3, helper.getLevel(), (LivingEntity) null, ignored -> {});
        helper.assertTrue(sword.getDamageValue() == damageBefore,
                "Evolved gear must prevent the full durability damage, even when it exceeds one");

        LivingEntity target = helper.spawn(EntityType.PIG, 1, 2, 1);
        target.hurt(player.damageSources().playerAttack(player), 1.0F);
        ResourceKey<DamageType> draconiumDamage = ResourceKey.create(
                Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "tool_draconium"));
        helper.assertTrue(target.getLastDamageSource() != null && target.getLastDamageSource().is(draconiumDamage),
                "Evolved melee attacks must use a damage source tagged with the DE tier");

        IOPStorage energy = sword.getCapability(CapabilityOP.ITEM);
        helper.assertTrue(energy != null, "Evolved gear must have OP storage");
        long charged = energy.receiveOP(100_000L, false);
        helper.assertTrue(charged > 0L, "Test setup must successfully charge the evolved item");
        long beforeExternalHit = DraconicEvolutionModule.getOPAmount(sword)[0];
        DamageSource externalSource = DraconicDamageSources.forExternalGear(player, sword,
                player.damageSources().playerAttack(player));
        LivingEntity pretendMeleeTarget = helper.spawn(EntityType.PIG, 2, 2, 1);
        pretendMeleeTarget.hurt(externalSource, 1.0F);
        helper.assertTrue(DraconicEvolutionModule.getOPAmount(sword)[0] == beforeExternalHit,
                "A bullet source pretending to be melee must not trigger the normal evolved post-hit hook");
        LivingEntity externalTarget = helper.spawn(EntityType.PIG, 2, 2, 2);
        DraconicEvolutionModule.afterExternalHit(player, sword, externalTarget, externalSource);
        long afterExternalHit = DraconicEvolutionModule.getOPAmount(sword)[0];
        helper.assertTrue(afterExternalHit < beforeExternalHit,
                "External attack hooks must charge OP from the live evolved item (before=" + beforeExternalHit
                        + ", after=" + afterExternalHit + ")");
        helper.assertTrue(externalTarget.getHealth() < externalTarget.getMaxHealth(),
                "External attack hooks must apply the evolved bonus hit (health=" + externalTarget.getHealth()
                        + "/" + externalTarget.getMaxHealth() + ", OP before=" + beforeExternalHit
                        + ", OP after=" + afterExternalHit + ", target alive=" + externalTarget.isAlive()
                        + ", invulnerable=" + externalTarget.isInvulnerable() + ", lastSource="
                        + externalTarget.getLastDamageSource() + ", tierDamage="
                        + DEContent.WYVERN_TIER.getAttackDamageBonus() + ", staffMultiplier="
                        + EquipCfg.staffDamageMultiplier + ", energyAttack=" + EquipCfg.energyAttack + ")");

        LivingEntity invulnerableTarget = helper.spawn(EntityType.PIG, 2, 2, 3);
        invulnerableTarget.setInvulnerable(true);
        long beforeBlockedHit = DraconicEvolutionModule.getOPAmount(sword)[0];
        DraconicEvolutionModule.afterExternalHit(player, sword, invulnerableTarget, externalSource);
        long afterBlockedHit = DraconicEvolutionModule.getOPAmount(sword)[0];
        helper.assertTrue(afterBlockedHit <= beforeBlockedHit,
                "A blocked bonus hit must not create OP (before=" + beforeBlockedHit
                        + ", after=" + afterBlockedHit + ")");

        AbstractContainerMenu menu = new ModularItemMenu.Provider(
                sword,
                new PlayerSlot(player, InteractionHand.MAIN_HAND)
        ).createMenu(0, player.getInventory(), player);
        helper.assertTrue(menu != null, "DE ModularItemMenu.Provider.createMenu must construct menu without error");

        helper.succeed();
    }
}
