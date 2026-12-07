package hmjn023.sgex.gametest;

import com.brandon3055.brandonscore.api.TechLevel;
import com.brandon3055.brandonscore.inventory.PlayerSlot;
import com.brandon3055.draconicevolution.api.capability.DECapabilities;
import com.brandon3055.draconicevolution.api.capability.ModuleHost;
import com.brandon3055.draconicevolution.api.modules.lib.ModuleEntity;
import com.brandon3055.draconicevolution.api.modules.lib.StackModuleContext;
import com.brandon3055.draconicevolution.init.DEModules;
import com.brandon3055.draconicevolution.inventory.ModularItemMenu;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.module.compat.draconicevolution.DraconicEvolutionModule;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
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

    public static void run(GameTestHelper helper) {
        MaterialInstance mainMat = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "draconium_crystal")));
        PartInstance mainPart = PartInstance.from(GearItemSets.SWORD.mainPart().create(mainMat));
        MaterialInstance rodMat = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "wood")));
        PartInstance rodPart = PartInstance.from(SgItems.ROD.get().create(rodMat));
        ItemStack sword = GearItemSets.SWORD.gearItem().construct(List.of(mainPart, rodPart));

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

        AbstractContainerMenu menu = new ModularItemMenu.Provider(
                sword,
                new PlayerSlot(player, InteractionHand.MAIN_HAND)
        ).createMenu(0, player.getInventory(), player);
        helper.assertTrue(menu != null, "DE ModularItemMenu.Provider.createMenu must construct menu without error");

        helper.succeed();
    }
}
