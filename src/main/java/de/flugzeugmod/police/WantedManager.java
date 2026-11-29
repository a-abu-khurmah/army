package de.flugzeugmod.police;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.flugzeugmod.ModSounds;
import de.flugzeugmod.entity.AirUnitEntity;
import de.flugzeugmod.entity.CarEntity;
import de.flugzeugmod.entity.CarType;
import de.flugzeugmod.entity.ModEntities;
import de.flugzeugmod.network.WantedPayload;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Das Fahndungssystem (Server). Verbrechen erhöhen die Stufe (1–6 Sterne), Einheiten rücken je nach Stufe an.
 * Abbauen: verstecken (niemand sieht dich), Lackier-Werkstatt, Bestechungsgeld, sich ergeben – oder sterben.
 */
public final class WantedManager {
    public static final int MAX_LEVEL = 6;
    /** Militär-Sprengkörper zerstören Blöcke. Umschaltbar mit /fahndung zerstoerung an|aus (zusätzlich gilt mobGriefing). */
    public static boolean destruction = true;

    private enum Unit { PATROL, GUNNER, SWAT, SOLDIER, CAR, BARRICADE, HELI, TANK, GUNSHIP, JET, DRONE }

    /** Wie viele Einheiten bei welcher Stufe gleichzeitig da sind (Index = Sterne). */
    private static final int[][] TABLE = {
            //          PATROL GUNNER SWAT SOLDIER CAR BARR HELI TANK GUNSHIP JET DRONE
            /* 0 */ {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
            /* 1 */ {2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
            /* 2 */ {2, 2, 0, 0, 1, 0, 0, 0, 0, 0, 0},
            /* 3 */ {1, 4, 0, 0, 1, 2, 0, 0, 0, 0, 0},
            /* 4 */ {0, 2, 4, 0, 2, 3, 1, 0, 0, 0, 0},
            /* 5 */ {0, 0, 5, 0, 2, 3, 1, 1, 0, 0, 0},
            /* 6 */ {0, 0, 2, 5, 0, 3, 0, 1, 2, 1, 3},
    };

    private static final class State {
        int level;
        long lastSeen;
        long lastCrime;
        Vec3d lastKnown = Vec3d.ZERO;
        boolean seen;
        int spawnCooldown;
        int jetCooldown = 200;
        long bribeAt = -10000;
        int sentLevel = -1;
        boolean sentSeen;
        float sentEscape = -1;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final Map<UUID, Integer> LEAVING = new HashMap<>();

    private WantedManager() {
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(WantedPayload.ID, WantedPayload.CODEC);

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            onHurt(entity, source);
            return true;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register(WantedManager::onDeath);
        ServerTickEvents.END_SERVER_TICK.register(WantedManager::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.getPlayer().getUuid()));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            for (String name : new String[]{"fahndung", "wanted"}) {
                dispatcher.register(CommandManager.literal(name)
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .then(CommandManager.literal("zerstoerung")
                                .then(CommandManager.literal("an").executes(ctx -> setDestruction(ctx, true)))
                                .then(CommandManager.literal("aus").executes(ctx -> setDestruction(ctx, false))))
                        .then(CommandManager.argument("sterne", IntegerArgumentType.integer(0, MAX_LEVEL))
                                .executes(ctx -> setCmd(ctx, ctx.getSource().getPlayerOrThrow()))
                                .then(CommandManager.argument("spieler", EntityArgumentType.player())
                                        .executes(ctx -> setCmd(ctx, EntityArgumentType.getPlayer(ctx, "spieler"))))));
            }
        });
    }

    private static int setDestruction(CommandContext<ServerCommandSource> ctx, boolean on) {
        destruction = on;
        ctx.getSource().sendFeedback(() -> Text.translatable(on ? "message.flugzeugmod.destruction_on"
                : "message.flugzeugmod.destruction_off"), true);
        return 1;
    }

    private static int setCmd(CommandContext<ServerCommandSource> ctx, ServerPlayerEntity target) throws CommandSyntaxException {
        int stars = IntegerArgumentType.getInteger(ctx, "sterne");
        State s = state(target);
        s.level = stars;
        s.lastSeen = now(target);
        s.lastKnown = pos(target);
        ctx.getSource().sendFeedback(() -> Text.translatable("message.flugzeugmod.wanted_set",
                target.getDisplayName(), stars), true);
        return 1;
    }

    // ==================================================================
    //  Abfragen
    // ==================================================================

    public static int level(@Nullable LivingEntity entity) {
        if (!(entity instanceof PlayerEntity)) return 0;
        State s = STATES.get(entity.getUuid());
        return s == null ? 0 : s.level;
    }

    public static Vec3d lastKnown(ServerPlayerEntity player) {
        State s = STATES.get(player.getUuid());
        return s == null || s.lastKnown == Vec3d.ZERO ? pos(player) : s.lastKnown;
    }

    /** Nächster gesuchter Spieler (ab minLevel Sternen) in Reichweite. */
    @Nullable
    public static ServerPlayerEntity nearestWanted(ServerWorld world, double x, double z, double range, int minLevel) {
        ServerPlayerEntity best = null;
        double bestD = range * range;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (level(p) < minLevel || p.isSpectator() || p.isInCreativeMode()) continue;
            double dx = p.getX() - x, dz = p.getZ() - z;
            double d = dx * dx + dz * dz;
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    /** Wo eine Fußstreife suchen soll (letzter bekannter Ort eines gesuchten Spielers in der Nähe). */
    @Nullable
    public static Vec3d searchSpotNear(MobEntity mob) {
        if (!(mob.getEntityWorld() instanceof ServerWorld world)) return null;
        ServerPlayerEntity p = nearestWanted(world, mob.getX(), mob.getZ(), 96, 1);
        if (p == null) return null;
        Vec3d spot = lastKnown(p);
        // Jede Streife sucht etwas anders – so wird die Gegend abgesucht
        long seed = mob.getUuid().getLeastSignificantBits() + world.getTime() / 200;
        double a = (seed % 360) * Math.PI / 180;
        double r = 3 + Math.floorMod(seed, 7);
        return spot.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    // ==================================================================
    //  Verbrechen
    // ==================================================================

    /** 0 = kein Verbrechen, 1 = Zivilist, 2 = Polizei/Militär. */
    private static int victimClass(Entity victim) {
        if (victim instanceof PoliceUnit) return 2;
        if (victim instanceof VillagerEntity || victim instanceof WanderingTraderEntity
                || victim instanceof IronGolemEntity || victim instanceof PlayerEntity) return 1;
        return 0;
    }

    @Nullable
    private static ServerPlayerEntity criminal(LivingEntity victim, DamageSource source) {
        if (source.getAttacker() instanceof ServerPlayerEntity p && p != victim && !p.isSpectator()) return p;
        return null;
    }

    private static void onHurt(LivingEntity victim, DamageSource source) {
        ServerPlayerEntity p = criminal(victim, source);
        if (p == null) return;
        int cls = victimClass(victim);
        if (cls == 0) return;
        raiseTo(p, cls == 2 ? 2 : 1);
    }

    private static void onDeath(LivingEntity victim, DamageSource source) {
        if (victim instanceof ServerPlayerEntity dead) {
            State s = STATES.get(dead.getUuid());
            if (s != null && s.level > 0) {
                s.level = 0;
                dead.sendMessage(Text.translatable("message.flugzeugmod.wanted_dead"), false);
            }
            return;
        }
        ServerPlayerEntity p = criminal(victim, source);
        if (p == null || victimClass(victim) == 0) return;
        State s = state(p);
        raiseTo(p, Math.min(MAX_LEVEL, s.level + 1));
    }

    private static void raiseTo(ServerPlayerEntity p, int min) {
        State s = state(p);
        long t = now(p);
        s.lastCrime = t;
        s.lastSeen = t;          // bei einer Tat weiß die Polizei, wo du bist
        s.lastKnown = pos(p);
        if (min > s.level) {
            s.level = Math.min(MAX_LEVEL, min);
            s.spawnCooldown = 0;
            p.sendMessage(Text.translatable("message.flugzeugmod.wanted_up", s.level), true);
            p.getEntityWorld().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.WANTED_UP,
                    SoundCategory.PLAYERS, 1f, 0.8f + s.level * 0.08f);
        }
    }

    // ==================================================================
    //  Fahndung abbauen
    // ==================================================================

    private static void clear(ServerPlayerEntity p, String messageKey) {
        State s = STATES.get(p.getUuid());
        if (s != null) s.level = 0;
        p.sendMessage(Text.translatable(messageKey), false);
    }

    private static boolean seenRecently(ServerPlayerEntity p, int ticks) {
        State s = STATES.get(p.getUuid());
        return s != null && now(p) - s.lastSeen < ticks;
    }

    /** Sich ergeben: Fahndung weg, aber Kaution (3 Smaragde pro Stern) und alle Schusswaffen sind weg. */
    public static void surrender(ServerPlayerEntity p) {
        int lvl = level(p);
        int bail = removeEmeralds(p.getInventory(), 3 * lvl);
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.getItem() instanceof de.flugzeugmod.item.GunItem || st.getItem() instanceof de.flugzeugmod.item.GrenadeLauncherItem
                    || st.isOf(de.flugzeugmod.item.ModItems.GRENADE)) {
                inv.setStack(i, ItemStack.EMPTY);
            }
        }
        clear(p, "message.flugzeugmod.wanted_surrender");
        p.sendMessage(Text.translatable("message.flugzeugmod.wanted_bail", bail), false);
    }

    /** Bestechungsgeld: senkt um einen Stern – klappt nur bis 3 Sterne und höchstens einmal pro Minute. */
    public static boolean bribe(ServerPlayerEntity p) {
        State s = STATES.get(p.getUuid());
        if (s == null || s.level == 0) {
            p.sendMessage(Text.translatable("message.flugzeugmod.wanted_none"), true);
            return false;
        }
        if (s.level > 3) {
            p.sendMessage(Text.translatable("message.flugzeugmod.bribe_too_high"), true);
            return false;
        }
        if (now(p) - s.bribeAt < 1200) {
            p.sendMessage(Text.translatable("message.flugzeugmod.bribe_wait"), true);
            return false;
        }
        s.bribeAt = now(p);
        s.level--;
        s.lastSeen = now(p);
        p.sendMessage(Text.translatable("message.flugzeugmod.bribe_ok", s.level), true);
        return true;
    }

    /** Lackier-Werkstatt: nur wenn dich gerade niemand sieht; kostet 5 Smaragde pro Stern. */
    public static void paintShop(ServerPlayerEntity p) {
        int lvl = level(p);
        if (lvl == 0) {
            p.sendMessage(Text.translatable("message.flugzeugmod.wanted_none"), true);
            return;
        }
        if (seenRecently(p, 60)) {
            p.sendMessage(Text.translatable("message.flugzeugmod.paint_seen"), true);
            return;
        }
        int cost = 5 * lvl;
        if (countEmeralds(p.getInventory()) < cost && !p.isInCreativeMode()) {
            p.sendMessage(Text.translatable("message.flugzeugmod.paint_money", cost), true);
            return;
        }
        if (!p.isInCreativeMode()) removeEmeralds(p.getInventory(), cost);
        clear(p, p.hasVehicle() ? "message.flugzeugmod.paint_ok_car" : "message.flugzeugmod.paint_ok_foot");
        p.getEntityWorld().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.REFUEL, SoundCategory.BLOCKS, 1f, 1.4f);
    }

    private static int countEmeralds(PlayerInventory inv) {
        int n = 0;
        for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(Items.EMERALD)) n += inv.getStack(i).getCount();
        return n;
    }

    private static int removeEmeralds(PlayerInventory inv, int amount) {
        int removed = 0;
        for (int i = 0; i < inv.size() && removed < amount; i++) {
            ItemStack st = inv.getStack(i);
            if (!st.isOf(Items.EMERALD)) continue;
            int take = Math.min(st.getCount(), amount - removed);
            st.decrement(take);
            removed += take;
        }
        return removed;
    }

    // ==================================================================
    //  Ablauf pro Tick
    // ==================================================================

    private static void tick(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            State s = STATES.get(p.getUuid());
            if (s == null) continue;
            ServerWorld world = (ServerWorld) p.getEntityWorld();
            long t = world.getTime();
            if (s.level > 0) tickWanted(world, p, s, t);
            sync(p, s, t);
        }
        if (server.getTicks() % 40 == 0) {
            for (ServerWorld world : server.getWorlds()) cleanup(world);
        }
    }

    private static void tickWanted(ServerWorld world, ServerPlayerEntity p, State s, long t) {
        if (t % 10 == 0) {
            s.seen = !p.isInCreativeMode() && anyUnitSees(world, p);
            if (s.seen) {
                s.lastSeen = t;
                s.lastKnown = pos(p);
            }
            // Geklautes Polizeiauto
            if (p.getVehicle() instanceof CarEntity car && car.getCommandTags().contains(PoliceUnit.TAG)) {
                car.removeCommandTag(PoliceUnit.TAG);
                p.sendMessage(Text.translatable("message.flugzeugmod.stolen_car"), true);
                raiseTo(p, Math.max(s.level, 2));
            }
        }
        // Mit dem Fahrzeug in die Lackier-Werkstatt fahren
        if (t % 20 == 0 && p.hasVehicle() && nearPaintShop(world, p.getBlockPos())) paintShop(p);
        if (s.level == 0) return;

        long need = escapeTicks(s.level);
        if (t - s.lastSeen >= need) {
            s.level--;
            s.lastSeen = t;
            p.sendMessage(Text.translatable(s.level == 0 ? "message.flugzeugmod.wanted_clear"
                    : "message.flugzeugmod.wanted_down", s.level), true);
            return;
        }
        if (s.jetCooldown > 0) s.jetCooldown--;
        if (--s.spawnCooldown <= 0) {
            s.spawnCooldown = 25;
            if (!p.isInCreativeMode()) reinforce(world, p, s);
        }
    }

    private static boolean nearPaintShop(ServerWorld world, BlockPos center) {
        for (BlockPos bp : BlockPos.iterate(center.add(-2, -1, -2), center.add(2, 1, 2))) {
            if (world.getBlockState(bp).isOf(de.flugzeugmod.block.ModBlocks.PAINT_SHOP)) return true;
        }
        return false;
    }

    private static long escapeTicks(int level) {
        return (10 + 4L * level) * 20;
    }

    private static boolean anyUnitSees(ServerWorld world, ServerPlayerEntity p) {
        List<LivingEntity> units = world.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(80),
                e -> e instanceof PoliceUnit && e.isAlive());
        for (LivingEntity e : units) {
            double range = ((PoliceUnit) e).sightRange();
            if (range > 0 && e.squaredDistanceTo(p) < range * range && e.canSee(p)) return true;
        }
        return false;
    }

    private static void sync(ServerPlayerEntity p, State s, long t) {
        float escape = s.level == 0 || s.seen ? 0f
                : MathHelper.clamp((t - s.lastSeen) / (float) escapeTicks(s.level), 0f, 1f);
        escape = Math.round(escape * 40f) / 40f;
        if (s.level != s.sentLevel || s.seen != s.sentSeen || escape != s.sentEscape) {
            s.sentLevel = s.level;
            s.sentSeen = s.seen;
            s.sentEscape = escape;
            ServerPlayNetworking.send(p, new WantedPayload(s.level, s.seen, escape));
        }
    }

    // ==================================================================
    //  Einheiten anfordern und abziehen
    // ==================================================================

    private static void reinforce(ServerWorld world, ServerPlayerEntity p, State s) {
        EnumMap<Unit, Integer> have = new EnumMap<>(Unit.class);
        for (Entity e : world.getEntitiesByClass(Entity.class, p.getBoundingBox().expand(160),
                e -> e.isAlive() && e.getCommandTags().contains(PoliceUnit.TAG))) {
            Unit u = classify(e);
            if (u != null) have.merge(u, 1, Integer::sum);
        }
        int[] want = TABLE[s.level];
        for (Unit u : Unit.values()) {
            if (have.getOrDefault(u, 0) >= want[u.ordinal()]) continue;
            if (u == Unit.JET) {
                if (s.jetCooldown > 0) continue;
                s.jetCooldown = 500; // ein Luftangriff alle ~25 s
            }
            spawn(world, p, u);
            return; // höchstens eine Einheit pro Anforderung
        }
    }

    @Nullable
    private static Unit classify(Entity e) {
        EntityType<?> t = e.getType();
        if (t == ModEntities.POLICE_OFFICER) return Unit.PATROL;
        if (t == ModEntities.POLICE_GUNNER) return Unit.GUNNER;
        if (t == ModEntities.POLICE_SWAT) return Unit.SWAT;
        if (t == ModEntities.MILITARY_SOLDIER) return Unit.SOLDIER;
        if (t == ModEntities.POLICE_CAR) return Unit.CAR;
        if (t == ModEntities.BARRICADE) return Unit.BARRICADE;
        if (t == ModEntities.POLICE_HELICOPTER) return Unit.HELI;
        if (t == ModEntities.TANK) return Unit.TANK;
        if (t == ModEntities.MILITARY_GUNSHIP) return Unit.GUNSHIP;
        if (t == ModEntities.MILITARY_JET) return Unit.JET;
        if (t == ModEntities.MILITARY_DRONE) return Unit.DRONE;
        return null;
    }

    private static void spawn(ServerWorld world, ServerPlayerEntity p, Unit u) {
        EntityType<?> type = switch (u) {
            case PATROL -> ModEntities.POLICE_OFFICER;
            case GUNNER -> ModEntities.POLICE_GUNNER;
            case SWAT -> ModEntities.POLICE_SWAT;
            case SOLDIER -> ModEntities.MILITARY_SOLDIER;
            case CAR -> ModEntities.POLICE_CAR;
            case BARRICADE -> ModEntities.BARRICADE;
            case HELI -> ModEntities.POLICE_HELICOPTER;
            case TANK -> ModEntities.TANK;
            case GUNSHIP -> ModEntities.MILITARY_GUNSHIP;
            case JET -> ModEntities.MILITARY_JET;
            case DRONE -> ModEntities.MILITARY_DRONE;
        };
        Vec3d at = switch (u) {
            case HELI, GUNSHIP -> air(world, p, 60, 80, 28);
            case JET -> air(world, p, 220, 240, 40);
            case DRONE -> air(world, p, 40, 55, 14);
            case BARRICADE, CAR -> ground(world, p, 14, 24);
            default -> ground(world, p, 22, 38);
        };
        if (at == null) return;
        Entity e = type.create(world, SpawnReason.EVENT);
        if (e == null) return;
        float yaw = (float) (MathHelper.atan2(p.getZ() - at.z, p.getX() - at.x) * 180 / Math.PI) - 90f;
        if (u == Unit.BARRICADE || u == Unit.CAR) yaw += 90f; // quer zur Straße
        e.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0f);
        e.addCommandTag(PoliceUnit.TAG);
        if (e instanceof CarEntity car) {
            car.setSiren(true);
            car.setFuel(CarType.POLICE_CAR.maxFuel / 2);
        }
        if (e instanceof MobEntity mob) {
            mob.setHeadYaw(yaw);
            mob.setBodyYaw(yaw);
        }
        world.spawnEntity(e);
    }

    @Nullable
    private static Vec3d ground(ServerWorld world, ServerPlayerEntity p, double min, double max) {
        for (int i = 0; i < 12; i++) {
            double a = world.random.nextDouble() * Math.PI * 2;
            double d = min + world.random.nextDouble() * (max - min);
            int x = MathHelper.floor(p.getX() + Math.cos(a) * d);
            int z = MathHelper.floor(p.getZ() + Math.sin(a) * d);
            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - p.getY()) > 12) continue;              // nicht auf Dächer oder in Schluchten
            BlockPos below = new BlockPos(x, y - 1, z);
            if (!world.getFluidState(below).isEmpty()) continue;
            return new Vec3d(x + 0.5, y, z + 0.5);
        }
        return null;
    }

    private static Vec3d air(ServerWorld world, ServerPlayerEntity p, double min, double max, double height) {
        double a = world.random.nextDouble() * Math.PI * 2;
        double d = min + world.random.nextDouble() * (max - min);
        double x = p.getX() + Math.cos(a) * d, z = p.getZ() + Math.sin(a) * d;
        double ground = world.getTopY(Heightmap.Type.MOTION_BLOCKING, MathHelper.floor(x), MathHelper.floor(z));
        return new Vec3d(x, Math.max(p.getY(), ground) + height, z);
    }

    /** Einheiten ohne gesuchten Spieler in der Nähe rücken nach 10 s ab. */
    private static void cleanup(ServerWorld world) {
        List<Entity> tagged = new ArrayList<>();
        for (Entity e : world.iterateEntities()) {
            if (e.getCommandTags().contains(PoliceUnit.TAG)) tagged.add(e);
        }
        for (Entity e : tagged) {
            if (nearestWanted(world, e.getX(), e.getZ(), 160, 1) != null) {
                LEAVING.remove(e.getUuid());
                continue;
            }
            int left = LEAVING.merge(e.getUuid(), 40, Integer::sum);
            if (left < 200) continue;
            LEAVING.remove(e.getUuid());
            if (e.hasPassengers()) {
                e.removeCommandTag(PoliceUnit.TAG);
                continue;
            }
            e.discard();
        }
        if (LEAVING.size() > 512) LEAVING.clear();
    }

    // ==================================================================

    private static State state(ServerPlayerEntity p) {
        return STATES.computeIfAbsent(p.getUuid(), id -> new State());
    }

    private static long now(ServerPlayerEntity p) {
        return p.getEntityWorld().getTime();
    }

    private static Vec3d pos(Entity e) {
        return new Vec3d(e.getX(), e.getY(), e.getZ());
    }
}
