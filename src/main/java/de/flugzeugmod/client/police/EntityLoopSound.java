package de.flugzeugmod.client.police;

import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;

import java.util.function.Predicate;

/** Dauerton, der einem Wesen folgt (Sirene, Rotor, Drohnensummen) – leiser, wenn die Bedingung aus ist. */
public class EntityLoopSound<T extends Entity> extends MovingSoundInstance {
    private final T entity;
    private final Predicate<T> active;
    private final float loudness;

    public EntityLoopSound(T entity, SoundEvent sound, float loudness, float pitch, Predicate<T> active) {
        super(sound, SoundCategory.HOSTILE, SoundInstance.createRandom());
        this.entity = entity;
        this.active = active;
        this.loudness = loudness;
        this.repeat = true;
        this.repeatDelay = 0;
        this.volume = 0.01f;
        this.pitch = pitch;
        this.x = entity.getX();
        this.y = entity.getY();
        this.z = entity.getZ();
    }

    @Override
    public boolean shouldAlwaysPlay() {
        return true;
    }

    @Override
    public void tick() {
        if (entity.isRemoved()) {
            setDone();
            return;
        }
        x = entity.getX();
        y = entity.getY();
        z = entity.getZ();
        float target = active.test(entity) ? loudness : 0f;
        volume += (target - volume) * 0.25f;
    }
}
