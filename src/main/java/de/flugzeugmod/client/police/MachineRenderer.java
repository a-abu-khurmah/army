package de.flugzeugmod.client.police;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

/** Renderer für alle Polizei-/Militärmaschinen (Hubschrauber, Jet, Drohne, Panzer, Absperrung). */
public class MachineRenderer<T extends MobEntity> extends MobEntityRenderer<T, MachineRenderState, MachineModel> {
    private final Identifier texture;
    private final float spinSpeed;
    private final int blinkTicks;

    public MachineRenderer(EntityRendererFactory.Context ctx, EntityModelLayer layer, Identifier texture,
                           float shadow, float spinSpeed, int blinkTicks) {
        super(ctx, new MachineModel(ctx.getPart(layer)), shadow);
        this.texture = texture;
        this.spinSpeed = spinSpeed;
        this.blinkTicks = blinkTicks;
    }

    @Override
    public MachineRenderState createRenderState() {
        return new MachineRenderState();
    }

    @Override
    public void updateRenderState(T entity, MachineRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        float t = entity.age + tickProgress;
        state.spin = t * spinSpeed;
        state.blinking = blinkTicks > 0;
        state.blinkPhase = blinkTicks > 0 && ((int) (t / blinkTicks)) % 2 == 0;
    }

    @Override
    public Identifier getTexture(MachineRenderState state) {
        return texture;
    }
}
