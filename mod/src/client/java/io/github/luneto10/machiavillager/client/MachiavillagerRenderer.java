package io.github.luneto10.machiavillager.client;

import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws Machiavillager with the shared character look. */
public class MachiavillagerRenderer extends NpcRenderer<MachiavillagerEntity> {
    public MachiavillagerRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void extractRenderState(MachiavillagerEntity entity, NpcRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.face = FaceState.of(entity.getId());
    }
}
