package io.github.luneto10.machiavillager.client;

import io.github.luneto10.machiavillager.minecraft.informant.InformantEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws the informant with the shared character look. */
public class InformantRenderer extends NpcRenderer<InformantEntity> {
    public InformantRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
