package io.github.luneto10.machiavillager.bridge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.bridge.ActionStatus;
import io.github.luneto10.machiavillager.domain.bridge.BridgeError;
import io.github.luneto10.machiavillager.domain.bridge.BridgeMessage;
import io.github.luneto10.machiavillager.domain.bridge.ComeToAction;
import io.github.luneto10.machiavillager.domain.bridge.BookEntry;
import io.github.luneto10.machiavillager.domain.bridge.DeliverBlackBookAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverDiaryAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverGazetteAction;
import io.github.luneto10.machiavillager.domain.bridge.DiaryEntry;
import io.github.luneto10.machiavillager.domain.bridge.GazetteSection;
import io.github.luneto10.machiavillager.domain.bridge.InformantReportEvent;
import io.github.luneto10.machiavillager.domain.bridge.MemoryWipedEvent;
import io.github.luneto10.machiavillager.domain.bridge.NameSoldierAction;
import io.github.luneto10.machiavillager.domain.bridge.SoldierRecruitedEvent;
import io.github.luneto10.machiavillager.domain.bridge.DeliverLinesAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverMeetingReplyAction;
import io.github.luneto10.machiavillager.domain.bridge.DevModelEvent;
import io.github.luneto10.machiavillager.domain.bridge.GameEvent;

import io.github.luneto10.machiavillager.domain.bridge.Hello;
import io.github.luneto10.machiavillager.domain.bridge.SettingsChangedEvent;
import io.github.luneto10.machiavillager.domain.bridge.LinesNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingReplyEvent;
import io.github.luneto10.machiavillager.domain.bridge.NpcSnapshot;
import io.github.luneto10.machiavillager.domain.bridge.PlaySoundAction;
import io.github.luneto10.machiavillager.domain.bridge.TrackDebtAction;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.bridge.LedgerFacts;
import io.github.luneto10.machiavillager.domain.bridge.PlayerChatEvent;
import io.github.luneto10.machiavillager.domain.bridge.ProtocolRules;
import io.github.luneto10.machiavillager.domain.bridge.QueryAction;
import io.github.luneto10.machiavillager.domain.bridge.SpeakAction;
import io.github.luneto10.machiavillager.domain.bridge.StopFollowingAction;
import io.github.luneto10.machiavillager.domain.bridge.DeliverOverheardVerdictAction;
import io.github.luneto10.machiavillager.domain.bridge.SuggestRelationshipAction;
import io.github.luneto10.machiavillager.domain.bridge.Welcome;
import io.github.luneto10.machiavillager.domain.perception.QueryItem;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormat;
import java.lang.reflect.Type;
import java.time.Instant;
import java.util.List;

/**
 * Writes the domain records as the JSON shapes the schema accepts. Always writes v and type; omits optional fields
 * that are absent, never writes null. Key order is part of the wire format, so each writer adds keys in the order the
 * contract examples show.
 */
final class MessageEncoder {
    private static final String REQUEST_ID = "request_id";
    private static final String CONVERSATION_ID = "conversation_id";
    private static final String IN_REPLY_TO = "in_reply_to";
    private static final String PROTOCOL = "protocol";
    private static final String REASON = "reason";
    private static final String LINES = "lines";
    private static final String MEETING_ID = "meeting_id";
    private static final String PLAYER_NAME = "player_name";
    private static final String PHASE = "phase";
    private static final String MOOD = "mood";
    private static final String SCHEME = "scheme";
    private static final String BAND = "band";
    private static final String SITUATION = "situation";

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Type STRING_LIST = new TypeToken<List<String>>() {}.getType();

    private MessageEncoder() {}

    static String encode(BridgeMessage message) {
        return GSON.toJson(toJson(message));
    }

    private static JsonObject toJson(BridgeMessage message) {
        return switch (message) {
            case Hello hello -> helloJson(hello);
            case Welcome welcome -> welcomeJson(welcome);
            case SpeakAction speak -> speakJson(speak);
            case SuggestRelationshipAction suggest -> suggestRelationshipJson(suggest);
            case DeliverOverheardVerdictAction verdict -> overheardVerdictJson(verdict);
            case DeliverLinesAction deliver -> deliverLinesJson(deliver);
            case DeliverBlackBookAction deliver -> deliverBlackBookJson(deliver);
            case DeliverDiaryAction deliver -> deliverDiaryJson(deliver);
            case DeliverGazetteAction deliver -> deliverGazetteJson(deliver);
            case NameSoldierAction name -> nameSoldierJson(name);
            case ComeToAction come -> comeToJson(come);
            case StopFollowingAction stop -> stopFollowingJson(stop);
            case PlaySoundAction sound -> playSoundJson(sound);
            case TrackDebtAction debt -> trackDebtJson(debt);
            case QueryAction query -> queryJson(query);
            case ActionStatus status -> statusJson(status);
            case PlayerChatEvent event -> playerChatJson(event);
            case DevModelEvent event -> devModelJson(event);
            case LinesNeededEvent event -> linesNeededJson(event);
            case MeetingNeededEvent event -> meetingNeededJson(event);
                        case MeetingReplyEvent event -> meetingReplyJson(event);
            case GameEvent event -> gameEventJson(event);
            case SettingsChangedEvent event -> settingsChangedJson(event);
            case MemoryWipedEvent event -> memoryWipedJson(event);
            case SoldierRecruitedEvent event -> soldierRecruitedJson(event);
            case InformantReportEvent event -> informantReportJson(event);

            case DeliverMeetingAction deliver -> deliverMeetingJson(deliver);
            case DeliverMeetingReplyAction deliver -> deliverMeetingReplyJson(deliver);
            case BridgeError error -> errorJson(error);
        };
    }

    private static JsonObject helloJson(Hello hello) {
        JsonObject json = envelope("hello");
        json.addProperty("mod_version", hello.modVersion());
        json.addProperty(PROTOCOL, ProtocolRules.PROTOCOL_VERSION);
        // Left out when unknown, so the backend keeps no per-world memory for this link.
        if (hello.world() != null) {
            json.addProperty("world", hello.world());
        }
        addIfPresent(json, "language", hello.language());
        addIfPresent(json, "profanity", hello.profanity());
        return json;
    }

    // The models key is written only when there are models, so a welcome without them keeps its old shape.
    private static JsonObject welcomeJson(Welcome welcome) {
        JsonObject json = envelope("welcome");
        json.addProperty(PROTOCOL, ProtocolRules.PROTOCOL_VERSION);
        if (!welcome.models().isEmpty()) {
            json.add("models", stringList(welcome.models()));
        }
        return json;
    }

    private static JsonObject speakJson(SpeakAction speak) {
        JsonObject args = new JsonObject();
        args.add(LINES, stringList(speak.lines()));
        // Private speech carries its recipient; normal speech omits the key entirely, never writes null.
        speak.to().ifPresent(player -> args.addProperty("to", player.toString()));
        JsonObject json = actionEnvelope("speak", speak.requestId(), args, speak.timeoutMs());
        speak.conversationId().ifPresent(id -> json.addProperty(CONVERSATION_ID, id));
        // Only a reply names the event it answers; an unprompted speech omits the key.
        speak.inReplyTo().ifPresent(id -> json.addProperty(IN_REPLY_TO, id));
        // Dev-only fields: the model that wrote the lines and its latency. Absent ones are left out, never null.
        speak.model().ifPresent(name -> json.addProperty("model", name));
        speak.latencyMs().ifPresent(ms -> json.addProperty("latency_ms", ms));
        return json;
    }

    // The suggestion carries the player and the signed delta; the reason is text the backend wrote, sent as is.
    private static JsonObject suggestRelationshipJson(SuggestRelationshipAction suggest) {
        JsonObject args = new JsonObject();
        args.addProperty("player", suggest.player().toString());
        args.addProperty("affinity_delta", suggest.affinityDelta());
        args.addProperty(REASON, suggest.reason());
        JsonObject json = actionEnvelope("suggest_relationship", suggest.requestId(), args, suggest.timeoutMs());
        // Only a suggestion that answers a chat line names it; an unprompted one omits the key.
        suggest.inReplyTo().ifPresent(id -> json.addProperty(IN_REPLY_TO, id));
        return json;
    }

    private static JsonObject deliverLinesJson(DeliverLinesAction deliver) {
        JsonObject args = new JsonObject();
        args.addProperty("kind", Wire.name(deliver.kind()));
        args.addProperty(PHASE, Wire.name(deliver.phase()));
        args.addProperty(MOOD, Wire.name(deliver.mood()));
        // The band goes out only for the kinds that carry one; a null band is left out, never written.
        addIfPresent(args, BAND, deliver.band());
        addIfPresent(args, SITUATION, deliver.situation());
        args.add(LINES, stringList(deliver.lines()));
        return actionEnvelope("deliver_lines", deliver.requestId(), args, deliver.timeoutMs());
    }

    // The whole book as the schema writes it: each note has its name first, then its text.
    private static JsonObject deliverBlackBookJson(DeliverBlackBookAction deliver) {
        JsonArray entries = new JsonArray();
        for (BookEntry entry : deliver.entries()) {
            JsonObject json = new JsonObject();
            json.addProperty(PLAYER_NAME, entry.playerName());
            json.addProperty("text", entry.text());
            entries.add(json);
        }
        JsonObject args = new JsonObject();
        args.add("entries", entries);
        args.add("pending", stringList(deliver.pending()));
        return actionEnvelope("deliver_black_book", deliver.requestId(), args, deliver.timeoutMs());
    }

    private static JsonObject nameSoldierJson(NameSoldierAction name) {
        JsonObject args = new JsonObject();
        args.addProperty("soldier_uuid", name.soldier().toString());
        args.addProperty("name", name.name());
        return actionEnvelope("name_soldier", name.requestId(), args, name.timeoutMs());
    }

    // The informant_report event: the overheard player and the lines, under data like the other events.
    private static JsonObject informantReportJson(InformantReportEvent event) {
        JsonArray lines = new JsonArray();
        event.lines().forEach(lines::add);
        JsonObject data = new JsonObject();
        data.addProperty("player_uuid", event.playerUuid().toString());
        data.addProperty(PLAYER_NAME, event.playerName());
        data.add("lines", lines);
        return eventEnvelope("informant_report", event.eventId(), event.occurredAt(), data);
    }

    // The soldier_recruited event: who was recruited and the rank, which the backend names a soldier from.
    private static JsonObject soldierRecruitedJson(SoldierRecruitedEvent event) {
        JsonObject data = new JsonObject();
        data.addProperty("soldier_uuid", event.soldier().toString());
        data.addProperty("rank", event.rank().id());
        return eventEnvelope("soldier_recruited", event.eventId(), event.occurredAt(), data);
    }

    // The whole diary as the schema writes it: each entry has its day first, then its text.
    private static JsonObject deliverDiaryJson(DeliverDiaryAction deliver) {
        JsonArray entries = new JsonArray();
        for (DiaryEntry entry : deliver.entries()) {
            JsonObject json = new JsonObject();
            json.addProperty("day", entry.day());
            json.addProperty("text", entry.text());
            entries.add(json);
        }
        JsonObject args = new JsonObject();
        args.add("entries", entries);
        return actionEnvelope("deliver_diary", deliver.requestId(), args, deliver.timeoutMs());
    }

    private static JsonObject deliverGazetteJson(DeliverGazetteAction deliver) {
        JsonArray sections = new JsonArray();
        for (GazetteSection section : deliver.sections()) {
            JsonObject json = new JsonObject();
            json.addProperty("kind", Wire.name(section.kind()));
            json.addProperty("text", section.text());
            sections.add(json);
        }
        JsonObject args = new JsonObject();
        args.addProperty("day", deliver.day());
        args.addProperty("edition", deliver.edition());
        args.add("sections", sections);
        return actionEnvelope("deliver_gazette", deliver.requestId(), args, deliver.timeoutMs());
    }

    private static JsonObject comeToJson(ComeToAction come) {
        JsonObject args = new JsonObject();
        args.addProperty("player", come.player().toString());
        return actionEnvelope("come_to", come.requestId(), args, come.timeoutMs());
    }

    private static JsonObject stopFollowingJson(StopFollowingAction stop) {
        JsonObject args = new JsonObject();
        args.addProperty("player", stop.player().toString());
        return actionEnvelope("stop_following", stop.requestId(), args, stop.timeoutMs());
    }

    private static JsonObject trackDebtJson(TrackDebtAction debt) {
        JsonObject args = new JsonObject();
        args.addProperty("goal_id", debt.goalId());
        args.addProperty("player_name", debt.playerName());
        args.addProperty("item", debt.item());
        args.addProperty("amount", debt.amount());
        args.addProperty("days", debt.days());
        return actionEnvelope("track_debt", debt.requestId(), args, debt.timeoutMs());
    }

    private static JsonObject playSoundJson(PlaySoundAction sound) {
        JsonObject args = new JsonObject();
        args.addProperty("sound", sound.sound());
        return actionEnvelope("play_sound", sound.requestId(), args, sound.timeoutMs());
    }

    // Each item keeps its kind first and writes the arg only when there is one, never as null.
    private static JsonObject queryJson(QueryAction query) {
        JsonArray items = new JsonArray();
        for (QueryItem item : query.queries()) {
            JsonObject json = new JsonObject();
            json.addProperty("kind", Wire.name(item.kind()));
            addIfPresent(json, "arg", item.arg());
            items.add(json);
        }
        JsonObject args = new JsonObject();
        args.add("queries", items);
        return actionEnvelope("query", query.requestId(), args, query.timeoutMs());
    }

    private static JsonObject deliverMeetingJson(DeliverMeetingAction deliver) {
        JsonObject args = new JsonObject();
        args.addProperty(MEETING_ID, deliver.meetingId());
        args.add(LINES, stringList(deliver.lines()));
        return actionEnvelope("deliver_meeting", deliver.requestId(), args, deliver.timeoutMs());
    }

    private static JsonObject deliverMeetingReplyJson(DeliverMeetingReplyAction deliver) {
        JsonObject args = new JsonObject();
        args.addProperty(MEETING_ID, deliver.meetingId());
        args.addProperty("answer", Wire.name(deliver.answer()));
        args.addProperty("line", deliver.line());
        return actionEnvelope("deliver_meeting_reply", deliver.requestId(), args, deliver.timeoutMs());
    }

    private static JsonObject overheardVerdictJson(DeliverOverheardVerdictAction verdict) {
        JsonObject args = new JsonObject();
        args.addProperty("player", verdict.player().toString());
        args.addProperty("verdict", Wire.name(verdict.verdict()));
        return actionEnvelope("deliver_overheard_verdict", verdict.requestId(), args, verdict.timeoutMs());
    }

    // The dev_model event: data.model only for a set, never an explicit null.
    private static JsonObject devModelJson(DevModelEvent event) {
        JsonObject data = new JsonObject();
        data.addProperty("op", Wire.name(event.op()));
        event.model().ifPresent(name -> data.addProperty("model", name));
        return eventEnvelope("dev_model", event.eventId(), event.occurredAt(), data);
    }

    // The lines_needed event: kind, phase and mood sit under data, the same shape the dev_model event uses.
    private static JsonObject linesNeededJson(LinesNeededEvent event) {
        JsonObject data = new JsonObject();
        data.addProperty("kind", Wire.name(event.kind()));
        data.addProperty(PHASE, Wire.name(event.phase()));
        data.addProperty(MOOD, Wire.name(event.mood()));
        // Same rule as the action: the band key is written only when there is one.
        addIfPresent(data, BAND, event.band());
        addIfPresent(data, SITUATION, event.situation());
        return eventEnvelope("lines_needed", event.eventId(), event.occurredAt(), data);
    }

    // The memory_wiped event: no data, only the envelope, so the data object is empty.
    private static JsonObject memoryWipedJson(MemoryWipedEvent event) {
        return eventEnvelope("memory_wiped", event.eventId(), event.occurredAt(), new JsonObject());
    }

    // The settings_changed event: both values, always, under data like the other events.
    private static JsonObject settingsChangedJson(SettingsChangedEvent event) {
        JsonObject data = new JsonObject();
        data.addProperty("language", event.language());
        data.addProperty("profanity", event.profanity());
        return eventEnvelope("settings_changed", event.eventId(), event.occurredAt(), data);
    }

    // The game_event event: the player and the kind, under data like the other events.
    private static JsonObject gameEventJson(GameEvent event) {
        JsonObject data = new JsonObject();
        data.addProperty("player_uuid", event.playerUuid().toString());
        data.addProperty(PLAYER_NAME, event.playerName());
        data.addProperty("kind", event.kind().wire());
        // The debt facts are written only for the debt kinds; an overdue debt has no payment, so no amount.
        if (event.debt() != null) {
            data.addProperty("goal_id", event.debt().goalId());
            data.addProperty("item", event.debt().item());
            if (event.kind() == GameEventKind.PAID_DEBT) {
                data.addProperty("amount", event.debt().amount());
            }
            data.addProperty("remaining", event.debt().remaining());
        }
        // The count is written only for the kinds he witnessed, never as null.
        if (event.count() != null) {
            data.addProperty("count", event.count());
        }
        return eventEnvelope("game_event", event.eventId(), event.occurredAt(), data);
    }

    // The ledger under the keys the schema names: the counts, then the days since the first meeting and the last seen.
    private static JsonObject ledgerJson(LedgerFacts ledger) {
        JsonObject json = new JsonObject();
        json.addProperty("killed_him", ledger.killedHim());
        json.addProperty("gifts", ledger.giftsAccepted());
        json.addProperty("requests_delivered", ledger.requestsDelivered());
        json.addProperty("requests_failed", ledger.requestsFailed());
        json.addProperty("player_deaths", ledger.playerDeaths());
        json.addProperty("days_since_first_met", ledger.daysSinceFirstMet());
        json.addProperty("days_since_last_seen", ledger.daysSinceLastSeen());
        return json;
    }

    private static JsonObject meetingNeededJson(MeetingNeededEvent event) {
        JsonObject data = new JsonObject();
        writeMeetingFacts(data, event.meetingId(), event.playerName(), event.phase(), event.mood(),
                event.affinity(), event.independence(), event.stance());
        // Topics go out lowercase, the spelling the schema's enum uses.
        data.add("topics", stringList(event.topics().stream().map(Wire::name).toList()));
        // Same rule as the band: the village key is written only when there is one, never as null.
        if (event.village() != null) {
            data.add("village", villageJson(event.village()));
        }
        // The scheme is written only when his plan exists, never as null.
        addScheme(data, event.scheme());
        // The gossip names its player only when the talk gossips, so the key is left out otherwise.
        addIfPresent(data, "gossip_about", event.gossipAbout());
        // The debt is written only when the talk charges one, never as null.
        if (event.debt() != null) {
            JsonObject debt = new JsonObject();
            debt.addProperty("item", event.debt().item());
            debt.addProperty("owed", event.debt().owed());
            debt.addProperty("paid", event.debt().paid());
            data.add("debt", debt);
        }
        // The new request is written only when the talk asks one, and the news only when a request ended.
        if (event.request() != null) {
            JsonObject request = new JsonObject();
            request.addProperty("item", event.request().item());
            request.addProperty("amount", event.request().amount());
            data.add("request", request);
        }
        if (event.lastRequest() != null) {
            JsonObject last = new JsonObject();
            last.addProperty("item", event.lastRequest().item());
            last.addProperty("outcome", Wire.name(event.lastRequest().outcome()));
            data.add("last_request", last);
        }
        // The ledger is written only when he has one of the player, never as null.
        if (event.ledger() != null) {
            data.add("ledger", ledgerJson(event.ledger()));
        }
        // The side and the ruler are written only when known, never as null.
        if (event.side() != null) {
            data.addProperty("side", event.side().id());
        }
        addIfPresent(data, "ruler", event.ruler());
        if (event.traitor()) {
            data.addProperty("traitor", true);
        }
        // The plain shape is the default on the wire, so only the others are written.
        if (event.format() != MeetingFormat.BALANCE) {
            data.addProperty("format", Wire.name(event.format()));
        }
        addIfPresent(data, "player_uuid", event.playerUuid());
        return eventEnvelope("meeting_needed", event.eventId(), event.occurredAt(), data);
    }

    private static JsonObject meetingReplyJson(MeetingReplyEvent event) {
        JsonObject data = new JsonObject();
        writeMeetingFacts(data, event.meetingId(), event.playerName(), event.phase(), event.mood(),
                event.affinity(), event.independence(), event.stance());
        data.addProperty("text", event.text());
        data.add("talk", stringList(event.talk()));
        addScheme(data, event.scheme());
        // Only the open floor is written; the closing question is the default on the wire.
        if (event.open()) {
            data.addProperty("open", true);
        }
        addIfPresent(data, "player_uuid", event.playerUuid());
        return eventEnvelope("meeting_reply", event.eventId(), event.occurredAt(), data);
    }

    // The facts both meeting events carry, in the order the examples show them.
    private static void writeMeetingFacts(
            JsonObject data,
            String meetingId,
            String playerName,
            Phase phase,
            Mood mood,
            int affinity,
            int independence,
            Stance stance) {
        data.addProperty(MEETING_ID, meetingId);
        data.addProperty(PLAYER_NAME, playerName);
        data.addProperty(PHASE, Wire.name(phase));
        data.addProperty(MOOD, Wire.name(mood));
        data.addProperty("affinity", affinity);
        data.addProperty("independence", independence);
        data.addProperty("stance", Wire.name(stance));
    }

    private static JsonObject villageJson(Plan.Target village) {
        JsonObject json = new JsonObject();
        json.addProperty("x", village.x());
        json.addProperty("z", village.z());
        return json;
    }

    private static JsonObject statusJson(ActionStatus status) {
        return switch (status) {
            case ActionStatus.Accepted accepted -> statusEnvelope("accepted", accepted.requestId());
            case ActionStatus.Running running -> statusEnvelope("running", running.requestId());
            case ActionStatus.Succeeded succeeded -> succeededJson(succeeded);
            case ActionStatus.Failed failed -> withReason("failed", failed.requestId(), failed.reason());
            case ActionStatus.Rejected rejected -> withReason("rejected", rejected.requestId(), rejected.reason());
            case ActionStatus.Interrupted interrupted -> {
                JsonObject json = statusEnvelope("interrupted", interrupted.requestId());
                json.addProperty("spoken", interrupted.spoken());
                json.addProperty("of", interrupted.of());
                yield json;
            }
        };
    }

    // The facts key is written only when there are facts: an action that is not a query omits it entirely.
    private static JsonObject succeededJson(ActionStatus.Succeeded succeeded) {
        JsonObject json = statusEnvelope("succeeded", succeeded.requestId());
        if (!succeeded.facts().isEmpty()) {
            json.add("facts", stringList(succeeded.facts()));
        }
        return json;
    }

    private static JsonObject statusEnvelope(String status, String requestId) {
        JsonObject json = envelope("action_status");
        json.addProperty(REQUEST_ID, requestId);
        json.addProperty("status", status);
        return json;
    }

    private static JsonObject withReason(String status, String requestId, String reason) {
        JsonObject json = statusEnvelope(status, requestId);
        json.addProperty(REASON, reason);
        return json;
    }

    private static JsonObject playerChatJson(PlayerChatEvent event) {
        JsonObject data = new JsonObject();
        data.addProperty("player_uuid", event.playerUuid().toString());
        data.addProperty(PLAYER_NAME, event.playerName());
        data.addProperty("text", event.text());
        data.addProperty("addressed", Wire.name(event.addressed()));
        // His state is optional: a player_chat sent without it omits the key entirely.
        event.npc().ifPresent(npc -> data.add("npc", npcJson(npc)));
        // The stance is written only when it is known: an unknown one is left out, never null.
        event.stance().ifPresent(stance -> data.addProperty("stance", Wire.name(stance)));
        // Written with the stance, and only once he answered clearly: an unanswered stance omits it.
        event.stanceMinutesAgo().ifPresent(minutes -> data.addProperty("stance_minutes_ago", minutes));
        // The ledger is written only when he has one of the player, never as null.
        event.ledger().ifPresent(ledger -> data.add("ledger", ledgerJson(ledger)));
        addScheme(data, event.scheme().orElse(null));
        JsonObject json = eventEnvelope("player_chat", event.eventId(), event.occurredAt(), data);
        event.conversationId().ifPresent(id -> json.addProperty(CONVERSATION_ID, id));
        return json;
    }

    // Phase and mood go out lowercase, the spelling the schema's enums use.
    private static JsonObject npcJson(NpcSnapshot npc) {
        JsonObject json = new JsonObject();
        json.addProperty(PHASE, Wire.name(npc.phase()));
        json.addProperty(MOOD, Wire.name(npc.mood()));
        json.addProperty("affinity", npc.affinity());
        json.addProperty("independence", npc.independence());
        json.add("nearby_players", stringList(npc.nearbyPlayers()));
        json.addProperty("dimension", npc.dimension());
        json.addProperty("x", npc.x());
        json.addProperty("y", npc.y());
        json.addProperty("z", npc.z());
        json.addProperty("if_asked_to_come", Wire.name(npc.ifAskedToCome()));
        // Written only when the speaker opted out, so an absent key means false, as the schema reads it.
        if (npc.insultsOptOut()) {
            json.addProperty("insults_opt_out", true);
        }
        // Written only when the mod knows the day, so an absent key means the backend says nothing of when.
        npc.day().ifPresent(day -> json.addProperty("day", day));
        return json;
    }

    private static JsonObject errorJson(BridgeError error) {
        JsonObject json = envelope("error");
        json.addProperty("code", Wire.name(error.code()));
        json.addProperty("detail", error.detail());
        return json;
    }

    private static JsonObject envelope(String type) {
        JsonObject json = new JsonObject();
        json.addProperty("v", ProtocolRules.PROTOCOL_VERSION);
        json.addProperty("type", type);
        return json;
    }

    private static JsonObject actionEnvelope(String action, String requestId, JsonObject args, int timeoutMs) {
        JsonObject json = envelope("action");
        json.addProperty(REQUEST_ID, requestId);
        json.addProperty("action", action);
        json.add("args", args);
        json.addProperty("timeout_ms", timeoutMs);
        return json;
    }

    // The header every event shares: id, event name, time and data. Instant.toString is ISO-8601 in UTC, which is
    // the date-time format the contract requires.
    private static JsonObject eventEnvelope(String event, String eventId, Instant occurredAt, JsonObject data) {
        JsonObject json = envelope("event");
        json.addProperty("event_id", eventId);
        json.addProperty("event", event);
        json.addProperty("occurred_at", occurredAt.toString());
        json.add("data", data);
        return json;
    }

    private static void addScheme(JsonObject data, Scheme scheme) {
        if (scheme != null) {
            data.addProperty(SCHEME, Wire.name(scheme));
        }
    }

    private static void addIfPresent(JsonObject json, String key, String value) {
        if (value != null) {
            json.addProperty(key, value);
        }
    }

    private static JsonElement stringList(List<String> values) {
        return GSON.toJsonTree(values, STRING_LIST);
    }
}
