package de.flugzeugmod.entity;

import de.flugzeugmod.FlugzeugMod;
import de.flugzeugmod.police.PoliceRank;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;

import java.util.EnumMap;
import java.util.Map;

public final class ModEntities {
    private static final Map<PlaneType, EntityType<PlaneEntity>> TYPES = new EnumMap<>(PlaneType.class);

    public static final EntityType<PlaneEntity> PROPELLER_PLANE = register(PlaneType.PROPELLER);
    public static final EntityType<PlaneEntity> JET = register(PlaneType.JET);
    public static final EntityType<PlaneEntity> TRANSPORT_PLANE = register(PlaneType.TRANSPORT);

    private static final Map<CarType, EntityType<CarEntity>> CAR_TYPES = new EnumMap<>(CarType.class);
    public static final EntityType<CarEntity> SPORTS_CAR = registerCar(CarType.SPORTS);
    public static final EntityType<CarEntity> OFFROAD_CAR = registerCar(CarType.OFFROAD);
    public static final EntityType<CarEntity> DIRT_BIKE = registerCar(CarType.DIRT_BIKE);
    public static final EntityType<CarEntity> YACHT = registerCar(CarType.YACHT);
    public static final EntityType<CarEntity> POLICE_CAR = registerCar(CarType.POLICE_CAR);

    // ---------------- Polizei & Militär ----------------
    public static final EntityType<PoliceOfficerEntity> POLICE_OFFICER = officer(PoliceRank.PATROL);
    public static final EntityType<PoliceOfficerEntity> POLICE_GUNNER = officer(PoliceRank.GUNNER);
    public static final EntityType<PoliceOfficerEntity> POLICE_SWAT = officer(PoliceRank.SWAT);
    public static final EntityType<PoliceOfficerEntity> MILITARY_SOLDIER = officer(PoliceRank.SOLDIER);
    public static final EntityType<AirUnitEntity> POLICE_HELICOPTER = air(AirUnitEntity.Kind.POLICE_HELI, 3.2f, 2.4f);
    public static final EntityType<AirUnitEntity> MILITARY_GUNSHIP = air(AirUnitEntity.Kind.GUNSHIP, 3.4f, 2.4f);
    public static final EntityType<AirUnitEntity> MILITARY_JET = air(AirUnitEntity.Kind.JET, 4.0f, 1.6f);
    public static final EntityType<AirUnitEntity> MILITARY_DRONE = air(AirUnitEntity.Kind.DRONE, 0.9f, 0.4f);
    public static final EntityType<TankEntity> TANK = registerLiving("police_tank",
            EntityType.Builder.<TankEntity>create(TankEntity::new, SpawnGroup.MISC).dimensions(3.4f, 2.3f).maxTrackingRange(12));
    public static final EntityType<BarricadeEntity> BARRICADE = registerLiving("barricade",
            EntityType.Builder.<BarricadeEntity>create(BarricadeEntity::new, SpawnGroup.MISC).dimensions(2.0f, 1.1f).maxTrackingRange(8));
    public static final EntityType<GrenadeEntity> GRENADE = registerLiving("grenade",
            EntityType.Builder.<GrenadeEntity>create(GrenadeEntity::new, SpawnGroup.MISC).dimensions(0.3f, 0.3f)
                    .maxTrackingRange(8).trackingTickInterval(2));

    private ModEntities() {
    }

    private static EntityType<PlaneEntity> register(PlaneType planeType) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, FlugzeugMod.id(planeType.id));
        EntityType<PlaneEntity> type = EntityType.Builder
                .<PlaneEntity>create((entityType, world) -> new PlaneEntity(entityType, world, planeType), SpawnGroup.MISC)
                .dimensions(planeType.width, planeType.height)
                .maxTrackingRange(10)
                .trackingTickInterval(1)
                .build(key);
        Registry.register(Registries.ENTITY_TYPE, key, type);
        TYPES.put(planeType, type);
        return type;
    }

    private static EntityType<CarEntity> registerCar(CarType carType) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, FlugzeugMod.id(carType.id));
        EntityType<CarEntity> type = EntityType.Builder
                .<CarEntity>create((entityType, world) -> new CarEntity(entityType, world, carType), SpawnGroup.MISC)
                .dimensions(carType.width, carType.height)
                .maxTrackingRange(10)
                .trackingTickInterval(1)
                .build(key);
        Registry.register(Registries.ENTITY_TYPE, key, type);
        CAR_TYPES.put(carType, type);
        return type;
    }

    private static EntityType<PoliceOfficerEntity> officer(PoliceRank rank) {
        return registerLiving(rank.id, EntityType.Builder.<PoliceOfficerEntity>create(
                (type, world) -> new PoliceOfficerEntity(type, world, rank), SpawnGroup.MISC)
                .dimensions(0.6f, 1.95f).maxTrackingRange(10));
    }

    private static EntityType<AirUnitEntity> air(AirUnitEntity.Kind kind, float w, float h) {
        return registerLiving(kind.id, EntityType.Builder.<AirUnitEntity>create(
                (type, world) -> new AirUnitEntity(type, world, kind), SpawnGroup.MISC)
                .dimensions(w, h).maxTrackingRange(16).trackingTickInterval(1));
    }

    private static <T extends Entity> EntityType<T> registerLiving(String id, EntityType.Builder<T> builder) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, FlugzeugMod.id(id));
        EntityType<T> type = builder.build(key);
        return Registry.register(Registries.ENTITY_TYPE, key, type);
    }

    public static EntityType<CarEntity> getCar(CarType carType) {
        return CAR_TYPES.get(carType);
    }

    public static EntityType<PlaneEntity> get(PlaneType planeType) {
        return TYPES.get(planeType);
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(POLICE_OFFICER, PoliceOfficerEntity.createAttributes(PoliceRank.PATROL));
        FabricDefaultAttributeRegistry.register(POLICE_GUNNER, PoliceOfficerEntity.createAttributes(PoliceRank.GUNNER));
        FabricDefaultAttributeRegistry.register(POLICE_SWAT, PoliceOfficerEntity.createAttributes(PoliceRank.SWAT));
        FabricDefaultAttributeRegistry.register(MILITARY_SOLDIER, PoliceOfficerEntity.createAttributes(PoliceRank.SOLDIER));
        FabricDefaultAttributeRegistry.register(POLICE_HELICOPTER, AirUnitEntity.createAttributes(AirUnitEntity.Kind.POLICE_HELI));
        FabricDefaultAttributeRegistry.register(MILITARY_GUNSHIP, AirUnitEntity.createAttributes(AirUnitEntity.Kind.GUNSHIP));
        FabricDefaultAttributeRegistry.register(MILITARY_JET, AirUnitEntity.createAttributes(AirUnitEntity.Kind.JET));
        FabricDefaultAttributeRegistry.register(MILITARY_DRONE, AirUnitEntity.createAttributes(AirUnitEntity.Kind.DRONE));
        FabricDefaultAttributeRegistry.register(TANK, TankEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(BARRICADE, BarricadeEntity.createAttributes());
    }
}
