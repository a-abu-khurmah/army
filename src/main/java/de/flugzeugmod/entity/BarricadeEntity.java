package de.flugzeugmod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import de.flugzeugmod.item.ModItems;
import org.jetbrains.annotations.Nullable;

/** Polizei-Absperrung (rot-weiß, mit Blinklicht). Stoppt Autos, lässt sich zerschießen oder rammen. */
public class BarricadeEntity extends PathAwareEntity {
    public BarricadeEntity(EntityType<? extends BarricadeEntity> type, World world) {
        super(type, world);
        setAiDisabled(true);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 30)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isCollidable(@Nullable Entity entity) {
        return true;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        // Eigene Absperrungen: im Kreativmodus mit einem Schlag weg, sonst wie üblich zerstörbar
        if (source.getAttacker() instanceof PlayerEntity p && p.isInCreativeMode()) {
            discard();
            return true;
        }
        return super.damage(world, source, amount);
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (getEntityWorld() instanceof ServerWorld world && !getCommandTags().contains(de.flugzeugmod.police.PoliceUnit.TAG)) {
            dropStack(world, new ItemStack(ModItems.BARRICADE));
        }
    }
}
