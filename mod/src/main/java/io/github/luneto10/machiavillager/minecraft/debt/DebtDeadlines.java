package io.github.luneto10.machiavillager.minecraft.debt;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.bridge.DebtFacts;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.debt.CollectionSpeech;
import io.github.luneto10.machiavillager.domain.debt.Debt;
import io.github.luneto10.machiavillager.domain.debt.DebtRules;
import io.github.luneto10.machiavillager.domain.debt.LastRequest;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.ledger.PlayerLedger;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.minecraft.story.PlayerLedgers;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.Inventories;
import io.github.luneto10.machiavillager.minecraft.comeback.ComebackData;
import io.github.luneto10.machiavillager.minecraft.meeting.Tellings;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/**
 * Runs the debts' deadlines: an unpaid debt past its due tick costs him affinity. In the regime the army then collects
 * it with interest; in war it stays owed and marks the debtor, unless they are loyal. A loyal player's third miss
 * ends their loyalty. Server side only.
 */
public final class DebtDeadlines {
    private DebtDeadlines() {}

    /** Checks the deadlines every tick that {@link DebtRules#DEADLINE_CHECK_TICKS} allows, for the whole server life. */
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(DebtDeadlines::tick);
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % DebtRules.DEADLINE_CHECK_TICKS != 0) {
            return;
        }
        // Deadlines are in world time, which the save keeps, so a restart neither resets nor skips them.
        long now = server.overworld().getGameTime();

        StoryData data = StoryData.get(server);
        List<Debt> overdue = data.debts().stream().filter(debt -> debt.overdue(now)).toList();
        if (overdue.isEmpty()) {
            return;
        }

        Phase phase = data.progress().phase();
        List<Debt> updated = new ArrayList<>(data.debts());
        Relationships relationships = data.relationships();
        for (Debt debt : overdue) {
            // The army collects from the player's pockets, so in the regime the debt waits until they are here.
            ServerPlayer player = server.getPlayerList().getPlayer(debt.debtor());
            if ((phase == Phase.REGIME || phase == Phase.WAR) && player == null) {
                continue;
            }
            settle(server, updated, debt, player, phase, now);
            // Read before this failure is counted: the cost grows with the failures that came earlier.
            int failedBefore = data.ledgerOf(debt.debtor()).map(PlayerLedger::requestsFailed).orElse(0);
            int lowered = DebtRules.affinityAfterOverdue(
                    relationships.affinityOf(debt.debtor()), failedBefore, data.progress().phase());
            relationships = relationships.withAffinity(debt.debtor(), lowered);
            // The player's request ran out: he keeps the news until he next speaks of it.
            data.recordLastRequest(debt.debtor(), LastRequest.failed(debt));
            PlayerLedgers.count(server, debt.debtor(), PlayerLedger::withRequestFailed);
            BridgeLifecycle.reportDebtEvent(
                    debt.debtor(),
                    debt.debtorName(),
                    GameEventKind.DEBT_OVERDUE,
                    new DebtFacts(debt.goalId(), debt.item(), 0, debt.remaining()));
            // Every third missed delivery costs a loyal player their place at his side.
            if (data.standingOf(debt.debtor()) == Faction.LOYAL && DebtRules.deserts(failedBefore + 1)) {
                relationships = relationships.withCommitment(debt.debtor(), new Commitment(Stance.DISSIDENT, 0, now));
                ComebackData.get(server).markDeserter(debt.debtor());
                desert(server, debt);
            }
        }
        data.setRelationships(relationships);
        data.setDebts(updated);
        Machiavillager.LOGGER.info("debts overdue n={}", overdue.size());
    }

    private static void desert(MinecraftServer server, Debt debt) {
        NpcLanguage language = StoryData.get(server).npcLanguage().orElse(NpcLanguage.ENGLISH);
        Tellings.add(
                server,
                debt.debtor(),
                () -> StoryData.get(server).standingOf(debt.debtor()) == Faction.RESISTANCE,
                debtor -> CollectionSpeech.deserted(language, debt.debtorName()));
    }

    // What a lapsed debt costs besides his affinity: nothing before the regime, a collection in it, a mark in war.
    private static void settle(
            MinecraftServer server, List<Debt> debts, Debt debt, ServerPlayer player, Phase phase, long now) {
        int at = debts.indexOf(debt);
        NpcLanguage language = StoryData.get(server).npcLanguage().orElse(NpcLanguage.ENGLISH);
        // Someone who stands with him is only ever charged; the mark of war is for everyone else.
        boolean loyal = StoryData.get(server).standingOf(debt.debtor()) == Faction.LOYAL;
        if (phase == Phase.WAR && !loyal) {
            debts.set(at, new Debt(debt.goalId(), debt.debtor(), debt.debtorName(), debt.item(), debt.owed(),
                    debt.paid(), DebtRules.DEFAULTED));
            Tellings.add(
                    server,
                    debt.debtor(),
                    () -> StoryData.get(server).isDefaulter(debt.debtor()),
                    debtor -> CollectionSpeech.marked(
                            language, debt.debtorName(), debt.item(), debt.remaining()));
            return;
        }
        debts.remove(at);
        if (phase != Phase.REGIME && phase != Phase.WAR) {
            return;
        }
        int due = DebtRules.withInterest(debt.remaining());
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(debt.item()));
        int taken = Inventories.take(player, item, due);
        int left = due - taken;
        if (left > 0) {
            debts.add(DebtRules.open(
                    debt.goalId(), debt.debtor(), debt.debtorName(), debt.item(), left, DebtRules.MIN_DAYS, now));
        }
        Tellings.add(
                server,
                debt.debtor(),
                () -> true,
                debtor -> CollectionSpeech.collected(language, debt.debtorName(), debt.item(), taken, left));
    }
}
