package de.flugzeugmod.item;

import de.flugzeugmod.entity.GrenadeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Handgranate: werfen, prallt ab, explodiert nach 2,5 Sekunden (zerstört keine Blöcke). */
public class GrenadeItem extends Item {
    public GrenadeItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_SNOWBALL_THROW,
                SoundCategory.PLAYERS, 0.6f, 0.6f);
        if (!world.isClient()) {
            GrenadeEntity g = new GrenadeEntity(world, user, GrenadeEntity.Kind.HAND);
            g.setVelocity(user, user.getPitch(), user.getYaw(), 0f, 1.1f, 1f);
            world.spawnEntity(g);
        }
        user.getItemCooldownManager().set(stack, 20);
        if (!user.isInCreativeMode()) stack.decrement(1);
        return ActionResult.SUCCESS;
    }
}
