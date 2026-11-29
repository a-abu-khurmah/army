package de.flugzeugmod.item;

import de.flugzeugmod.ModSounds;
import de.flugzeugmod.entity.GrenadeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Granatwerfer: verschießt Handgranaten als Aufschlaggranaten (explodieren beim Treffer). */
public class GrenadeLauncherItem extends Item {
    public GrenadeLauncherItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        boolean creative = user.isInCreativeMode();
        int slot = findGrenade(user.getInventory());
        if (!creative && slot < 0) {
            world.playSound(user, user.getX(), user.getY(), user.getZ(), SoundEvents.BLOCK_DISPENSER_FAIL,
                    SoundCategory.PLAYERS, 0.6f, 1.2f);
            return ActionResult.FAIL;
        }
        user.getItemCooldownManager().set(stack, 25);
        if (!world.isClient()) {
            if (!creative) user.getInventory().getStack(slot).decrement(1);
            GrenadeEntity g = new GrenadeEntity(world, user, GrenadeEntity.Kind.LAUNCHER);
            g.setVelocity(user, user.getPitch(), user.getYaw(), 0f, 1.9f, 0.5f);
            world.spawnEntity(g);
            world.playSound(null, user.getX(), user.getY(), user.getZ(), ModSounds.GRENADE_LAUNCH,
                    SoundCategory.PLAYERS, 1.5f, 1f);
        } else {
            user.setPitch(user.getPitch() - 5f);
        }
        return ActionResult.CONSUME;
    }

    private static int findGrenade(PlayerInventory inv) {
        for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(ModItems.GRENADE)) return i;
        return -1;
    }
}
