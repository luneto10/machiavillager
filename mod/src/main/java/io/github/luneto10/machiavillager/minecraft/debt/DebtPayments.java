package io.github.luneto10.machiavillager.minecraft.debt;

import io.github.luneto10.machiavillager.domain.debt.DebtReceipt;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import io.github.luneto10.machiavillager.minecraft.settings.ServerSettings;
import net.minecraft.world.entity.Entity;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.bridge.DebtFacts;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.debt.Debt;
import io.github.luneto10.machiavillager.domain.debt.DebtItem;
import io.github.luneto10.machiavillager.domain.debt.DebtRules;
import io.github.luneto10.machiavillager.domain.debt.LastRequest;
import io.github.luneto10.machiavillager.domain.ledger.PlayerLedger;
import io.github.luneto10.machiavillager.minecraft.story.PlayerLedgers;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Items a player gives him toward a request. Server side only. */
public final class DebtPayments {
    private DebtPayments() {}

    /**
     * Takes the held items toward the player's oldest open request for that item, then reports the payment to the
     * backend. Returns false and takes nothing when the item is not one he asked for, or the player owes none of it,
     * so those items stay in the player's hand.
     */
    public static boolean pay(Entity npc, ServerLevel level, Player player, ItemStack held) {
        Optional<DebtItem> item = DebtItems.of(held.getItem());
        if (item.isEmpty()) {
            return false;
        }
        StoryData data = StoryData.get(level.getServer());
        Optional<Debt> open = data.openDebtOf(player.getUUID(), item.get());
        if (open.isEmpty()) {
            Machiavillager.LOGGER.info("no open request for {}; debts held={}", item.get(), data.debts().size());
            return false;
        }

        DebtRules.Payment payment = DebtRules.pay(open.get(), held.getCount());
        // Creative players keep their stack, as they keep a pie.
        if (!player.isCreative()) {
            held.shrink(payment.taken());
        }
        Debt after = payment.debt();
        List<Debt> updated = new ArrayList<>(data.debts());
        int index = updated.indexOf(open.get());
        // A request that is paid off leaves the list; a part-paid one stays in its place.
        if (after.open()) {
            updated.set(index, after);
        } else {
            updated.remove(index);
            // Paid in full: he keeps the news of the delivery until he next speaks of it.
            data.recordLastRequest(after.debtor(), LastRequest.delivered(after));
            PlayerLedgers.count(level.getServer(), after.debtor(), PlayerLedger::withRequestDelivered);
        }
        data.setDebts(updated);
        // Said at once and by the game, so the player always hears what counted and what is still owed.
        NpcSpeech.say(npc, DebtReceipt.line(
                ServerSettings.current(level.getServer()).language(),
                after.item(),
                payment.taken(),
                after.remaining(),
                after.owed()));

        BridgeLifecycle.reportDebtEvent(
                after.debtor(),
                after.debtorName(),
                GameEventKind.PAID_DEBT,
                new DebtFacts(after.goalId(), after.item(), payment.taken(), after.remaining()));
        // Logged by goal and amounts only: the name stays out of the log.
        Machiavillager.LOGGER.info(
                "debt paid goal={} taken={} remaining={}", after.goalId(), payment.taken(), after.remaining());
        return true;
    }
}
