package de.flugzeugmod.client.police;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.util.math.MathHelper;

/** Gemeinsames Modell: Hauptrotor (yaw), Heckrotor (pitch), Propeller (roll), Turm (= Kopf), Blinklichter. */
public class MachineModel extends EntityModel<MachineRenderState> {
    private final ModelPart rotor;
    private final ModelPart tailRotor;
    private final ModelPart prop;
    private final ModelPart turret;
    private final ModelPart lightsA;
    private final ModelPart lightsB;

    public MachineModel(ModelPart root) {
        super(root, RenderLayers::entityTranslucent);
        this.rotor = root.getChild("rotor");
        this.tailRotor = root.getChild("tail_rotor");
        this.prop = root.getChild("prop");
        this.turret = root.getChild("turret");
        this.lightsA = root.getChild("lights_a");
        this.lightsB = root.getChild("lights_b");
    }

    @Override
    public void setAngles(MachineRenderState state) {
        super.setAngles(state);
        rotor.yaw = state.spin;
        tailRotor.pitch = state.spin * 1.7f;
        prop.roll = state.spin * 2.2f;
        turret.yaw = state.relativeHeadYaw * MathHelper.RADIANS_PER_DEGREE;
        boolean a = !state.blinking || state.blinkPhase;
        boolean b = !state.blinking || !state.blinkPhase;
        lightsA.visible = a;
        lightsB.visible = b;
    }
}
