package io.github.luneto10.machiavillager.client.settings;

import io.github.luneto10.machiavillager.minecraft.settings.SettingsSyncPayload;
import java.util.Optional;

/** The settings of the server this client is in, from its last sync. Empty when no server is joined. Client only. */
public final class ServerSettingsState {
    private static volatile SettingsSyncPayload latest;

    private ServerSettingsState() {}

    /** Keeps the newest sync from the server. */
    public static void accept(SettingsSyncPayload sync) {
        latest = sync;
    }

    /** Forgets the server's settings when the connection ends. */
    public static void clear() {
        latest = null;
    }

    public static Optional<SettingsSyncPayload> latest() {
        return Optional.ofNullable(latest);
    }
}
