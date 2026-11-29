package de.flugzeugmod.item;

import de.flugzeugmod.weapon.Ballistics;
import de.flugzeugmod.weapon.GunType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Taser, Pistole, Schrotflinte, Sturmgewehr, Scharfschützengewehr. Rechtsklick = schießen (gedrückt halten = Dauerfeuer). */
public class GunItem extends Item {
    private final GunType gun;

    public GunItem(GunType gun, Settings settings) {
        super(settings);
        this.gun = gun;
    }

    public GunType getGun() {
        return gun;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        boolean free = user.isInCreativeMode() || !gun.usesAmmo;
        if (!free && countAmmo(user.getInventory()) == 0) {
            world.playSound(user, user.getX(), user.getY(), user.getZ(), SoundEvents.BLOCK_DISPENSER_FAIL,
                    SoundCategory.PLAYERS, 0.6f, 1.6f);
            user.getItemCooldownManager().set(stack, 10);
            return ActionResult.FAIL;
        }
        user.getItemCooldownManager().set(stack, gun.cooldown);
        if (world instanceof ServerWorld sw) {
            if (!free) takeAmmo(user.getInventory(), 1);
            Ballistics.fire(sw, user, user.getEyePos(), user.getRotationVec(1f), gun, user.isSneaking() ? 0f : 0.01f);
            if (stack.isDamageable()) stack.damage(1, user, hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        } else {
            // Rückstoß: Blick springt etwas nach oben
            user.setPitch(user.getPitch() - gun.recoil * (user.isSneaking() ? 0.5f : 1f));
        }
        return ActionResult.CONSUME;
    }

    public static int countAmmo(PlayerInventory inv) {
        int n = 0;
        for (int i = 0; i < inv.size(); i++) {
            if (inv.getStack(i).isOf(ModItems.AMMO)) n += inv.getStack(i).getCount();
        }
        return n;
    }

    static void takeAmmo(PlayerInventory inv, int amount) {
        for (int i = 0; i < inv.size() && amount > 0; i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isOf(ModItems.AMMO)) continue;
            int take = Math.min(amount, s.getCount());
            s.decrement(take);
            amount -= take;
        }
    }
}
