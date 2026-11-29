package de.flugzeugmod.client.police;

import de.flugzeugmod.FlugzeugMod;
import de.flugzeugmod.ModSounds;
import de.flugzeugmod.client.model.PoliceModels;
import de.flugzeugmod.client.render.CarRenderer;
import de.flugzeugmod.entity.AirUnitEntity;
import de.flugzeugmod.entity.CarEntity;
import de.flugzeugmod.entity.CarType;
import de.flugzeugmod.entity.ModEntities;
import de.flugzeugmod.entity.TankEntity;
import de.flugzeugmod.network.WantedPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

/** Alles Client-seitige für Polizei, Militär und Waffen. */
public final class PoliceClient {
    public static final EntityModelLayer POLICE_CAR_LAYER = layer("police_car");
    public static final EntityModelLayer HELI_LAYER = layer("police_helicopter");
    public static final EntityModelLayer GUNSHIP_LAYER = layer("military_gunship");
    public static final EntityModelLayer JET_LAYER = layer("military_jet");
    public static final EntityModelLayer DRONE_LAYER = layer("military_drone");
    public static final EntityModelLayer TANK_LAYER = layer("police_tank");
    public static final EntityModelLayer BARRICADE_LAYER = layer("barricade");

    private PoliceClient() {
    }

    private static EntityModelLayer layer(String name) {
        return new EntityModelLayer(FlugzeugMod.id(name), "main");
    }

    private static Identifier tex(String name) {
        return FlugzeugMod.id("textures/entity/" + name + ".png");
    }

    public static void init() {
        EntityModelLayerRegistry.registerModelLayer(POLICE_CAR_LAYER, PoliceModels::createPoliceCar);
        EntityModelLayerRegistry.registerModelLayer(HELI_LAYER, PoliceModels::createHelicopter);
        EntityModelLayerRegistry.registerModelLayer(GUNSHIP_LAYER, PoliceModels::createGunship);
        EntityModelLayerRegistry.registerModelLayer(JET_LAYER, PoliceModels::createJet);
        EntityModelLayerRegistry.registerModelLayer(DRONE_LAYER, PoliceModels::createDrone);
        EntityModelLayerRegistry.registerModelLayer(TANK_LAYER, PoliceModels::createTank);
        EntityModelLayerRegistry.registerModelLayer(BARRICADE_LAYER, PoliceModels::createBarricade);

        EntityRendererRegistry.register(ModEntities.POLICE_CAR, ctx -> new CarRenderer(ctx, POLICE_CAR_LAYER,
                tex("police_car"), CarType.POLICE_CAR.scale));
        EntityRendererRegistry.register(ModEntities.POLICE_OFFICER, OfficerRenderer::new);
        EntityRendererRegistry.register(ModEntities.POLICE_GUNNER, OfficerRenderer::new);
        EntityRendererRegistry.register(ModEntities.POLICE_SWAT, OfficerRenderer::new);
        EntityRendererRegistry.register(ModEntities.MILITARY_SOLDIER, OfficerRenderer::new);
        EntityRendererRegistry.register(ModEntities.POLICE_HELICOPTER, ctx -> new MachineRenderer<>(ctx, HELI_LAYER,
                tex("police_helicopter"), 1.5f, 1.6f, 5));
        EntityRendererRegistry.register(ModEntities.MILITARY_GUNSHIP, ctx -> new MachineRenderer<>(ctx, GUNSHIP_LAYER,
                tex("military_gunship"), 1.5f, 1.7f, 10));
        EntityRendererRegistry.register(ModEntities.MILITARY_JET, ctx -> new MachineRenderer<>(ctx, JET_LAYER,
                tex("military_jet"), 0f, 0f, 8));
        EntityRendererRegistry.register(ModEntities.MILITARY_DRONE, ctx -> new MachineRenderer<>(ctx, DRONE_LAYER,
                tex("military_drone"), 0.3f, 2.5f, 6));
        EntityRendererRegistry.register(ModEntities.TANK, ctx -> new MachineRenderer<>(ctx, TANK_LAYER,
                tex("police_tank"), 2.0f, 0f, 5));
        EntityRendererRegistry.register(ModEntities.BARRICADE, ctx -> new MachineRenderer<>(ctx, BARRICADE_LAYER,
                tex("barricade"), 0.8f, 0f, 8));
        EntityRendererRegistry.register(ModEntities.GRENADE, FlyingItemEntityRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(WantedPayload.ID, (payload, context) -> WantedHud.receive(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> WantedHud.reset());
        HudElementRegistry.addLast(FlugzeugMod.id("wanted_hud"), WantedHud::render);

        // Dauertöne: Sirene, Rotoren, Drohnen-Summen, Panzermotor
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            var sounds = MinecraftClient.getInstance().getSoundManager();
            if (entity instanceof CarEntity car && car.getCarType() == CarType.POLICE_CAR) {
                sounds.play(new EntityLoopSound<>(car, ModSounds.SIREN, 2.2f, 1f, CarEntity::isSirenOn));
            } else if (entity instanceof AirUnitEntity air) {
                switch (air.getKind()) {
                    case POLICE_HELI -> sounds.play(new EntityLoopSound<>(air, ModSounds.ROTOR, 4f, 1f, a -> a.isAlive()));
                    case GUNSHIP -> sounds.play(new EntityLoopSound<>(air, ModSounds.ROTOR, 5f, 0.8f, a -> a.isAlive()));
                    case JET -> sounds.play(new EntityLoopSound<>(air, ModSounds.ENGINE_JET, 8f, 0.7f, a -> a.isAlive()));
                    case DRONE -> sounds.play(new EntityLoopSound<>(air, ModSounds.DRONE_BUZZ, 3f, 1f, a -> a.isAlive()));
                }
            } else if (entity instanceof TankEntity tank) {
                sounds.play(new EntityLoopSound<>(tank, ModSounds.ENGINE_CAR, 1.5f, 0.45f, t -> t.isAlive()));
            }
        });
    }
}
