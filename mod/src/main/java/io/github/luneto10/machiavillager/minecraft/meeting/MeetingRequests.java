package io.github.luneto10.machiavillager.minecraft.meeting;

import io.github.luneto10.machiavillager.domain.faction.FactionRules;
import io.github.luneto10.machiavillager.domain.ledger.PlayerLedger;
import net.minecraft.server.MinecraftServer;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.bridge.EventIds;
import io.github.luneto10.machiavillager.domain.bridge.MeetingNeededEvent;
import io.github.luneto10.machiavillager.domain.bridge.MeetingReplyEvent;
import io.github.luneto10.machiavillager.domain.meeting.Briefing;
import io.github.luneto10.machiavillager.domain.debt.DebtOwed;
import io.github.luneto10.machiavillager.domain.debt.LastRequest;
import io.github.luneto10.machiavillager.domain.debt.RequestAsk;
import io.github.luneto10.machiavillager.domain.debt.RequestNews;
import io.github.luneto10.machiavillager.domain.meeting.RequestChoice;
import io.github.luneto10.machiavillager.domain.meeting.GossipChoice;
import io.github.luneto10.machiavillager.domain.meeting.MeetingOdds;
import io.github.luneto10.machiavillager.domain.meeting.MeetingTalk;
import io.github.luneto10.machiavillager.domain.meeting.MeetingFormat;
import io.github.luneto10.machiavillager.domain.meeting.Topic;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.PlanRules;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import io.github.luneto10.machiavillager.minecraft.story.PlayerLedgers;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import io.github.luneto10.machiavillager.minecraft.world.Players;
import io.github.luneto10.machiavillager.minecraft.world.VillageFinder;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Builds what a meeting tells the backend, from the saved story. Both events carry the same facts about him and
 * the player, so they are read in one place. Server thread only.
 */
final class MeetingRequests {
    private MeetingRequests() {}

    /** The village he talks about: the plan's target first, so a restart keeps it; the last one found otherwise. */
    static Optional<Plan.Target> talkedVillage(StoryData data, VillageFinder villages) {
        return data.plan()
                .flatMap(Plan::target)
                .or(() -> villages.lastKnown().map(at -> new Plan.Target(at.getX(), at.getZ())));
    }

    /**
     * The player he talks badly about this meeting, or null. The odds roll first; the meeting is then counted, so the
     * next one knows how long it has been. Only online players and players the name cache knows can be named.
     */
    static String gossipAbout(ServerLevel level, StoryData data, UUID target) {
        Map<UUID, String> names = nameablePlayers(level, data);
        boolean rolled = MeetingOdds.rolls(
                data.meetingsSinceGossip(), data.progress().phase(), level.getRandom()::nextDouble);
        Optional<UUID> who = rolled
                ? GossipChoice.pick(
                        data.relationships().affinities(),
                        data::isInsultsOptedOut,
                        id -> data.ledgerOf(id).map(PlayerLedger::hasMisdeeds).orElse(false),
                        target,
                        data.lastGossipTarget().orElse(null),
                        names)
                : Optional.empty();
        data.recordMeeting(who.orElse(null));
        return who.map(names::get).orElse(null);
    }

    private static Map<UUID, String> nameablePlayers(ServerLevel level, StoryData data) {
        Map<UUID, String> names = new HashMap<>();
        for (UUID player : data.relationships().affinities().keySet()) {
            // Offline players count too: gossip about someone who is away reads more natural.
            ServerPlayer online = Players.online(level, player);
            if (online != null) {
                names.put(player, online.getPlainTextName());
            } else {
                level.getServer().services().nameToIdCache().get(player)
                        .ifPresent(known -> names.put(player, known.name()));
            }
        }
        return names;
    }

    /** What the player still owes him, or null when they owe nothing: the talk charges it only then. */
    static DebtOwed debtOf(StoryData data, UUID target) {
        return data.openDebtOf(target)
                .map(debt -> new DebtOwed(debt.item(), debt.owed(), debt.paid()))
                .orElse(null);
    }

    /**
     * The new request this talk asks for, or null when it asks none. A player who owes him one gets none; otherwise the
     * odds roll, and the meeting is counted so the next one knows how long it has been.
     */
    static RequestAsk requestAsk(ServerLevel level, StoryData data, UUID target) {
        boolean owes = data.openDebtOf(target).isPresent();
        boolean rolled = !owes && MeetingOdds.rolls(
                data.meetingsSinceRequest(), data.progress().phase(), level.getRandom()::nextDouble);
        RequestAsk ask = rolled ? RequestChoice.pick(data.progress().phase(), level.getRandom()::nextDouble) : null;
        data.recordRequestMeeting(ask != null);
        return ask;
    }

    /** The news of the player's last request, cleared once taken: a meeting brings it up only once. Null when none. */
    static RequestNews takeNews(StoryData data, UUID target) {
        Optional<LastRequest> last = data.lastRequestOf(target);
        if (last.isEmpty()) {
            return null;
        }
        data.clearLastRequest(target);
        return last.get().news();
    }

    /** The facts the domain reads to pick which topics come up. */
    static Briefing briefing(
            StoryData data, UUID target, boolean villageKnown, String gossipAbout, DebtOwed debt, RequestAsk request) {
        return new Briefing(
                data.progress().phase(),
                villageKnown,
                data.relationships().affinityOf(target),
                data.relationships().independence(),
                data.stanceOf(target),
                planReady(data),
                gossipAbout,
                debt,
                request);
    }

    /** The request for the whole talk, asked once at the warning. */
    static MeetingNeededEvent needed(
            String meetingId,
            Mood mood,
            ServerPlayer player,
            UUID target,
            StoryData data,
            List<Topic> agenda,
            Optional<Plan.Target> village,
            String gossipAbout,
            DebtOwed debt,
            RequestAsk request,
            RequestNews lastRequest,
            MeetingFormat format) {
        return new MeetingNeededEvent(
                EventIds.newEventId(),
                Instant.now(),
                meetingId,
                player.getPlainTextName(),
                data.progress().phase(),
                mood,
                data.relationships().affinityOf(target),
                data.relationships().independence(),
                data.stanceOf(target),
                agenda,
                // The village goes out only when the agenda speaks of it: the event refuses one that is not named.
                village.filter(talked -> agenda.contains(Topic.VILLAGE)).orElse(null),
                planScheme(data),
                gossipAbout,
                debt,
                request,
                lastRequest,
                PlayerLedgers.factsOf(player.level().getServer(), target).orElse(null),
                data.standingOf(target),
                rulerName(player.level().getServer(), data),
                FactionRules.isTraitor(data.factionOf(target), data.stanceOf(target)),
                format,
                player.getStringUUID());
    }

    // The name of the player who holds the Scepter, when one does and is here; null when he rules himself.
    private static String rulerName(MinecraftServer server, StoryData data) {
        if (!data.throne().heldByPlayer()) {
            return null;
        }
        ServerPlayer ruler = server.getPlayerList().getPlayer(data.throne().holder());
        return ruler == null ? null : ruler.getPlainTextName();
    }

    /** The request for the line that answers what the player said; {@code spoken} is what he already said. */
    static MeetingReplyEvent reply(
            String meetingId,
            Mood mood,
            ServerPlayer player,
            UUID target,
            StoryData data,
            String playerText,
            List<String> spoken,
            boolean open) {
        return new MeetingReplyEvent(
                EventIds.newEventId(),
                Instant.now(),
                meetingId,
                player.getPlainTextName(),
                data.progress().phase(),
                mood,
                data.relationships().affinityOf(target),
                data.relationships().independence(),
                data.stanceOf(target),
                playerText,
                MeetingTalk.fit(spoken),
                planScheme(data),
                open,
                player.getStringUUID());
    }

    // The question needs his plan with a target: only then the closing question is in the agenda.
    private static boolean planReady(StoryData data) {
        return data.plan().filter(PlanRules::hasTarget).isPresent();
    }

    // The scheme goes out only once his plan exists; without one the key is left out, never sent as null.
    private static Scheme planScheme(StoryData data) {
        return data.plan().map(Plan::scheme).orElse(null);
    }
}
