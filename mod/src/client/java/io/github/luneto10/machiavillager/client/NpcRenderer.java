package io.github.luneto10.machiavillager.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.PathfinderMob;

/**
 * Draws a character of the empire with the player model. Armor is never drawn, on purpose: the characters get their
 * own skins, so what they wear only counts for protection. A subclass overrides {@link #skin()} to give its own.
 */
public abstract class NpcRenderer<T extends PathfinderMob>
        extends HumanoidMobRenderer<T, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {

    private static final float SHADOW_RADIUS = 0.5f;

    protected NpcRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), SHADOW_RADIUS);
    }

    /** The texture of this character; the default Steve skin until it has its own. */
    protected Identifier skin() {
        return DefaultPlayerSkin.getDefaultTexture();
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState state) {
        return skin();
    }
}
