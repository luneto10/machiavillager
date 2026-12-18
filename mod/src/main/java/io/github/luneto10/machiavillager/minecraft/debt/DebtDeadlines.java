package io.github.luneto10.machiavillager.minecraft.debt;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.behavior.Relationships;
import io.github.luneto10.machiavillager.domain.bridge.DebtFacts;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.debt.Debt;
import io.github.luneto10.machiavillager.domain.debt.DebtRules;
import io.github.luneto10.machiavillager.domain.debt.LastRequest;
import io.github.luneto10.machiavillager.domain.ledger.PlayerLedger;
import io.github.luneto10.machiavillager.minecraft.story.PlayerLedgers;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

/** Runs the debts' deadlines: an unpaid debt past its due tick costs him affinity and is closed. Server side only. */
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

        Relationships relationships = data.relationships();
        for (Debt debt : overdue) {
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
        }
        data.setRelationships(relationships);
        data.setDebts(data.debts().stream().filter(debt -> !debt.overdue(now)).toList());
        Machiavillager.LOGGER.info("debts overdue n={}", overdue.size());
    }
}
