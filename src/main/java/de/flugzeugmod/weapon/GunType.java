package de.flugzeugmod.weapon;

import de.flugzeugmod.ModSounds;
import net.minecraft.sound.SoundEvent;

/** Werte aller Schusswaffen (Spieler und Polizei benutzen dieselben). */
public enum GunType {
    //        Reichweite Schaden Kugeln Streuung Abklingzeit Munition Rückstoß
    TASER(       10f,    1f,     1,     0.010f,  30,          false,   0.5f),
    PISTOL(      48f,    6f,     1,     0.015f,  8,           true,    2.0f),
    SHOTGUN(     20f,    3.5f,   8,     0.090f,  22,          true,    6.0f),
    RIFLE(       64f,    5f,     1,     0.025f,  4,           true,    1.2f),
    SNIPER(     160f,   18f,     1,     0.002f,  40,          true,    8.0f);

    public final float range;
    public final float damage;
    public final int pellets;
    public final float spread;
    public final int cooldown;
    public final boolean usesAmmo;
    public final float recoil;

    GunType(float range, float damage, int pellets, float spread, int cooldown, boolean usesAmmo, float recoil) {
        this.range = range;
        this.damage = damage;
        this.pellets = pellets;
        this.spread = spread;
        this.cooldown = cooldown;
        this.usesAmmo = usesAmmo;
        this.recoil = recoil;
    }

    public SoundEvent sound() {
        return switch (this) {
            case TASER -> ModSounds.TASER;
            case PISTOL -> ModSounds.GUN_PISTOL;
            case SHOTGUN -> ModSounds.GUN_SHOTGUN;
            case RIFLE -> ModSounds.GUN_RIFLE;
            case SNIPER -> ModSounds.GUN_SNIPER;
        };
    }
}
