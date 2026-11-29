package de.flugzeugmod.entity;

import de.flugzeugmod.item.ModItems;
import de.flugzeugmod.police.PoliceRank;
import de.flugzeugmod.police.PoliceUnit;
import de.flugzeugmod.police.WantedManager;
import de.flugzeugmod.weapon.Ballistics;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.ProjectileAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;

/** Streifenbeamter, Polizist mit Pistole, SEK und Soldat – gleiche Klasse, Rang bestimmt Waffe und KI. */
public class PoliceOfficerEntity extends PathAwareEntity implements RangedAttackMob, PoliceUnit {
    private final PoliceRank rank;

    public PoliceOfficerEntity(EntityType<? extends PoliceOfficerEntity> type, World world, PoliceRank rank) {
        super(type, world);
        this.rank = rank;
        // Ziele erst hier, weil initGoals() vor dem Setzen von "rank" läuft
        goalSelector.add(0, new SwimGoal(this));
        if (rank.gun != null) {
            goalSelector.add(2, new ProjectileAttackGoal(this, 1.0, rank.fireInterval, rank.fireInterval + 10,
                    Math.min(rank.gun.range * 0.6f, 28f)));
        } else {
            goalSelector.add(2, new MeleeAttackGoal(this, 1.25, false));
        }
        goalSelector.add(4, new SearchLastKnownGoal(this, 1.1));
        goalSelector.add(6, new WanderAroundFarGoal(this, 0.7));
        goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 10f));
        goalSelector.add(8, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 5, true, false,
                (target, w) -> WantedManager.level(target) > 0));
        equipStack(EquipmentSlot.MAINHAND, new ItemStack(weaponItem(rank)));
    }

    private static Item weaponItem(PoliceRank rank) {
        return switch (rank) {
            case PATROL -> ModItems.BATON;
            case GUNNER -> ModItems.PISTOL;
            case SWAT, SOLDIER -> ModItems.RIFLE;
        };
    }

    public static DefaultAttributeContainer.Builder createAttributes(PoliceRank rank) {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, rank.health)
                .add(EntityAttributes.MOVEMENT_SPEED, rank.speed)
                .add(EntityAttributes.ATTACK_DAMAGE, rank.melee)
                .add(EntityAttributes.ARMOR, rank.armor)
                .add(EntityAttributes.FOLLOW_RANGE, 48);
    }

    public PoliceRank getRank() {
        return rank;
    }

    @Override
    public void shootAt(LivingEntity target, float pullProgress) {
        if (rank.gun == null || !(getEntityWorld() instanceof ServerWorld world)) return;
        Vec3d from = getEyePos();
        Vec3d aim = new Vec3d(target.getX(), target.getBodyY(0.6), target.getZ());
        Ballistics.fire(world, this, from, aim.subtract(from).normalize(), rank.gun, rank.npcSpread);
        swingHand(Hand.MAIN_HAND);
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        boolean hit = super.tryAttack(world, target);
        if (hit && rank == PoliceRank.PATROL && target instanceof LivingEntity living) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 1)); // Schlagstock
        }
        return hit;
    }

    /** Schleichen + Rechtsklick mit leerer Hand = sich ergeben. */
    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand == Hand.MAIN_HAND && player.isSneaking() && player.getMainHandStack().isEmpty()
                && player instanceof ServerPlayerEntity sp && WantedManager.level(sp) > 0) {
            WantedManager.surrender(sp);
            return ActionResult.SUCCESS;
        }
        return super.interactMob(player, hand);
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return true;
    }

    /** Läuft zum letzten bekannten Aufenthaltsort des gesuchten Spielers, wenn er nicht zu sehen ist. */
    static class SearchLastKnownGoal extends Goal {
        private final PathAwareEntity mob;
        private final double speed;
        private Vec3d spot;
        private int recheck;

        SearchLastKnownGoal(PathAwareEntity mob, double speed) {
            this.mob = mob;
            this.speed = speed;
            setControls(EnumSet.of(Goal.Control.MOVE));
        }

        @Override
        public boolean canStart() {
            if (mob.getTarget() != null) return false;
            spot = WantedManager.searchSpotNear(mob);
            return spot != null && mob.squaredDistanceTo(spot) > 9;
        }

        @Override
        public void start() {
            recheck = 0;
            mob.getNavigation().startMovingTo(spot.x, spot.y, spot.z, speed);
        }

        @Override
        public boolean shouldContinue() {
            return mob.getTarget() == null && spot != null && !mob.getNavigation().isIdle();
        }

        @Override
        public void tick() {
            if (++recheck % 40 == 0) {
                Vec3d next = WantedManager.searchSpotNear(mob);
                if (next != null && next.squaredDistanceTo(spot) > 16) {
                    spot = next;
                    mob.getNavigation().startMovingTo(spot.x, spot.y, spot.z, speed);
                }
            }
        }
    }
}
