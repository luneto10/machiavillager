package io.github.luneto10.machiavillager.minecraft;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.bridge.BridgeClient;
import io.github.luneto10.machiavillager.domain.bridge.BridgeConfig;
import io.github.luneto10.machiavillager.domain.bridge.BridgeState;
import io.github.luneto10.machiavillager.domain.bridge.DebtFacts;
import io.github.luneto10.machiavillager.domain.bridge.DeliverBlackBookAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverDiaryAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverGazetteAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverLinesAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingReplyAction;
import io.github.luneto10.machiavillager.domain.bridge.EventIds;
import io.github.luneto10.machiavillager.domain.bridge.GameEvent;
import io.github.luneto10.machiavillager.domain.bridge.InformantReportEvent;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.bridge.MemoryWipedEvent;
import io.github.luneto10.machiavillager.domain.bridge.NameSoldierAction;
import io.github.luneto10.machiavillager.domain.bridge.SoldierRecruitedEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingReplyEvent;
import io.github.luneto10.machiavillager.domain.meeting.MeetingReplies;
import io.github.luneto10.machiavillager.minecraft.meeting.MeetingAnswers;
import io.github.luneto10.machiavillager.minecraft.story.PlayerLedgers;
import io.github.luneto10.machiavillager.domain.ledger.PlayerLedger;
import java.util.UUID;
import java.util.function.Consumer;
import io.github.luneto10.machiavillager.domain.bridge.ModelLabel;
import io.github.luneto10.machiavillager.domain.bridge.Addressed;
import io.github.luneto10.machiavillager.domain.bridge.NearChatCooldown;
import io.github.luneto10.machiavillager.domain.bridge.BridgeMessage;
import io.github.luneto10.machiavillager.domain.bridge.ChatAddressing;
import io.github.luneto10.machiavillager.domain.bridge.ComeToAction;
import io.github.luneto10.machiavillager.domain.bridge.MeetingNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.PlaySoundAction;
import io.github.luneto10.machiavillager.domain.bridge.TrackDebtAction;
import io.github.luneto10.machiavillager.domain.bridge.PlayerChatEvent;
import io.github.luneto10.machiavillager.domain.WorldId;
import io.github.luneto10.machiavillager.domain.bridge.PrivateChannel;
import io.github.luneto10.machiavillager.domain.bridge.QueryAction;
import io.github.luneto10.machiavillager.domain.bridge.SpeakAction;
import io.github.luneto10.machiavillager.domain.bridge.StopFollowingAction;
import io.github.luneto10.machiavillager.domain.bridge.SettingsChangedEvent;
import io.github.luneto10.machiavillager.domain.bridge.DeliverOverheardVerdictAction;
import io.github.luneto10.machiavillager.domain.bridge.SuggestRelationshipAction;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import io.github.luneto10.machiavillager.minecraft.settings.ServerSettings;
import io.github.luneto10.machiavillager.domain.meeting.MeetingScripts;
import io.github.luneto10.machiavillager.domain.speech.SpeechRules;
import io.github.luneto10.machiavillager.minecraft.bridge.ActionExecutor;
import io.github.luneto10.machiavillager.minecraft.bridge.ModelLine;
import io.github.luneto10.machiavillager.minecraft.bridge.PlayerChatReporter;
import io.github.luneto10.machiavillager.minecraft.bridge.RelationshipNudger;
import io.github.luneto10.machiavillager.minecraft.lines.NpcLines;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Starts the backend bridge with the server and stops it at shutdown. The server is the game-thread executor:
 * {@link MinecraftServer} is an {@link java.util.concurrent.Executor}, so decoded messages wait in its task
 * queue and run on the server thread.
 */
public final class BridgeLifecycle {
    private static final String UNKNOWN_VERSION = "unknown";

    /**
     * Everything one server run owns, built whole and published as one value, so a reader never sees a half-built set.
     * Only {@code lines} is present whenever a server runs; the rest is null when the bridge is off.
     *
     * @param lines the spoken lines; present even with the bridge off, they come from the fallbacks then
     * @param client the running client, null when the bridge is off or its settings were invalid
     * @param executor runs the actions the backend asks for
     * @param requireName read once at server start: when true, only lines that name him are forwarded
     * @param nearCooldown limits overheard lines per player
     * @param modelLine the model label of the last reply, for the dev boss bar
     * @param nudger applies suggested affinity changes
     * @param scripts the whole talks of summoned meetings
     * @param replies the one reply a meeting may await
     */
    private record Session(
            NpcLines lines,
            BridgeClient client,
            ActionExecutor executor,
            boolean requireName,
            NearChatCooldown nearCooldown,
            ModelLine modelLine,
            RelationshipNudger nudger,
            MeetingScripts scripts,
            MeetingReplies replies) {

        // Lines still work without the bridge: they come from the fallbacks, and nothing is asked.
        static Session bridgeOff(NpcLines lines) {
            return new Session(lines, null, null, false, null, null, null, null, null);
        }
    }

    // Set while a server runs; null otherwise. Replaced as a whole, never field by field.
    private static volatile Session activeSession;

    private BridgeLifecycle() {}

    /** Hooks the bridge into the server start and stop events. */
    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(BridgeLifecycle::start);
        ServerLifecycleEvents.SERVER_STOPPING.register(BridgeLifecycle::stop);
        // Speech is paced by the server tick, so it advances even while no player is talking.
        ServerTickEvents.END_SERVER_TICK.register(BridgeLifecycle::tickActions);
        // Before the broadcast: a private @m line is cancelled there, so CHAT_MESSAGE never sees it.
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(BridgeLifecycle::allowChat);
        ServerMessageEvents.CHAT_MESSAGE.register(BridgeLifecycle::onChat);
        ServerLivingEntityEvents.AFTER_DEATH.register(BridgeLifecycle::onDeath);
    }

    /** The running client, or empty when no server is running or the bridge settings were invalid. */
    public static Optional<BridgeClient> current() {
        return field(Session::client);
    }

    /** The nudger of the running server, or empty when the bridge is off. Dev command and executor share it. */
    public static Optional<RelationshipNudger> nudger() {
        return field(Session::nudger);
    }

    /** The spoken lines of the running server, or empty when no server is running. Works with the bridge off. */
    public static Optional<NpcLines> lines() {
        return field(Session::lines);
    }

    /** The whole talks of the running server's meetings, or empty when the bridge is off. */
    public static Optional<MeetingScripts> meetingScripts() {
        return field(Session::scripts);
    }

    /** The reply slot of the running server, or empty when the bridge is off. */
    public static Optional<MeetingReplies> meetingReplies() {
        return field(Session::replies);
    }

    /**
     * Sends the player's answer to the backend and starts waiting for its reply. False when the link is down, so the
     * meeting goes on without a reply.
     */
    public static boolean requestMeetingReply(MeetingReplyEvent event) {
        Session session = activeSession;
        if (session == null || session.client() == null) {
            return false;
        }
        // Expected first, so a reply that comes back at once is not refused.
        session.replies().expect(event.meetingId());
        if (session.client().trySend(event)) {
            return true;
        }
        session.replies().cancel(event.meetingId());
        return false;
    }

    /** Asks the backend for the whole talk of one meeting. False when the link is down, so the meeting keeps its fallback. */
    public static boolean requestMeeting(MeetingNeededEvent event) {
        Session session = activeSession;
        return session != null && session.client() != null && session.client().trySend(event);
    }

    /**
     * Reports a game event about a player to the backend. Silently dropped when the bridge is off or the link is down,
     * so the game never waits for it.
     */
    public static void reportGameEvent(ServerPlayer player, GameEventKind kind) {
        Session session = activeSession;
        if (session == null || session.client() == null) {
            return;
        }
        session.client().trySend(new GameEvent(
                EventIds.newEventId(), Instant.now(), player.getUUID(), player.getPlainTextName(), kind));
    }

    /**
     * Sends what the informant got away with. Dropped silently when the bridge is off or the link is down, like the
     * game events.
     */
    public static void reportInformant(UUID player, String name, List<String> lines) {
        Session session = activeSession;
        if (session == null || session.client() == null) {
            return;
        }
        session.client().trySend(new InformantReportEvent(
                EventIds.newEventId(), Instant.now(), player, name, lines));
    }

    /**
     * Reports something he saw a player do, with how many: the kill is 1, the broken blocks are the count of a window.
     * Dropped silently when the bridge is off or the link is down, like the other game events.
     */
    public static void reportWitnessed(ServerPlayer player, GameEventKind kind, int count) {
        Session session = activeSession;
        if (session == null || session.client() == null) {
            return;
        }
        session.client().trySend(new GameEvent(
                EventIds.newEventId(), Instant.now(), player.getUUID(), player.getPlainTextName(), kind, null, count));
    }

    /**
     * Reports a debt event about a player by name and id, so it still goes out when the player is offline. Dropped
     * silently when the bridge is off or the link is down, like the other game events.
     */
    public static void reportDebtEvent(UUID player, String name, GameEventKind kind, DebtFacts debt) {
        Session session = activeSession;
        if (session == null || session.client() == null) {
            return;
        }
        session.client().trySend(new GameEvent(EventIds.newEventId(), Instant.now(), player, name, kind, debt));
    }

    /**
     * Runs on the server thread after the player saves new settings. The cached lines were written under the old
     * settings, so they go. The link gets the new values for the next hello, and settings_changed is sent when it is up.
     */
    public static void settingsChanged(NpcLanguage language, Profanity profanity) {
        Session session = activeSession;
        if (session == null) {
            return;
        }
        session.lines().clear();
        if (session.client() == null) {
            return;
        }
        session.client().setSettings(language.tag(), profanity.wire());
        session.client().trySend(new SettingsChangedEvent(
                EventIds.newEventId(), Instant.now(), language.tag(), profanity.wire()));
    }

    /**
     * Runs on the server thread after the operator erases his memory of this world. The cached lines were written from
     * that memory, so they go, and the backend is told to clear what it keeps. Nothing is waited for.
     */
    public static void memoryWiped() {
        Session session = activeSession;
        if (session == null) {
            return;
        }
        session.lines().clear();
        if (session.client() == null) {
            return;
        }
        session.client().trySend(new MemoryWipedEvent(EventIds.newEventId(), Instant.now()));
    }

    /** Tells the backend a nameless villager became a soldier, so it can invent a name. Nothing happens when it is off. */
    public static void reportSoldierRecruited(java.util.UUID soldier, Rank rank) {
        Session session = activeSession;
        if (session == null || session.client() == null) {
            return;
        }
        session.client().trySend(new SoldierRecruitedEvent(EventIds.newEventId(), Instant.now(), soldier, rank));
    }

    /** Dev: the model label the boss bar shows. Back to "no reply yet" when the bridge is off or restarted. */
    public static String aiLineText() {
        return field(Session::modelLine).map(ModelLine::text).orElse(ModelLabel.NO_REPLY_YET);
    }

    private static void start(MinecraftServer server) {
        BridgeConfig config;
        try {
            config = BridgeConfig.fromEnvironment(System.getenv());
        } catch (IllegalArgumentException invalid) {
            // Logged, not thrown: a bad bridge setting must never stop the server from starting.
            Machiavillager.LOGGER.error("Bridge off: invalid bridge settings ({})", invalid.getMessage());
            activeSession = Session.bridgeOff(new NpcLines(server, () -> false, event -> false));
            return;
        }
        // This world's own values, so the hello says which language and profanity this save uses.
        ServerSettings.Values settings = ServerSettings.current(server);
        BridgeClient started = new BridgeClient(
                config,
                modVersion(),
                worldId(server),
                settings.language().tag(),
                settings.profanity().wire(),                server,
                BridgeLifecycle::onMessage);
        // Fresh per start, so a restart shows "no reply yet" again until the next reply.
        ModelLine line = new ModelLine();
        // Built per start too, so a restart starts with no recorded nudges and the same limits.
        RelationshipNudger nudges = new RelationshipNudger(server);
        // Requests go out through the client; they are dropped unless the link is up.
        NpcLines lines = new NpcLines(server, () -> started.state() == BridgeState.CONNECTED, started::trySend);
        // Fresh per start, so a restart forgets the talks still waiting from the last run.
        MeetingScripts talks = new MeetingScripts();
        MeetingReplies slot = new MeetingReplies();
        ActionExecutor actions = new ActionExecutor(
                server, started, SpeechRules.unpromptedCooldown(System.getenv()), line, nudges, lines, talks, slot);
        // Read with the other bridge settings, so a restart picks up a changed variable.
        boolean requireName = ChatAddressing.requireName(System.getenv());
        NearChatCooldown nearCooldown = new NearChatCooldown(NearChatCooldown.cooldownTicks(System.getenv()));
        // The session is published whole and before the socket starts, so the first action finds everything.
        activeSession = new Session(lines, started, actions, requireName, nearCooldown, line, nudges, talks, slot);
        started.start();
    }

    private static void stop(MinecraftServer server) {
        Session ending = activeSession;
        activeSession = null;
        // A meeting window left open would answer in the next world; closing is idempotent.
        MeetingAnswers.close();
        if (ending != null && ending.client() != null) {
            ending.client().stop();
        }
    }

    // Game thread. Speak, relationship suggestions, delivered lines and queries are executed; any other message is only logged.
    private static void onMessage(BridgeMessage message) {
        ActionExecutor actions = executor();
        if (actions == null) {
            logReceived(message);
            return;
        }
        switch (message) {
            case SpeakAction speak -> actions.speak(speak);
            case SuggestRelationshipAction suggest -> actions.suggestRelationship(suggest);
            case DeliverOverheardVerdictAction verdict -> actions.deliverOverheardVerdict(verdict);
            case DeliverLinesAction deliver -> actions.deliverLines(deliver);
            case DeliverBlackBookAction book -> actions.deliverBlackBook(book);
            case DeliverDiaryAction diary -> actions.deliverDiary(diary);
            case DeliverGazetteAction gazette -> actions.deliverGazette(gazette);
            case NameSoldierAction name -> actions.nameSoldier(name);
            case DeliverMeetingAction meeting -> actions.deliverMeeting(meeting);
            case DeliverMeetingReplyAction reply -> actions.deliverMeetingReply(reply);
            case ComeToAction come -> actions.comeTo(come);
            case StopFollowingAction stop -> actions.stopFollowing(stop);
            case PlaySoundAction sound -> actions.playSound(sound);
            case TrackDebtAction debt -> actions.trackDebt(debt);
            case QueryAction query -> actions.query(query);
            default -> logReceived(message);
        }
    }

    private static void logReceived(BridgeMessage message) {
        Machiavillager.LOGGER.info("Bridge received {}", message.getClass().getSimpleName());
    }

    // Game thread, every server tick: advances the speech in progress.
    private static void tickActions(MinecraftServer server) {
        ActionExecutor actions = executor();
        if (actions != null) {
            actions.tick();
        }
    }

    // A private @m line is hidden from everyone else: the broadcast is cancelled, so it never interrupts him either.
    // This may run on a filter thread, so only the text is read here; the rest is posted to the server thread.
    // Also takes the player's line as the answer to a meeting's closing question, while the meeting asks for one.
    // The window is claimed here (atomic, first line only); the echo and the hand-off run on the server thread.
    private static boolean allowChat(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound bound) {
        if (!bound.chatType().is(ChatType.CHAT)) {
            return true;
        }
        Optional<String> body = PrivateChannel.body(message.signedContent());
        if (body.isPresent()) {
            sender.level().getServer().execute(() -> onPrivateChat(sender, body.get()));
            return false;
        }
        Optional<Consumer<String>> answer = MeetingAnswers.claim(sender.getUUID());
        if (answer.isEmpty()) {
            return true;
        }
        String text = message.signedContent();
        sender.level().getServer().execute(() -> onMeetingAnswer(sender, text, answer.get()));
        return false;
    }

    // Server thread. The answer is echoed to the sender only, so the rest of the server never sees it.
    private static void onMeetingAnswer(ServerPlayer sender, String text, Consumer<String> meeting) {
        NpcSpeech.echoPrivate(sender, ModEntities.MACHIAVILLAGER.getDescription(), text);
        meeting.accept(text);
    }

    // Server thread. The sender always sees the echo; the backend gets the line only while the bridge runs.
    private static void onPrivateChat(ServerPlayer sender, String text) {
        // "@m" alone has nothing to say, and the contract needs at least one character.
        if (text.isEmpty()) {
            return;
        }
        Component name = ModEntities.MACHIAVILLAGER.getDescription();
        NpcSpeech.echoPrivate(sender, name, text);
        BridgeClient running = current().orElse(null);
        if (running == null) {
            return;
        }
        Optional<PlayerChatEvent> event =
                PlayerChatReporter.build(
                        sender.level().getServer(), sender, text, Addressed.PRIVATE, cameRecently(sender));
        if (event.isEmpty()) {
            // shortcut: he is found only while his chunk is loaded; the chunk ticket in #57 keeps him loaded.
            NpcSpeech.notice(sender, Component.empty().append(name).append(" is out of reach right now."));
            return;
        }
        running.send(event.get());
        // Logged by id only: a private line is never written to the log.
        Machiavillager.LOGGER.info("player_chat sent event_id={} (private)", event.get().eventId());
    }

    // Normal chat only: commands such as /say and /me also fire this event, and they must never interrupt him.
    // The chat handler may finish on a filter thread, so the check is posted back to the server thread.
    private static void onChat(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound bound) {
        ActionExecutor actions = executor();
        if (actions == null || !bound.chatType().is(ChatType.CHAT)) {
            return;
        }
        String text = message.signedContent();
        sender.level().getServer().execute(() -> {
            actions.onPlayerChat(sender);
            reportChat(sender, text);
        });
    }

    // Server thread. A line goes to the backend if the bridge is running, he can hear it, and the addressing rule allows it.
    private static void reportChat(ServerPlayer sender, String text) {
        // One read, so the client, the cooldown and the addressing rule all come from the same session.
        Session session = activeSession;
        if (session == null || session.client() == null) {
            return;
        }
        Optional<Addressed> addressed = ChatAddressing.decide(text, session.requireName());
        if (addressed.isEmpty()) {
            return;
        }
        Addressed reason = addressed.get();
        // Built first, so a line he cannot hear never uses up the speaker's near cooldown.
        boolean justCame = cameRecently(sender);
        PlayerChatReporter.build(sender.level().getServer(), sender, text, reason, justCame).ifPresent(event -> {
            // Overheard lines wait out the per-player cooldown; a line that names him always passes.
            boolean limited = reason == Addressed.NEAR;
            if (limited && !session.nearCooldown().tryAcquire(sender.getUUID(), sender.level().getGameTime())) {
                // Logged without the text, so a quiet player's blocked lines still leave a trace.
                Machiavillager.LOGGER.info("player_chat skipped: near cooldown");
                return;
            }
            session.client().send(event);
            // Logged by id only: the chat text never reaches the log.
            Machiavillager.LOGGER.info("player_chat sent event_id={}", event.eventId());
        });
    }

    // Server thread. Only a player's death is reported; every other living entity is ignored.
    private static void onDeath(LivingEntity entity, DamageSource source) {
        if (entity instanceof ServerPlayer player) {
            reportGameEvent(player, GameEventKind.PLAYER_DIED);
            PlayerLedgers.count(player.level().getServer(), player.getUUID(), PlayerLedger::withPlayerDeath);
        }
    }

    // Server thread. Whether he went to this player within the come cooldown; false while the bridge is off.
    private static boolean cameRecently(ServerPlayer sender) {
        ActionExecutor actions = executor();
        return actions != null && actions.cameRecently(sender.getUUID());
    }

    private static ActionExecutor executor() {
        return field(Session::executor).orElse(null);
    }

    private static <T> Optional<T> field(Function<Session, T> read) {
        Session session = activeSession;
        return session == null ? Optional.empty() : Optional.ofNullable(read.apply(session));
    }

    // Level name and seed: two saves with the same name still differ by seed, and a reset world gets a new seed.
    private static String worldId(MinecraftServer server) {
        return WorldId.of(server.getWorldData().getLevelName(), server.overworld().getSeed());
    }

    private static String modVersion() {
        return FabricLoader.getInstance().getModContainer(Machiavillager.MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse(UNKNOWN_VERSION);
    }
}
