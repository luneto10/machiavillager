package io.github.luneto10.machiavillager.minecraft.bridge;

import io.github.luneto10.machiavillager.domain.bridge.Reason;
import io.github.luneto10.machiavillager.domain.bridge.SpeakAction;
import io.github.luneto10.machiavillager.domain.speech.SpeechQueue;
import io.github.luneto10.machiavillager.domain.time.Cooldown;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Runs the speak action: checks the request in order, answers through the {@link StatusReporter}, then paces the
 * lines one tick at a time. At most one speech runs at a time. Every method runs on the server thread.
 */
final class SpeechRunner {
    private final MinecraftServer server;
    private final StatusReporter status;
    // Limits unprompted speeches; a zero wait never limits.
    private final Cooldown unpromptedCooldown;
    // Holds the model label of the last accepted reply, for the dev boss bar.
    private final ModelLine lastReply;
    // The speech in progress, or null while he is silent.
    private ActiveSpeech speech;

    SpeechRunner(MinecraftServer server, StatusReporter status, Cooldown unpromptedCooldown, ModelLine lastReply) {
        this.server = Objects.requireNonNull(server, "server");
        this.status = Objects.requireNonNull(status, "status");
        this.unpromptedCooldown = Objects.requireNonNull(unpromptedCooldown, "unpromptedCooldown");
        this.lastReply = Objects.requireNonNull(lastReply, "lastReply");
    }

    /**
     * A speak request from the backend. Checks run in order and stop at the first refusal: the NPC must be loaded,
     * he must not already be busy, a private recipient must be online, and the rate limit must allow it.
     */
    void speak(SpeakAction action) {
        String id = action.requestId();
        Optional<MachiavillagerEntity> npc = MachiavillagerLookup.find(server);
        if (npc.isEmpty()) {
            status.rejected(id, Reason.NPC_UNAVAILABLE);
            return;
        }
        // One speech or meeting at a time: a second request waits for the backend to try again.
        if (speech != null || npc.get().inMeeting()) {
            status.rejected(id, Reason.BUSY);
            return;
        }
        // Checked before the rate limit, so a refused private speech does not use up the unprompted allowance.
        if (action.to().isPresent() && server.getPlayerList().getPlayer(action.to().get()) == null) {
            status.rejected(id, Reason.PLAYER_OFFLINE);
            return;
        }
        // Last check on purpose: it starts the cooldown, so it must run only when the speech really goes ahead.
        if (!allowedByRateLimit(action)) {
            status.rejected(id, Reason.RATE_LIMITED);
            return;
        }

        status.accepted(id);
        // Dev only: the boss bar shows the model of the last reply. A canned line has no model, so it says so.
        lastReply.record(action.model(), action.latencyMs());
        npc.get().setSpeaking(true);
        Optional<ServerPlayer> recipient = action.to().map(server.getPlayerList()::getPlayer);
        speech = new ActiveSpeech(id, npc.get(), new SpeechQueue(action.lines()), recipient);
    }

    /** Called at the end of every server tick: says the next line when its turn comes, or ends the speech. */
    void tick() {
        ActiveSpeech current = speech;
        if (current == null) {
            return;
        }
        // A removed NPC cannot finish his lines, so the request fails rather than hanging.
        if (current.npc().isRemoved()) {
            abort(current, Reason.NPC_UNAVAILABLE);
            return;
        }
        // Private lines have nobody to reach once the recipient is gone, so the request fails the same way.
        if (current.recipientLeft(server)) {
            abort(current, Reason.PLAYER_OFFLINE);
            return;
        }
        // Same order as the meeting: the closing line is read before the speech is called finished.
        if (current.queue().finished()) {
            finish(current);
            return;
        }
        current.queue().tick().ifPresent(line -> speakLine(current, line));
    }

    /**
     * A normal chat message from a player. Within hearing range it cuts normal speech after the current line.
     * Private speech is never cut short.
     */
    void onPlayerChat(ServerPlayer sender) {
        ActiveSpeech current = speech;
        if (current == null || current.interrupted() || !current.interruptible() || !current.hears(sender)) {
            return;
        }
        current.interrupt();
    }

    // Private lines go only to the recipient; normal lines are heard by everyone nearby.
    private static void speakLine(ActiveSpeech current, String line) {
        current.recipient().ifPresentOrElse(
                player -> NpcSpeech.tellPrivately(current.npc(), player, line),
                () -> NpcSpeech.say(current.npc(), line));
    }

    // Reports how the speech ended and frees him for the brain again.
    private void finish(ActiveSpeech current) {
        speech = null;
        current.npc().setSpeaking(false);
        if (current.interrupted()) {
            status.interrupted(current.requestId(), current.queue().spoken(), current.queue().total());
        } else {
            status.succeeded(current.requestId());
        }
    }

    // Ends a speech that cannot finish, and says why. Frees him for the brain again.
    private void abort(ActiveSpeech current, Reason reason) {
        speech = null;
        current.npc().setSpeaking(false);
        status.failed(current.requestId(), reason);
    }

    // A reply answers a player who spoke to him, so it is not unprompted: it skips the limit and never uses it up.
    private boolean allowedByRateLimit(SpeakAction action) {
        return action.inReplyTo().isPresent() || unpromptedCooldown.tryUse(server.getTickCount());
    }
}
