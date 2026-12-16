package io.github.luneto10.machiavillager.domain.bridge;

import io.github.luneto10.machiavillager.domain.Ids;

/** Makes the ids of events the mod reports. Pure: no Minecraft types, so the domain tests cover it. */
public final class EventIds {
    // Event ids are "evt_" plus 16 hex digits.
    private static final String PREFIX = "evt_";

    private EventIds() {}

    /** A new event id. Random rather than sequential: the backend only needs ids to be unique. */
    public static String newEventId() {
        return Ids.random(PREFIX);
    }
}
