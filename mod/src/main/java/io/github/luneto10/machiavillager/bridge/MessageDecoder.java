package io.github.luneto10.machiavillager.bridge;

import io.github.luneto10.machiavillager.domain.faction.Faction;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import io.github.luneto10.machiavillager.bridge.MessageCodec.DecodeException;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.behavior.ComeAnswer;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.bridge.ActionStatus;
import io.github.luneto10.machiavillager.domain.bridge.Addressed;
import io.github.luneto10.machiavillager.domain.bridge.BookEntry;
import io.github.luneto10.machiavillager.domain.bridge.BridgeError;
import io.github.luneto10.machiavillager.domain.bridge.BridgeMessage;
import io.github.luneto10.machiavillager.domain.bridge.ComeToAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverBlackBookAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverDiaryAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverGazetteAction;
import io.github.luneto10.machiavillager.domain.bridge.DiaryEntry;
import io.github.luneto10.machiavillager.domain.bridge.GazetteSection;
import io.github.luneto10.machiavillager.domain.bridge.InformantReportEvent;
import io.github.luneto10.machiavillager.domain.bridge.MemoryWipedEvent;
import io.github.luneto10.machiavillager.domain.bridge.NameSoldierAction;
import io.github.luneto10.machiavillager.domain.bridge.SoldierRecruitedEvent;
import io.github.luneto10.machiavillager.domain.army.Rank;
import io.github.luneto10.machiavillager.domain.bridge.DeliverLinesAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingReplyAction;
import io.github.luneto10.machiavillager.domain.bridge.DevModelEvent;
import io.github.luneto10.machiavillager.domain.bridge.DevModelOp;
import io.github.luneto10.machiavillager.domain.bridge.GameEvent;
import io.github.luneto10.machiavillager.domain.bridge.SettingsChangedEvent;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.bridge.LedgerFacts;
import io.github.luneto10.machiavillager.domain.bridge.Hello;
import io.github.luneto10.machiavillager.domain.bridge.LinesNeededEvent;

import io.github.luneto10.machiavillager.domain.bridge.MeetingNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingReplyEvent;
import io.github.luneto10.machiavillager.domain.bridge.NpcSnapshot;
import io.github.luneto10.machiavillager.domain.bridge.PlaySoundAction;
import io.github.luneto10.machiavillager.domain.bridge.TrackDebtAction;
import io.github.luneto10.machiavillager.domain.debt.RequestAsk;
import io.github.luneto10.machiavillager.domain.debt.RequestNews;
import io.github.luneto10.machiavillager.domain.debt.RequestOutcome;
import io.github.luneto10.machiavillager.domain.debt.DebtOwed;
import io.github.luneto10.machiavillager.domain.bridge.PlayerChatEvent;
import io.github.luneto10.machiavillager.domain.bridge.QueryAction;
import io.github.luneto10.machiavillager.domain.bridge.SpeakAction;
import io.github.luneto10.machiavillager.domain.bridge.StopFollowingAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverOverheardVerdictAction;
import io.github.luneto10.machiavillager.domain.bridge.SuggestRelationshipAction;
import io.github.luneto10.machiavillager.domain.bridge.Welcome;
import io.github.luneto10.machiavillager.domain.lines.LineKind;
import io.github.luneto10.machiavillager.domain.meeting.MeetingAnswer;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormat;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.perception.QueryKind;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import java.lang.reflect.Type;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Maps a schema-valid wire object onto the domain records. Only validated messages reach it, so every required field
 * is present and well typed; a value the schema cannot judge (a record rule, a uuid, a timestamp) throws, and
 * {@link MessageCodec#decode} turns that into a {@link DecodeException}.
 */
final class MessageDecoder {
    private static final String REQUEST_ID = "request_id";
    private static final String REASON = "reason";
    private static final String CONVERSATION_ID = "conversation_id";
    private static final String IN_REPLY_TO = "in_reply_to";
    private static final String TIMEOUT_MS = "timeout_ms";
    private static final String LINES = "lines";
    private static final String MEETING_ID = "meeting_id";
    private static final String PLAYER_NAME = "player_name";
    private static final String PHASE = "phase";
    private static final String MOOD = "mood";
    private static final String BAND = "band";
    private static final String SITUATION = "situation";

    // Gson reads the string lists: the schema has already checked every entry is a string.
    private static final Gson GSON = new Gson();
    private static final Type STRING_LIST = new TypeToken<List<String>>() {}.getType();

    // The facts both meeting events carry, read once for the two of them.
    private record MeetingFacts(
            String meetingId, String playerName, Phase phase, Mood mood, int affinity, int independence, Stance stance) {}

    private MessageDecoder() {}

    static BridgeMessage decode(JsonObject object) {
        return switch (string(object, "type")) {
            case "hello" -> new Hello(
                    string(object, "mod_version"),
                    optionalString(object, "world").orElse(null),
                    optionalString(object, "language").orElse(null),
                    optionalString(object, "profanity").orElse(null));
            case "welcome" -> new Welcome(object.has("models") ? stringList(object.get("models")) : List.of());
            case "action" -> actionMessage(object);
            case "action_status" -> actionStatus(object);
            case "event" -> event(object);
            case "error" -> error(object);
            default -> throw new DecodeException("unknown message type");
        };
    }

    private static BridgeMessage actionMessage(JsonObject object) {
        return switch (string(object, "action")) {
            case "speak" -> speakAction(object);
            case "suggest_relationship" -> suggestRelationship(object);
            case "deliver_overheard_verdict" -> overheardVerdict(object);
            case "deliver_lines" -> deliverLines(object);
            case "deliver_black_book" -> deliverBlackBook(object);
            case "deliver_diary" -> deliverDiary(object);
            case "deliver_gazette" -> deliverGazette(object);
            case "name_soldier" -> nameSoldier(object);
            case "track_debt" -> trackDebt(object);
            case "deliver_meeting" -> deliverMeeting(object);
            // The one line he says after the player's answer, which replaces the closing line.
            case "deliver_meeting_reply" -> deliverMeetingReply(object);
            case "come_to" -> comeTo(object);
            case "stop_following" -> stopFollowing(object);
            case "play_sound" -> playSound(object);
            case "query" -> query(object);
            default -> throw new DecodeException("unknown action");
        };
    }

    // The header every action shares: its id, its args object and its timeout.
    private static String requestId(JsonObject object) {
        return string(object, REQUEST_ID);
    }

    private static JsonObject args(JsonObject object) {
        return object.getAsJsonObject("args");
    }

    private static int timeoutMs(JsonObject object) {
        return object.get(TIMEOUT_MS).getAsInt();
    }

    private static SuggestRelationshipAction suggestRelationship(JsonObject object) {
        JsonObject args = args(object);
        return new SuggestRelationshipAction(
                requestId(object),
                uuid(args, "player"),
                args.get("affinity_delta").getAsInt(),
                string(args, REASON),
                timeoutMs(object),
                optionalString(object, IN_REPLY_TO));
    }

    private static ComeToAction comeTo(JsonObject object) {
        return new ComeToAction(requestId(object), uuid(args(object), "player"), timeoutMs(object));
    }

    private static StopFollowingAction stopFollowing(JsonObject object) {
        return new StopFollowingAction(requestId(object), uuid(args(object), "player"), timeoutMs(object));
    }

    // The name stays a string: an unknown sound is refused by the executor, not thrown away here.
    private static PlaySoundAction playSound(JsonObject object) {
        return new PlaySoundAction(requestId(object), string(args(object), "sound"), timeoutMs(object));
    }

    // The schema holds the kinds and the item count; an absent arg stays null, which the item allows.
    private static QueryAction query(JsonObject object) {
        List<QueryItem> items = new ArrayList<>();
        args(object).getAsJsonArray("queries").forEach(item -> items.add(queryItem(item.getAsJsonObject())));
        return new QueryAction(requestId(object), items, timeoutMs(object));
    }

    private static QueryItem queryItem(JsonObject item) {
        return new QueryItem(wire(QueryKind.class, string(item, "kind")), optionalString(item, "arg").orElse(null));
    }

    // The schema holds the spellings, so kind, phase and mood always name a constant.
    private static DeliverLinesAction deliverLines(JsonObject object) {
        JsonObject args = args(object);
        return new DeliverLinesAction(
                requestId(object),
                wire(LineKind.class, string(args, "kind")),
                wire(Phase.class, string(args, PHASE)),
                wire(Mood.class, string(args, MOOD)),
                optionalString(args, BAND).orElse(null),
                optionalString(args, SITUATION).orElse(null),
                stringList(args.get(LINES)),
                timeoutMs(object));
    }

    // The whole book: every note he keeps is replaced. The schema bounds the count, the name and the text.
    private static DeliverBlackBookAction deliverBlackBook(JsonObject object) {
        List<BookEntry> entries = new ArrayList<>();
        args(object).getAsJsonArray("entries").forEach(entry -> entries.add(bookEntry(entry.getAsJsonObject())));
        // Optional: a backend that sends no goals leaves the last page out.
        JsonObject args = args(object);
        List<String> pending = args.has("pending") ? stringList(args.get("pending")) : List.of();
        return new DeliverBlackBookAction(requestId(object), entries, pending, timeoutMs(object));
    }

    private static NameSoldierAction nameSoldier(JsonObject object) {
        JsonObject args = args(object);
        return new NameSoldierAction(requestId(object), uuid(args, "soldier_uuid"), string(args, "name"), timeoutMs(object));
    }

    // The whole diary: every entry is replaced. The schema bounds the count, the day and the text.
    private static DeliverDiaryAction deliverDiary(JsonObject object) {
        List<DiaryEntry> entries = new ArrayList<>();
        args(object).getAsJsonArray("entries").forEach(entry -> entries.add(diaryEntry(entry.getAsJsonObject())));
        return new DeliverDiaryAction(requestId(object), entries, timeoutMs(object));
    }

    private static DiaryEntry diaryEntry(JsonObject entry) {
        return new DiaryEntry(entry.get("day").getAsInt(), string(entry, "text"));
    }

    // One whole edition. The schema bounds the sections and limits the kinds to the known ones.
    private static DeliverGazetteAction deliverGazette(JsonObject object) {
        JsonObject args = args(object);
        List<GazetteSection> sections = new ArrayList<>();
        args.getAsJsonArray("sections").forEach(element -> {
            JsonObject section = element.getAsJsonObject();
            GazetteSection.Kind kind = Wire.parse(GazetteSection.Kind.class, string(section, "kind"))
                    .orElseThrow(() -> new DecodeException("unknown gazette section"));
            sections.add(new GazetteSection(kind, string(section, "text")));
        });
        return new DeliverGazetteAction(
                requestId(object), args.get("day").getAsInt(), args.get("edition").getAsInt(), sections, timeoutMs(object));
    }

    // The schema holds the id, the item list and the ranges, so the numbers are read as they are sent.
    private static TrackDebtAction trackDebt(JsonObject object) {
        JsonObject args = args(object);
        return new TrackDebtAction(
                requestId(object),
                args.get("goal_id").getAsInt(),
                string(args, PLAYER_NAME),
                string(args, "item"),
                args.get("amount").getAsInt(),
                args.get("days").getAsInt(),
                timeoutMs(object));
    }

    private static BookEntry bookEntry(JsonObject entry) {
        return new BookEntry(string(entry, PLAYER_NAME), string(entry, "text"));
    }

    // The meeting id and the lines; the lines keep the order of the topics they answer.
    private static DeliverMeetingAction deliverMeeting(JsonObject object) {
        JsonObject args = args(object);
        return new DeliverMeetingAction(
                requestId(object), string(args, MEETING_ID), stringList(args.get(LINES)), timeoutMs(object));
    }

    private static DeliverMeetingReplyAction deliverMeetingReply(JsonObject object) {
        JsonObject args = args(object);
        return new DeliverMeetingReplyAction(
                requestId(object),
                string(args, MEETING_ID),
                wire(MeetingAnswer.class, string(args, "answer")),
                string(args, "line"),
                args.has("end") && args.get("end").getAsBoolean(),
                timeoutMs(object));
    }

    private static DeliverOverheardVerdictAction overheardVerdict(JsonObject object) {
        JsonObject args = args(object);
        return new DeliverOverheardVerdictAction(
                requestId(object),
                uuid(args, "player"),
                wire(MeetingAnswer.class, string(args, "verdict")),
                timeoutMs(object));
    }

    private static SpeakAction speakAction(JsonObject object) {
        JsonObject args = args(object);
        return new SpeakAction(
                requestId(object),
                stringList(args.get(LINES)),
                timeoutMs(object),
                optionalString(object, CONVERSATION_ID),
                optionalUuid(args, "to"),
                optionalString(object, IN_REPLY_TO),
                optionalString(object, "model"),
                optionalInt(object, "latency_ms"));
    }

    private static ActionStatus actionStatus(JsonObject object) {
        String requestId = requestId(object);
        return switch (string(object, "status")) {
            case "accepted" -> new ActionStatus.Accepted(requestId);
            case "running" -> new ActionStatus.Running(requestId);
            case "succeeded" -> new ActionStatus.Succeeded(
                    requestId, object.has("facts") ? stringList(object.get("facts")) : List.of());
            case "failed" -> new ActionStatus.Failed(requestId, string(object, REASON));
            case "rejected" -> new ActionStatus.Rejected(requestId, string(object, REASON));
            case "interrupted" -> new ActionStatus.Interrupted(
                    requestId, object.get("spoken").getAsInt(), object.get("of").getAsInt());
            default -> throw new DecodeException("unknown action status");
        };
    }

    private static BridgeMessage event(JsonObject object) {
        return switch (string(object, "event")) {
            case "dev_model" -> devModel(object);
            case "lines_needed" -> linesNeeded(object);
            case "meeting_needed" -> meetingNeeded(object);
                        case "meeting_reply" -> meetingReply(object);
            case "game_event" -> gameEvent(object);
            case "settings_changed" -> settingsChanged(object);
            case "memory_wiped" -> memoryWiped(object);
            case "soldier_recruited" -> soldierRecruited(object);
            case "informant_report" -> informantReport(object);

            default -> playerChat(object);
        };
    }

    // The header every event shares: its id, its time and its data object.
    private static String eventId(JsonObject object) {
        return string(object, "event_id");
    }

    private static Instant occurredAt(JsonObject object) {
        return OffsetDateTime.parse(string(object, "occurred_at")).toInstant();
    }

    private static JsonObject data(JsonObject object) {
        return object.getAsJsonObject("data");
    }

    // The mod writes this event; decoding it keeps the contract examples round-tripping.
    private static GameEvent gameEvent(JsonObject object) {
        JsonObject data = data(object);
        return new GameEvent(
                eventId(object),
                occurredAt(object),
                uuid(data, "player_uuid"),
                string(data, PLAYER_NAME),
                wire(GameEventKind.class, string(data, "kind")),
                null,
                data.has("count") ? data.get("count").getAsInt() : null);
    }

    // The mod writes this event; decoding it keeps the contract examples round-tripping.
    // The mod writes this event with no data; decoding it keeps the contract examples round-tripping.
    // The mod writes this event; decoding it keeps the contract examples round-tripping.
    private static SoldierRecruitedEvent soldierRecruited(JsonObject object) {
        JsonObject data = data(object);
        Rank rank = Rank.fromId(string(data, "rank")).orElseThrow(() -> new DecodeException("unknown rank"));
        return new SoldierRecruitedEvent(eventId(object), occurredAt(object), uuid(data, "soldier_uuid"), rank);
    }

    // The mod writes this event; decoding it keeps the contract examples round-tripping.
    private static InformantReportEvent informantReport(JsonObject object) {
        JsonObject data = data(object);
        return new InformantReportEvent(
                eventId(object),
                occurredAt(object),
                uuid(data, "player_uuid"),
                string(data, PLAYER_NAME),
                stringList(data.get("lines")));
    }

    private static MemoryWipedEvent memoryWiped(JsonObject object) {
        return new MemoryWipedEvent(eventId(object), occurredAt(object));
    }

    private static SettingsChangedEvent settingsChanged(JsonObject object) {
        JsonObject data = data(object);
        return new SettingsChangedEvent(
                eventId(object), occurredAt(object), string(data, "language"), string(data, "profanity"));
    }

    // The mod writes this event; decoding it keeps the contract examples round-tripping.
    private static LinesNeededEvent linesNeeded(JsonObject object) {        JsonObject data = data(object);
        return new LinesNeededEvent(
                eventId(object),
                occurredAt(object),
                wire(LineKind.class, string(data, "kind")),
                wire(Phase.class, string(data, PHASE)),
                wire(Mood.class, string(data, MOOD)),
                optionalString(data, BAND).orElse(null),
                optionalString(data, SITUATION).orElse(null));
    }

    // The meeting_needed event is the mod's own; decoding it keeps the contract examples round-tripping.
    private static MeetingNeededEvent meetingNeeded(JsonObject object) {
        JsonObject data = data(object);
        MeetingFacts facts = meetingFacts(data);
        return new MeetingNeededEvent(
                eventId(object),
                occurredAt(object),
                facts.meetingId(),
                facts.playerName(),
                facts.phase(),
                facts.mood(),
                facts.affinity(),
                facts.independence(),
                facts.stance(),
                topics(data.get("topics")),
                optionalVillage(data),
                optionalScheme(data),
                optionalString(data, "gossip_about").orElse(null),
                optionalDebt(data),
                optionalRequest(data),
                optionalLastRequest(data),
                ledgerFacts(data),
                optionalString(data, "side").flatMap(Faction::fromId).orElse(null),
                optionalString(data, "ruler").orElse(null),
                data.has("traitor") && data.get("traitor").getAsBoolean(),
                optionalString(data, "format").flatMap(name -> Wire.parse(MeetingFormat.class, name))
                        .orElse(MeetingFormat.BALANCE),
                optionalString(data, "player_uuid").orElse(null));
    }

    // The new request the talk asks for: absent unless the topics name it.
    private static RequestAsk optionalRequest(JsonObject data) {
        if (!data.has("request")) {
            return null;
        }
        JsonObject request = data.getAsJsonObject("request");
        return new RequestAsk(string(request, "item"), request.get("amount").getAsInt());
    }

    // The news of the player's last request: absent unless one ended since the last meeting.
    private static RequestNews optionalLastRequest(JsonObject data) {
        if (!data.has("last_request")) {
            return null;
        }
        JsonObject last = data.getAsJsonObject("last_request");
        return new RequestNews(
                string(last, "item"), wire(RequestOutcome.class, string(last, "outcome")));
    }

    // The debt the talk charges: absent unless the topics name it, and then both numbers are on the wire.
    private static DebtOwed optionalDebt(JsonObject data) {
        if (!data.has("debt")) {
            return null;
        }
        JsonObject debt = data.getAsJsonObject("debt");
        return new DebtOwed(
                string(debt, "item"), debt.get("owed").getAsInt(), debt.get("paid").getAsInt());
    }

    // The mod writes this event; decoding it keeps the contract examples round-tripping.
    private static MeetingReplyEvent meetingReply(JsonObject object) {
        JsonObject data = data(object);
        MeetingFacts facts = meetingFacts(data);
        return new MeetingReplyEvent(
                eventId(object),
                occurredAt(object),
                facts.meetingId(),
                facts.playerName(),
                facts.phase(),
                facts.mood(),
                facts.affinity(),
                facts.independence(),
                facts.stance(),
                string(data, "text"),
                stringList(data.get("talk")),
                optionalScheme(data),
                data.has("open") && data.get("open").getAsBoolean(),
                optionalString(data, "player_uuid").orElse(null));
    }

    private static MeetingFacts meetingFacts(JsonObject data) {
        return new MeetingFacts(
                string(data, MEETING_ID),
                string(data, PLAYER_NAME),
                wire(Phase.class, string(data, PHASE)),
                wire(Mood.class, string(data, MOOD)),
                data.get("affinity").getAsInt(),
                data.get("independence").getAsInt(),
                wire(Stance.class, string(data, "stance")));
    }

    // The schema holds the spellings, so every entry names a topic.
    private static List<Topic> topics(JsonElement array) {
        return stringList(array).stream().map(name -> wire(Topic.class, name)).toList();
    }

    // Absent means no village; the record checks that it is present exactly when the topics name it.
    private static Plan.Target optionalVillage(JsonObject data) {
        if (!data.has("village")) {
            return null;
        }
        JsonObject village = data.getAsJsonObject("village");
        return new Plan.Target(village.get("x").getAsInt(), village.get("z").getAsInt());
    }

    // Absent means no scheme: the key is only sent once his plan exists, so it is never null on the wire.
    private static Scheme optionalScheme(JsonObject data) {
        return data.has("scheme") ? wire(Scheme.class, string(data, "scheme")) : null;
    }

    private static DevModelEvent devModel(JsonObject object) {
        JsonObject data = data(object);
        return new DevModelEvent(
                eventId(object),
                occurredAt(object),
                wire(DevModelOp.class, string(data, "op")),
                optionalString(data, "model"));
    }

    private static PlayerChatEvent playerChat(JsonObject object) {
        JsonObject data = data(object);
        return new PlayerChatEvent(
                eventId(object),
                occurredAt(object),
                uuid(data, "player_uuid"),
                string(data, PLAYER_NAME),
                string(data, "text"),
                wire(Addressed.class, string(data, "addressed")),
                optionalString(object, CONVERSATION_ID),
                optionalNpc(data),
                // Optional: a player_chat without a stance omits the key; the schema refuses an explicit null.
                data.has("stance") ? Optional.of(wire(Stance.class, string(data, "stance"))) : Optional.empty(),
                Optional.ofNullable(optionalScheme(data)),
                // Optional, like the stance it counts from: absent when he never answered clearly.
                data.has("stance_minutes_ago")
                        ? Optional.of(data.get("stance_minutes_ago").getAsInt())
                        : Optional.empty(),
                Optional.ofNullable(ledgerFacts(data)));
    }

    // The ledger of the player: absent unless he has one, so null then.
    private static LedgerFacts ledgerFacts(JsonObject data) {
        if (!data.has("ledger")) {
            return null;
        }
        JsonObject ledger = data.getAsJsonObject("ledger");
        return new LedgerFacts(
                ledger.get("killed_him").getAsInt(),
                ledger.get("gifts").getAsInt(),
                ledger.get("requests_delivered").getAsInt(),
                ledger.get("requests_failed").getAsInt(),
                ledger.get("player_deaths").getAsInt(),
                ledger.get("days_since_first_met").getAsInt(),
                ledger.get("days_since_last_seen").getAsInt());
    }

    // Optional: a player_chat without his state still decodes, with no npc.
    private static Optional<NpcSnapshot> optionalNpc(JsonObject data) {
        if (!data.has("npc")) {
            return Optional.empty();
        }
        JsonObject npc = data.getAsJsonObject("npc");
        // Nearby names are optional in the schema; an absent list means nobody is near him.
        List<String> nearby = npc.has("nearby_players") ? stringList(npc.get("nearby_players")) : List.of();
        return Optional.of(new NpcSnapshot(
                wire(Phase.class, string(npc, PHASE)),
                wire(Mood.class, string(npc, MOOD)),
                npc.get("affinity").getAsInt(),
                npc.get("independence").getAsInt(),
                nearby,
                string(npc, "dimension"),
                npc.get("x").getAsInt(),
                npc.get("y").getAsInt(),
                npc.get("z").getAsInt(),
                wire(ComeAnswer.class, string(npc, "if_asked_to_come")),
                npc.has("insults_opt_out") && npc.get("insults_opt_out").getAsBoolean(),
                npc.has("day") ? OptionalInt.of(npc.get("day").getAsInt()) : OptionalInt.empty()));
    }

    private static BridgeError error(JsonObject object) {
        return new BridgeError(wire(BridgeError.Code.class, string(object, "code")), string(object, "detail"));
    }

    // The schema holds the spellings, so every name maps to a constant; a name it missed is a decode error.
    private static <E extends Enum<E>> E wire(Class<E> type, String name) {
        return Wire.parse(type, name)
                .orElseThrow(() -> new DecodeException("unknown " + type.getSimpleName() + " value"));
    }

    private static String string(JsonObject object, String key) {
        return object.get(key).getAsString();
    }

    // Absent means empty. The schema already refuses an explicit null, so presence is the only check.
    private static Optional<String> optionalString(JsonObject object, String key) {
        return object.has(key) ? Optional.of(string(object, key)) : Optional.empty();
    }

    private static OptionalInt optionalInt(JsonObject object, String key) {
        return object.has(key) ? OptionalInt.of(object.get(key).getAsInt()) : OptionalInt.empty();
    }

    private static Optional<UUID> optionalUuid(JsonObject object, String key) {
        return object.has(key) ? Optional.of(uuid(object, key)) : Optional.empty();
    }

    private static UUID uuid(JsonObject object, String key) {
        return UUID.fromString(string(object, key));
    }

    private static List<String> stringList(JsonElement array) {
        return GSON.fromJson(array, STRING_LIST);
    }
}
