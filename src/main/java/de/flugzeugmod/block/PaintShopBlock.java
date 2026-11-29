package de.flugzeugmod.block;

import de.flugzeugmod.police.WantedManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Lackier-Werkstatt: Rechtsklick (oder mit dem Fahrzeug direkt daneben stehen) löscht die Fahndung,
 * wenn dich gerade keine Einheit sieht. Kostet 5 Smaragde pro Stern.
 */
public class PaintShopBlock extends Block {
    public PaintShopBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (player instanceof ServerPlayerEntity sp) WantedManager.paintShop(sp);
        return ActionResult.SUCCESS;
    }
}
