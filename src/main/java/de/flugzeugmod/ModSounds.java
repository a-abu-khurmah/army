package de.flugzeugmod;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {
    public static final SoundEvent ENGINE_PROPELLER = register("engine_propeller");
    public static final SoundEvent ENGINE_JET = register("engine_jet");
    public static final SoundEvent CRASH = register("crash");
    public static final SoundEvent STALL_WARNING = register("stall_warning");
    public static final SoundEvent REFUEL = register("refuel");
    public static final SoundEvent ENGINE_CAR = register("engine_car");
    public static final SoundEvent ENGINE_BIKE = register("engine_bike");
    public static final SoundEvent HORN = register("horn");
    public static final SoundEvent GUN_PISTOL = register("gun_pistol");
    public static final SoundEvent GUN_SHOTGUN = register("gun_shotgun");
    public static final SoundEvent GUN_RIFLE = register("gun_rifle");
    public static final SoundEvent GUN_SNIPER = register("gun_sniper");
    public static final SoundEvent TASER = register("taser");
    public static final SoundEvent GRENADE_LAUNCH = register("grenade_launch");
    public static final SoundEvent CANNON = register("cannon");
    public static final SoundEvent SIREN = register("siren");
    public static final SoundEvent ROTOR = register("rotor");
    public static final SoundEvent JET_FLYBY = register("jet_flyby");
    public static final SoundEvent DRONE_BUZZ = register("drone_buzz");
    public static final SoundEvent WANTED_UP = register("wanted_up");

    private ModSounds() {
    }

    private static SoundEvent register(String name) {
        Identifier id = FlugzeugMod.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void init() {
        // Lädt die Klasse und registriert damit alle Sounds.
    }
}
