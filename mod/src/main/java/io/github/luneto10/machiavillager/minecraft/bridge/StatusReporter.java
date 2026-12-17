package io.github.luneto10.machiavillager.minecraft.bridge;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.bridge.BridgeClient;
import io.github.luneto10.machiavillager.domain.bridge.ActionStatus;
import io.github.luneto10.machiavillager.domain.bridge.Reason;
import java.util.List;
import java.util.Objects;

/**
 * Sends the status messages of one action request through the bridge. The sequences live here once, so every
 * action reports in the same order: accepted, running, then succeeded, failed or interrupted. Server thread only.
 */
final class StatusReporter {
    private final BridgeClient bridge;

    StatusReporter(BridgeClient bridge) {
        this.bridge = Objects.requireNonNull(bridge, "bridge");
    }

    /** The request was taken and starts now; the end is reported later. */
    void accepted(String requestId) {
        bridge.send(new ActionStatus.Accepted(requestId));
        bridge.send(new ActionStatus.Running(requestId));
    }

    /** An action that ends the moment it starts: accepted, running, then succeeded. */
    void succeededAtOnce(String requestId) {
        accepted(requestId);
        succeeded(requestId);
    }

    void succeeded(String requestId) {
        succeeded(requestId, List.of());
    }

    /** A succeeded status that carries the facts a query found. */
    void succeeded(String requestId, List<String> facts) {
        bridge.send(new ActionStatus.Succeeded(requestId, facts));
    }

    void interrupted(String requestId, int spoken, int of) {
        bridge.send(new ActionStatus.Interrupted(requestId, spoken, of));
    }

    /** Ends a started request that cannot finish, and says why. */
    void failed(String requestId, Reason reason) {
        bridge.send(new ActionStatus.Failed(requestId, reason.wire()));
    }

    /** Refuses a request before it starts. The reason is logged (never the chat text), so a missing reply can be found. */
    void rejected(String requestId, Reason reason) {
        Machiavillager.LOGGER.info("action {} rejected: {}", requestId, reason.wire());
        bridge.send(new ActionStatus.Rejected(requestId, reason.wire()));
    }
}
