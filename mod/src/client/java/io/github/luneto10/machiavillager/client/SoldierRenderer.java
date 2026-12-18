package io.github.luneto10.machiavillager.client;

import io.github.luneto10.machiavillager.minecraft.army.SoldierEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;

/** Draws a soldier with the player model and the default skin, like the Machiavillager, until it has its own. */
public class SoldierRenderer
        extends HumanoidMobRenderer<SoldierEntity, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {

    private static final float SHADOW_RADIUS = 0.5f;

    public SoldierRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), SHADOW_RADIUS);
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState state) {
        return DefaultPlayerSkin.getDefaultTexture();
    }
}
