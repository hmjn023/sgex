package hmjn023.sgex.module.compat.tacz;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import hmjn023.sgex.item.SGEXItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;

import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.setup.SgItems;
import java.util.List;
import net.silentchaos512.gear.setup.GearItemSets;

/** Build the comparison pair through the same recipes used by players. */
public final class TaCZVisualCheck {
    private TaCZVisualCheck() {}

    public static void equipPair(ServerPlayer player) {
        var level = player.serverLevel();
        var access = level.registryAccess();
        var id = ResourceLocation.parse("tacz:ak47");
        var source = GunItemBuilder.create().setId(id).setAmmoCount(7).setFireMode(FireMode.AUTO).build(access);
        var smithing = new SmithingRecipeInput(new ItemStack(SGEXItems.RECONSTRUCTION_TEMPLATE.get()),
                source.copy(), new ItemStack(SGEXItems.RECONSTRUCTION_CORE.get()));
        var recipes = level.getRecipeManager();
        var catalyst = recipes.getRecipeFor(RecipeType.SMITHING, smithing, level)
                .orElseThrow().value().assemble(smithing, access);
        var steel = MaterialInstance.of(DataResource.material(ResourceLocation.parse("silentgear:crimson_steel")));
        var wood = MaterialInstance.of(DataResource.material(ResourceLocation.parse("silentgear:wood")));
        var grid = CraftingInput.of(2, 2, List.of(new ItemStack(TaCZModule.BLITZ_GUN_BLUEPRINT.get()), catalyst,
                GearItemSets.SHIELD.mainPart().create(steel), SgItems.ROD.get().create(wood)));
        var rebuilt = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level)
                .orElseThrow().value().assemble(grid, access);
        if (!rebuilt.is(TaCZModule.BLITZ_GUN.get()) || !id.equals(IGun.getIGunOrNull(rebuilt).getGunId(rebuilt))) {
            throw new IllegalStateException("Blitz Gun lost its source gun ID");
        }
        for (var slot : EquipmentSlot.values()) {
            if (slot.isArmor()) player.setItemSlot(slot, ItemStack.EMPTY);
        }
        player.getInventory().setItem(0, source);
        player.getInventory().setItem(1, rebuilt);
        player.inventoryMenu.broadcastFullState();
    }
}
