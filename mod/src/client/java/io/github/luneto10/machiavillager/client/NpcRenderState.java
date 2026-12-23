package io.github.luneto10.machiavillager.client;

import io.github.luneto10.machiavillager.domain.look.Face;
import io.github.luneto10.machiavillager.domain.look.Outfit;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/** What the renderer needs from a character for one frame. */
public class NpcRenderState extends HumanoidRenderState {
    public Outfit outfit = Outfit.SOLDIER;
    public Face face = Face.NORMAL;
}
