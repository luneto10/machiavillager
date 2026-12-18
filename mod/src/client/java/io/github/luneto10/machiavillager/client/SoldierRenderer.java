package io.github.luneto10.machiavillager.client;

import io.github.luneto10.machiavillager.minecraft.army.SoldierEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Draws a soldier with the shared character look. */
public class SoldierRenderer extends NpcRenderer<SoldierEntity> {
    public SoldierRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
