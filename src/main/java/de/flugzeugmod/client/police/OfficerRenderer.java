package de.flugzeugmod.client.police;

import de.flugzeugmod.FlugzeugMod;
import de.flugzeugmod.entity.PoliceOfficerEntity;
import de.flugzeugmod.item.GrenadeLauncherItem;
import de.flugzeugmod.item.GunItem;
import de.flugzeugmod.police.PoliceRank;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;

/** Beamte und Soldaten: normales Menschenmodell mit eigenen Uniform-Skins. Waffen werden im Anschlag gehalten. */
public class OfficerRenderer extends BipedEntityRenderer<PoliceOfficerEntity, OfficerRenderState, BipedEntityModel<OfficerRenderState>> {
    private static final Identifier[] SKINS = new Identifier[PoliceRank.values().length];

    static {
        for (PoliceRank r : PoliceRank.values()) {
            SKINS[r.ordinal()] = FlugzeugMod.id("textures/entity/" + r.id + ".png");
        }
    }

    public OfficerRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.ZOMBIE)), 0.5f);
    }

    @Override
    public OfficerRenderState createRenderState() {
        return new OfficerRenderState();
    }

    @Override
    public void updateRenderState(PoliceOfficerEntity entity, OfficerRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.rank = entity.getRank().ordinal();
    }

    @Override
    protected BipedEntityModel.ArmPose getArmPose(PoliceOfficerEntity entity, Arm arm) {
        ItemStack main = entity.getMainHandStack();
        if (arm == entity.getMainArm()
                && (main.getItem() instanceof GunItem || main.getItem() instanceof GrenadeLauncherItem)) {
            return BipedEntityModel.ArmPose.CROSSBOW_HOLD;
        }
        return super.getArmPose(entity, arm);
    }

    @Override
    public Identifier getTexture(OfficerRenderState state) {
        return SKINS[state.rank];
    }
}
