package de.flugzeugmod.entity;

import de.flugzeugmod.ModSounds;
import de.flugzeugmod.police.PoliceUnit;
import de.flugzeugmod.police.WantedManager;
import de.flugzeugmod.weapon.Ballistics;
import de.flugzeugmod.weapon.GunType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/**
 * Alles aus der Luft: Polizeihubschrauber, Militär-Kampfhubschrauber, Kampfjet (Luftangriff) und Kamikaze-Drohne.
 * Eigene, einfache Flugsteuerung statt Wegfindung.
 */
public class AirUnitEntity extends PathAwareEntity implements PoliceUnit {
    public enum Kind {
        //                   Leben Rüstung Sicht
        POLICE_HELI("police_helicopter", 90, 8, 64),
        GUNSHIP("military_gunship",     160, 14, 80),
        JET("military_jet",              80, 10, 0),
        DRONE("military_drone",           6, 0, 40);

        public final String id;
        public final double health;
        public final double armor;
        public final double sight;

        Kind(String id, double health, double armor, double sight) {
            this.id = id;
            this.health = health;
            this.armor = armor;
            this.sight = sight;
        }
    }

    private final Kind kind;
    private double orbit;
    private int burst;
    private int fireCooldown = 40;
    private int rocketCooldown = 60;
    // Jet
    private Vec3d heading;
    private int passes;
    private int bombs;
    private boolean diving;

    public AirUnitEntity(EntityType<? extends AirUnitEntity> type, World world, Kind kind) {
        super(type, world);
        this.kind = kind;
        setNoGravity(true);
        this.orbit = world.random.nextDouble() * Math.PI * 2;
        if (kind == Kind.JET) this.noClip = true;
    }

    public static DefaultAttributeContainer.Builder createAttributes(Kind kind) {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, kind.health)
                .add(EntityAttributes.ARMOR, kind.armor)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.FOLLOW_RANGE, 160)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.3);
    }

    public Kind getKind() {
        return kind;
    }

    @Override
    public double sightRange() {
        return kind.sight;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean handleFallDamage(double fallDistance, float damagePerDistance, DamageSource damageSource) {
        return false;
    }

    /** Eigene Flugbewegung: Geschwindigkeit wird direkt übernommen, ohne Bodenreibung. */
    @Override
    public void travel(Vec3d movementInput) {
        move(MovementType.SELF, getVelocity());
    }

    @Override
    public void tick() {
        super.tick();
        World world = getEntityWorld();
        if (world.isClient()) {
            if (kind == Kind.JET && random.nextInt(2) == 0) {
                Vec3d back = getRotationVector().multiply(-2.5);
                world.addParticleClient(ParticleTypes.CLOUD, getX() + back.x, getY() + 0.6, getZ() + back.z, 0, 0, 0);
            }
            return;
        }
        ServerWorld sw = (ServerWorld) world;
        ServerPlayerEntity target = WantedManager.nearestWanted(sw, getX(), getZ(), kind == Kind.JET ? 400 : 200,
                kind == Kind.POLICE_HELI ? 1 : 6);
        if (target == null) {
            leave();
            return;
        }
        switch (kind) {
            case POLICE_HELI, GUNSHIP -> tickHelicopter(sw, target);
            case JET -> tickJet(sw, target);
            case DRONE -> tickDrone(sw, target);
        }
    }

    private void leave() {
        setVelocity(getRotationVector().multiply(0.8).add(0, 0.25, 0));
        if (age % 20 == 0 && getEntityWorld().getClosestPlayer(this, 96) == null) discard();
    }

    private void steer(Vec3d goal, double maxSpeed, double response) {
        Vec3d want = goal.subtract(getX(), getY(), getZ());
        if (want.lengthSquared() > maxSpeed * maxSpeed) want = want.normalize().multiply(maxSpeed);
        setVelocity(getVelocity().lerp(want, response));
    }

    private void face(double x, double z) {
        float yaw = (float) (MathHelper.atan2(z - getZ(), x - getX()) * 180 / Math.PI) - 90f;
        float smooth = MathHelper.stepUnwrappedAngleTowards(getYaw(), yaw, 6f);
        setYaw(smooth);
        setBodyYaw(smooth);
        setHeadYaw(smooth);
    }

    private double groundY(ServerWorld world, double x, double z) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING, MathHelper.floor(x), MathHelper.floor(z));
    }

    // ------------------------------------------------------------------
    private void tickHelicopter(ServerWorld world, ServerPlayerEntity target) {
        boolean gunship = kind == Kind.GUNSHIP;
        boolean sees = canSee(target) && distanceTo(target) < kind.sight;
        Vec3d center = sees ? new Vec3d(target.getX(), target.getY(), target.getZ()) : WantedManager.lastKnown(target);
        double radius = gunship ? 22 : 14;
        orbit += gunship ? 0.018 : 0.025;
        double gx = center.x + Math.cos(orbit) * radius;
        double gz = center.z + Math.sin(orbit) * radius;
        double gy = Math.max(center.y + (gunship ? 18 : 14), groundY(world, gx, gz) + 8);
        steer(new Vec3d(gx, gy, gz), gunship ? 0.75 : 0.55, 0.08);
        face(center.x, center.z);

        if (age % 30 == 0) {
            world.playSound(null, getX(), getY(), getZ(), ModSounds.ROTOR, SoundCategory.HOSTILE, 6f, gunship ? 0.8f : 1f);
        }
        if (!sees) return;

        // Feuerstöße mit dem Bordgeschütz
        if (burst > 0) {
            if (age % 3 == 0) {
                burst--;
                Vec3d from = new Vec3d(getX(), getY() - 0.5, getZ());
                Vec3d aim = new Vec3d(target.getX(), target.getBodyY(0.5), target.getZ()).subtract(from).normalize();
                Ballistics.fire(world, this, from, aim, GunType.RIFLE, gunship ? 0.04f : 0.06f);
            }
        } else if (--fireCooldown <= 0) {
            burst = gunship ? 6 : 4;
            fireCooldown = gunship ? 35 : 50;
        }
        // Raketen vom Kampfhubschrauber – treffen den Spieler und die Häuser um ihn herum
        if (gunship && --rocketCooldown <= 0) {
            rocketCooldown = 70 + random.nextInt(40);
            for (int i = 0; i < 2; i++) {
                GrenadeEntity rocket = new GrenadeEntity(world, this, GrenadeEntity.Kind.ROCKET);
                rocket.setPosition(getX() + (i == 0 ? -1.2 : 1.2), getY() - 0.3, getZ());
                double dx = target.getX() + random.nextGaussian() * 3 - rocket.getX();
                double dy = target.getY() - rocket.getY();
                double dz = target.getZ() + random.nextGaussian() * 3 - rocket.getZ();
                rocket.setVelocity(dx, dy, dz, 1.6f, 1.5f);
                world.spawnEntity(rocket);
            }
            world.playSound(null, getX(), getY(), getZ(), ModSounds.GRENADE_LAUNCH, SoundCategory.HOSTILE, 4f, 0.7f);
        }
    }

    // ------------------------------------------------------------------
    private void tickJet(ServerWorld world, ServerPlayerEntity target) {
        double alt = Math.max(target.getY() + 32, groundY(world, getX(), getZ()) + 20);
        if (heading == null) {
            heading = new Vec3d(target.getX() - getX(), 0, target.getZ() - getZ()).normalize();
            bombs = 0;
        }
        double speed = 1.8;
        Vec3d vel = new Vec3d(heading.x * speed, MathHelper.clamp((alt - getY()) * 0.1, -0.5, 0.5), heading.z * speed);
        setVelocity(vel);
        float yaw = (float) (MathHelper.atan2(heading.z, heading.x) * 180 / Math.PI) - 90f;
        setYaw(yaw);
        setBodyYaw(yaw);
        setHeadYaw(yaw);

        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        double along = dx * heading.x + dz * heading.z;        // >0: Ziel liegt noch vor uns
        double horiz = Math.sqrt(dx * dx + dz * dz);

        if (along > 0 && along < 70 && age % 40 == 0) {
            world.playSound(null, target.getX(), target.getY() + 10, target.getZ(), ModSounds.JET_FLYBY,
                    SoundCategory.HOSTILE, 8f, 1f);
        }
        // Bomben fallen mit dem Schwung des Jets nach vorne – Abwurf etwas vor dem Ziel
        double fall = Math.sqrt(2 * (getY() - target.getY()) / 0.06);
        double lead = speed * 0.6 * fall;
        if (along > lead - 18 && along < lead + 10 && bombs < 8 && age % 3 == 0) {
            bombs++;
            GrenadeEntity bomb = new GrenadeEntity(world, this, GrenadeEntity.Kind.BOMB);
            bomb.setPosition(getX(), getY() - 1, getZ());
            bomb.setVelocity(new Vec3d(heading.x * speed * 0.6 + random.nextGaussian() * 0.08, -0.2,
                    heading.z * speed * 0.6 + random.nextGaussian() * 0.08));
            world.spawnEntity(bomb);
        }
        // Am Ende des Überflugs umdrehen, nach drei Angriffen abdrehen
        if (along < -140 && horiz > 140) {
            passes++;
            if (passes >= 3) {
                discard();
                return;
            }
            heading = new Vec3d(dx, 0, dz).normalize();
            bombs = 0;
        }
    }

    // ------------------------------------------------------------------
    private void tickDrone(ServerWorld world, ServerPlayerEntity target) {
        Vec3d aim = new Vec3d(target.getX(), target.getBodyY(0.5), target.getZ());
        double horiz = Math.sqrt(squaredDistanceTo(target.getX(), getY(), target.getZ()));
        if (!diving && horiz < 10 && canSee(target)) diving = true;
        if (diving) {
            steer(aim, 0.95, 0.35);
            if (squaredDistanceTo(aim) < 2.5 || horizontalCollision || verticalCollision) {
                detonate(world);
                return;
            }
        } else {
            Vec3d spot = canSee(target) ? aim : WantedManager.lastKnown(target);
            double gy = Math.max(spot.y + 7, groundY(world, getX(), getZ()) + 4);
            steer(new Vec3d(spot.x, gy, spot.z), 0.6, 0.12);
        }
        face(target.getX(), target.getZ());
        if (age > 1200) detonate(world);
    }

    private void detonate(ServerWorld world) {
        World.ExplosionSourceType type = WantedManager.destruction ? World.ExplosionSourceType.MOB : World.ExplosionSourceType.NONE;
        world.createExplosion(this, getX(), getY(), getZ(), 2.4f, type);
        discard();
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (getEntityWorld() instanceof ServerWorld world) {
            world.createExplosion(this, getX(), getY(), getZ(), kind == Kind.DRONE ? 1.5f : 3f,
                    World.ExplosionSourceType.NONE);
        }
    }
}
