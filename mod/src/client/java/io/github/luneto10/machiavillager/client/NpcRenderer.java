package io.github.luneto10.machiavillager.client;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.look.Face;
import io.github.luneto10.machiavillager.minecraft.npc.Dressed;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.PathfinderMob;

/**
 * Draws a character of the empire with the player model and the skin of its outfit. Armor is never drawn, on
 * purpose: the skin shows the rank, so what they wear only counts for protection.
 */
public abstract class NpcRenderer<T extends PathfinderMob & Dressed>
        extends HumanoidMobRenderer<T, NpcRenderState, HumanoidModel<NpcRenderState>> {

    private static final float SHADOW_RADIUS = 0.5f;

    protected NpcRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), SHADOW_RADIUS);
    }

    @Override
    public NpcRenderState createRenderState() {
        return new NpcRenderState();
    }

    @Override
    public void extractRenderState(T entity, NpcRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.outfit = entity.outfit();
    }

    @Override
    public Identifier getTextureLocation(NpcRenderState state) {
        String face = state.face == Face.NORMAL ? "" : "_" + Wire.name(state.face);
        return Identifier.fromNamespaceAndPath(
                Machiavillager.MOD_ID, "textures/entity/" + Wire.name(state.outfit) + face + ".png");
    }
}
