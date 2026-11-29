package de.flugzeugmod.entity;

import de.flugzeugmod.item.ModItems;
import de.flugzeugmod.police.WantedManager;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Alles, was fliegt und explodiert: Handgranate (prallt ab, Zünder 2,5 s), Granatwerfer-Granate,
 * Panzergranate, Rakete (Kampfhubschrauber) und Fliegerbombe (Kampfjet).
 */
public class GrenadeEntity extends ThrownItemEntity {
    public enum Kind {
        HAND(2.5f, false), LAUNCHER(2.2f, false), SHELL(3.0f, true), ROCKET(2.6f, true), BOMB(4.5f, true);

        public final float power;
        /** Militär-Sprengkörper zerstören Blöcke (abschaltbar mit /fahndung zerstoerung aus oder mobGriefing). */
        public final boolean military;

        Kind(float power, boolean military) {
            this.power = power;
            this.military = military;
        }
    }

    private static final TrackedData<Integer> KIND = DataTracker.registerData(GrenadeEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private int fuse = 50;

    public GrenadeEntity(EntityType<? extends GrenadeEntity> type, World world) {
        super(type, world);
    }

    public GrenadeEntity(World world, LivingEntity owner, Kind kind) {
        super(ModEntities.GRENADE, owner, world, stackFor(kind));
        this.dataTracker.set(KIND, kind.ordinal());
    }

    private static ItemStack stackFor(Kind kind) {
        return switch (kind) {
            case ROCKET -> new ItemStack(Items.FIREWORK_ROCKET);
            case BOMB -> new ItemStack(Items.TNT);
            default -> new ItemStack(ModItems.GRENADE);
        };
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(KIND, 0);
    }

    public Kind getKind() {
        return Kind.values()[Math.floorMod(dataTracker.get(KIND), Kind.values().length)];
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.GRENADE;
    }

    @Override
    protected double getGravity() {
        return switch (getKind()) {
            case ROCKET -> 0.0;
            case BOMB -> 0.06;
            default -> 0.03;
        };
    }

    @Override
    public void tick() {
        super.tick();
        World world = getEntityWorld();
        if (world.isClient()) {
            Kind k = getKind();
            world.addParticleClient(k == Kind.ROCKET ? ParticleTypes.FLAME : ParticleTypes.SMOKE,
                    getX(), getY(), getZ(), 0, 0, 0);
            if (k == Kind.ROCKET) world.addParticleClient(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 0, 0.02, 0);
            return;
        }
        if (getKind() == Kind.HAND && --fuse <= 0) explode();
        if (age > 400) discard();
    }

    @Override
    protected void onBlockHit(BlockHitResult hit) {
        super.onBlockHit(hit);
        if (getKind() != Kind.HAND) {
            if (!getEntityWorld().isClient()) explode();
            return;
        }
        // Handgranate prallt ab und verliert Schwung
        Vec3d v = getVelocity();
        Direction.Axis axis = hit.getSide().getAxis();
        v = new Vec3d(axis == Direction.Axis.X ? -v.x : v.x, axis == Direction.Axis.Y ? -v.y : v.y,
                axis == Direction.Axis.Z ? -v.z : v.z).multiply(0.35);
        setVelocity(v);
        Vec3d off = Vec3d.of(hit.getSide().getVector()).multiply(0.05);
        setPosition(hit.getPos().add(off));
    }

    @Override
    protected void onEntityHit(EntityHitResult hit) {
        super.onEntityHit(hit);
        if (getKind() == Kind.HAND) {
            setVelocity(getVelocity().multiply(-0.1));
        } else if (!getEntityWorld().isClient()) {
            explode();
        }
    }

    private void explode() {
        if (isRemoved() || !(getEntityWorld() instanceof ServerWorld world)) return;
        Kind k = getKind();
        World.ExplosionSourceType type = k.military && WantedManager.destruction
                ? World.ExplosionSourceType.MOB : World.ExplosionSourceType.NONE;
        world.createExplosion(this, getX(), getY(), getZ(), k.power, type);
        discard();
    }
}
