package de.flugzeugmod.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Schlagstock: wenig Schaden, bremst das Ziel kurz aus. */
public class BatonItem extends Item {
    public BatonItem(Settings settings) {
        super(settings);
    }

    @Override
    public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.postHit(stack, target, attacker);
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 1));
    }
}
