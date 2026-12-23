package io.github.luneto10.machiavillager.minecraft.npc;

import io.github.luneto10.machiavillager.domain.look.Outfit;

/** A character whose outfit is decided on the server and synced to every client. */
public interface Dressed {
    Outfit outfit();
}
