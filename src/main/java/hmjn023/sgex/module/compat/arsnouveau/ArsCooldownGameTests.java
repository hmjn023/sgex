package hmjn023.sgex.module.compat.arsnouveau;

import hmjn023.sgex.SGEX;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(SGEX.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ArsCooldownGameTests {
    private ArsCooldownGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(ArsCooldownGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void reactiveCooldownIsIndependentPerItem(GameTestHelper helper) {
        ItemStack first = new ItemStack(Items.IRON_SWORD);
        ItemStack second = new ItemStack(Items.IRON_SWORD);
        CompoundTag tag = new CompoundTag();
        tag.putString("other_mod_data", "preserved");
        first.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        ReactiveCooldown.markUsed(first, 100, 10);
        helper.assertTrue(!ReactiveCooldown.isReady(first, 109), "First item should remain on cooldown");
        helper.assertTrue(ReactiveCooldown.isReady(second, 100), "Second item must remain ready");
        helper.assertTrue(ReactiveCooldown.isReady(first, 110), "First item must recover at the boundary");
        helper.assertTrue("preserved".equals(first.get(DataComponents.CUSTOM_DATA).copyTag()
                .getString("other_mod_data")), "Cooldown must preserve existing data");
        helper.succeed();
    }
}
