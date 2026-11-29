package de.flugzeugmod.weapon;

import de.flugzeugmod.police.PoliceUnit;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Sofort-Treffer-Schüsse ("Hitscan"): Strahl gegen Blöcke und Wesen, Leuchtspur aus Partikeln. */
public final class Ballistics {
    private Ballistics() {
    }

    public static void fire(ServerWorld world, LivingEntity shooter, Vec3d from, Vec3d dir, GunType gun, float extraSpread) {
        world.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), gun.sound(), SoundCategory.HOSTILE,
                gun == GunType.SNIPER ? 4f : 2.5f, 0.92f + world.random.nextFloat() * 0.16f);
        world.spawnParticles(ParticleTypes.SMOKE, from.x + dir.x * 0.8, from.y + dir.y * 0.8, from.z + dir.z * 0.8,
                2, 0.02, 0.02, 0.02, 0.01);
        boolean police = shooter instanceof PoliceUnit;
        float spread = gun.spread + extraSpread;
        for (int p = 0; p < gun.pellets; p++) {
            Vec3d d = dir.add(world.random.nextGaussian() * spread, world.random.nextGaussian() * spread,
                    world.random.nextGaussian() * spread).normalize();
            Vec3d to = from.add(d.multiply(gun.range));
            BlockHitResult block = world.raycast(new RaycastContext(from, to,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, shooter));
            Vec3d end = block.getType() == HitResult.Type.MISS ? to : block.getPos();
            Box box = new Box(from, end).expand(1.0);
            EntityHitResult hit = ProjectileUtil.raycast(shooter, from, end, box, e -> canHit(shooter, e, police),
                    from.squaredDistanceTo(end));
            if (hit != null) {
                end = hit.getPos();
                hurt(world, shooter, hit.getEntity(), gun);
            } else if (block.getType() != HitResult.Type.MISS) {
                world.spawnParticles(ParticleTypes.CRIT, end.x, end.y, end.z, 3, 0.05, 0.05, 0.05, 0.05);
            }
            tracer(world, from, end, gun == GunType.TASER);
        }
    }

    private static boolean canHit(LivingEntity shooter, Entity e, boolean police) {
        if (e == shooter || !e.isAlive() || e.isSpectator() || !e.canHit()) return false;
        if (shooter.isConnectedThroughVehicle(e)) return false;
        // Polizei schießt nicht auf eigene Leute
        return !(police && (e instanceof PoliceUnit || e.getCommandTags().contains(PoliceUnit.TAG)));
    }

    private static void hurt(ServerWorld world, LivingEntity shooter, Entity target, GunType gun) {
        DamageSource source = shooter instanceof PlayerEntity player
                ? world.getDamageSources().playerAttack(player)
                : world.getDamageSources().mobAttack(shooter);
        if (target instanceof LivingEntity living) {
            living.timeUntilRegen = 0; // Dauerfeuer soll auch innerhalb der Unverwundbarkeit treffen
            if (gun == GunType.TASER) {
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 4));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 60, 1));
            }
        }
        target.damage(world, source, gun.damage);
        world.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getBodyY(0.6), target.getZ(),
                2, 0.1, 0.1, 0.1, 0.1);
    }

    private static void tracer(ServerWorld world, Vec3d from, Vec3d to, boolean electric) {
        Vec3d delta = to.subtract(from);
        double len = delta.length();
        int steps = (int) Math.min(40, len / 1.5);
        for (int i = 1; i <= steps; i++) {
            Vec3d p = from.add(delta.multiply(i / (double) (steps + 1)));
            world.spawnParticles(electric ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }
}
