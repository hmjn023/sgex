package hmjn023.sgex.gametest;

import mezz.jei.api.IModPlugin;
import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.compat.curios.CuriosModule;
import hmjn023.sgex.module.compat.jei.SGEXJeiPlugin;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.CuriosCapability;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;

public final class RealCuriosJeiCompatChecks {
    private RealCuriosJeiCompatChecks() {
    }

    public static void runCurios(GameTestHelper helper) {
        ItemStack gauntlet = new ItemStack(CuriosModule.RESONANCE_GAUNTLET.get());
        ICurio curio = gauntlet.getCapability(CuriosCapability.ITEM);
        helper.assertTrue(curio != null, "ResonanceGauntlet must expose CuriosCapability.ITEM");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SlotContext handsContext = new SlotContext("hands", player, 0, false, true);
        helper.assertTrue(curio.canEquip(handsContext), "ResonanceGauntlet ICurio must be equippable in hands slot");

        var curiosInventory = CuriosApi.getCuriosInventory(player);
        helper.assertTrue(curiosInventory.isPresent(), "CuriosApi.getCuriosInventory must return inventory for player");
    }

    public static void runJei(GameTestHelper helper) {
        helper.assertTrue(IModPlugin.class.isAssignableFrom(SGEXJeiPlugin.class),
                "SGEXJeiPlugin must implement IModPlugin");
        SGEXJeiPlugin plugin = new SGEXJeiPlugin();
        helper.assertTrue(
                ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "jei_plugin").equals(plugin.getPluginUid()),
                "SGEXJeiPlugin UID must be sgex:jei_plugin"
        );
    }
}
