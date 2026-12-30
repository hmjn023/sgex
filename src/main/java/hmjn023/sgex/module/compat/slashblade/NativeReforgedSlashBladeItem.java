package hmjn023.sgex.module.compat.slashblade;

import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import mods.flammpfeil.slashblade.client.renderer.CarryType;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import hmjn023.sgex.module.compat.irons.CompatReflection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.setup.gear.GearTypes;
import org.jetbrains.annotations.NotNull;

/**
 * Native SlashBlade: Resharped integration item implementing Silent Gear's {@link GearItem}.
 * Only loaded when SlashBlade is present at runtime.
 */
public class NativeReforgedSlashBladeItem extends ItemSlashBlade implements GearItem {
    public NativeReforgedSlashBladeItem(Properties properties) {
        super(Tiers.NETHERITE, 4, -2.4F, properties.stacksTo(1));
    }

    @Override
    public GearType getGearType() {
        return GearTypes.SWORD.get();
    }

    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slotId, boolean isSelected) {
        BladeStateAccess.of(stack).ifPresent(state -> {
            if (state.getCarryType() == null) {
                state.setCarryType(CarryType.DEFAULT);
            }
            double gearDamage = CompatReflection.gearAttackDamage(stack);
            if (gearDamage > 0.0D && Math.abs(state.getBaseAttackModifier() - (float) gearDamage) > 0.01F) {
                state.setBaseAttackModifier((float) gearDamage);
            }
        });
        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity instanceof SBToolItemEntity) {
            return super.onEntityItemUpdate(stack, entity);
        }
        // Only the server replaces the drop. The parent would also replace it on the client.
        if (entity.level().isClientSide) {
            return false;
        }

        SBToolItemEntity bladeEntity = new SBToolItemEntity(SlashBladeModule.SB_TOOL_ENTITY.get(), entity.level());
        // restoreFrom copies the UUID of the still-registered drop.
        var bladeId = bladeEntity.getUUID();
        bladeEntity.restoreFrom(entity);
        bladeEntity.setUUID(bladeId);
        bladeEntity.init();
        bladeEntity.setPickUpDelay(40);
        bladeEntity.setDeltaMovement(entity.getDeltaMovement());
        if (!entity.level().addFreshEntity(bladeEntity)) {
            return false;
        }
        entity.discard();
        return true;
    }
}
