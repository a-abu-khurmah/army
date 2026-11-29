package de.flugzeugmod.police;

import de.flugzeugmod.weapon.GunType;
import org.jetbrains.annotations.Nullable;

/** Die Fußtruppen der Fahndung. */
public enum PoliceRank {
    //        id                 Leben Tempo Nahkampf Rüstung Waffe          NPC-Streuung Feuerpause
    PATROL("police_officer",     20,  0.30, 5,       2,      null,          0f,          0),
    GUNNER("police_gunner",      24,  0.30, 3,       4,      GunType.PISTOL, 0.05f,      30),
    SWAT("police_swat",          34,  0.31, 4,       10,     GunType.RIFLE,  0.05f,      12),
    SOLDIER("military_soldier",  40,  0.32, 5,       12,     GunType.RIFLE,  0.04f,      8);

    public final String id;
    public final double health;
    public final double speed;
    public final double melee;
    public final double armor;
    @Nullable
    public final GunType gun;
    public final float npcSpread;
    public final int fireInterval;

    PoliceRank(String id, double health, double speed, double melee, double armor, @Nullable GunType gun,
               float npcSpread, int fireInterval) {
        this.id = id;
        this.health = health;
        this.speed = speed;
        this.melee = melee;
        this.armor = armor;
        this.gun = gun;
        this.npcSpread = npcSpread;
        this.fireInterval = fireInterval;
    }
}
