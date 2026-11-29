package de.flugzeugmod.entity;

import de.flugzeugmod.ModSounds;
import de.flugzeugmod.police.PoliceUnit;
import de.flugzeugmod.police.WantedManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.ProjectileAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Polizei-Räumpanzer: langsam, sehr robust, feuert Granaten mit dem drehbaren Turm. */
public class TankEntity extends PathAwareEntity implements RangedAttackMob, PoliceUnit {
    public TankEntity(EntityType<? extends TankEntity> type, World world) {
        super(type, world);
        goalSelector.add(2, new ProjectileAttackGoal(this, 1.0, 70, 100, 40f));
        goalSelector.add(4, new PoliceOfficerEntity.SearchLastKnownGoal(this, 1.0));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 5, true, false,
                (target, w) -> WantedManager.level(target) >= 4));
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 260)
                .add(EntityAttributes.ARMOR, 20)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.18)
                .add(EntityAttributes.STEP_HEIGHT, 1.5)
                .add(EntityAttributes.FOLLOW_RANGE, 64);
    }

    @Override
    public double sightRange() {
        return 64;
    }

    /** Der Turm (= Kopf) darf sich ganz herumdrehen. */
    @Override
    public int getMaxHeadRotation() {
        return 180;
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
        return true;
    }

    @Override
    public void shootAt(LivingEntity target, float pullProgress) {
        if (!(getEntityWorld() instanceof ServerWorld world)) return;
        float yaw = (float) Math.toRadians(getHeadYaw());
        Vec3d muzzle = new Vec3d(getX() - Math.sin(yaw) * 3.2, getY() + 2.0, getZ() + Math.cos(yaw) * 3.2);
        GrenadeEntity shell = new GrenadeEntity(world, this, GrenadeEntity.Kind.SHELL);
        shell.setPosition(muzzle);
        double dx = target.getX() - muzzle.x, dz = target.getZ() - muzzle.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double dy = target.getBodyY(0.3) - muzzle.y + 0.0031 * dist * dist; // Fallkurve ausgleichen
        shell.setVelocity(dx, dy, dz, 2.2f, 2f);
        world.spawnEntity(shell);
        world.playSound(null, getX(), getY(), getZ(), ModSounds.CANNON, SoundCategory.HOSTILE, 6f, 0.9f);
        world.spawnParticles(ParticleTypes.EXPLOSION, muzzle.x, muzzle.y, muzzle.z, 1, 0, 0, 0, 0);
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (getEntityWorld() instanceof ServerWorld world) {
            world.createExplosion(this, getX(), getY() + 1, getZ(), 3.5f, World.ExplosionSourceType.NONE);
        }
    }
}
