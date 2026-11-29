package de.flugzeugmod.item;

import de.flugzeugmod.police.WantedManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Umschlag mit Bestechungsgeld: -1 Stern (bis 3 Sterne, einmal pro Minute). */
public class BribeItem extends Item {
    public BribeItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (user instanceof ServerPlayerEntity sp && WantedManager.bribe(sp) && !sp.isInCreativeMode()) {
            user.getStackInHand(hand).decrement(1);
        }
        return ActionResult.SUCCESS;
    }
}
