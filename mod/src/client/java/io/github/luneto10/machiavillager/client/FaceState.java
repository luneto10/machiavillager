package io.github.luneto10.machiavillager.client;

import io.github.luneto10.machiavillager.domain.look.Face;
import java.util.HashMap;
import java.util.Map;

/** The face each character shows to this player, as the server last said. Client thread only. */
final class FaceState {
    private static final Map<Integer, Face> FACES = new HashMap<>();

    private FaceState() {}

    static void accept(int entityId, Face face) {
        FACES.put(entityId, face);
    }

    static Face of(int entityId) {
        return FACES.getOrDefault(entityId, Face.NORMAL);
    }

    static void clear() {
        FACES.clear();
    }
}
