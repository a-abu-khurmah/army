package de.flugzeugmod.item;

import de.flugzeugmod.entity.BarricadeEntity;
import de.flugzeugmod.entity.ModEntities;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

/** Stellt eine Absperrung auf (quer zur Blickrichtung). */
public class BarricadeItem extends Item {
    public BarricadeItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!(context.getWorld() instanceof ServerWorld world)) return ActionResult.SUCCESS;
        BlockPos pos = context.getBlockPos().offset(context.getSide());
        BarricadeEntity b = ModEntities.BARRICADE.create(world, SpawnReason.SPAWN_ITEM_USE);
        if (b == null) return ActionResult.FAIL;
        float yaw = context.getPlayer() != null ? context.getPlayer().getYaw() : 0f;
        b.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0f);
        b.setHeadYaw(yaw);
        b.setBodyYaw(yaw);
        b.setPersistent();
        world.spawnEntity(b);
        if (context.getPlayer() == null || !context.getPlayer().isInCreativeMode()) context.getStack().decrement(1);
        return ActionResult.SUCCESS;
    }
}
