package io.github.luneto10.machiavillager.minecraft.debt;

import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.bridge.DebtFacts;
import io.github.luneto10.machiavillager.domain.bridge.GameEventKind;
import io.github.luneto10.machiavillager.domain.debt.Debt;
import io.github.luneto10.machiavillager.domain.debt.DebtRules;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Emeralds a player gives him toward a debt. Server side only. */
public final class DebtPayments {
    private DebtPayments() {}

    /**
     * Takes emeralds from the held stack toward the player's open debt, then reports the payment to the backend.
     * Returns false and takes nothing when the player owes him nothing, so those emeralds stay in the player's hand.
     */
    public static boolean pay(ServerLevel level, Player player, ItemStack held) {
        StoryData data = StoryData.get(level.getServer());
        Optional<Debt> open = data.openDebtOf(player.getUUID());
        if (open.isEmpty()) {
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
        // A debt that is paid off leaves the list; a part-paid one stays in its place.
        if (after.open()) {
            updated.set(index, after);
        } else {
            updated.remove(index);
        }
        data.setDebts(updated);

        BridgeLifecycle.reportDebtEvent(
                after.debtor(),
                after.debtorName(),
                GameEventKind.PAID_DEBT,
                new DebtFacts(after.goalId(), payment.taken(), after.remaining()));
        // Logged by goal and amounts only: the name stays out of the log.
        Machiavillager.LOGGER.info(
                "debt paid goal={} taken={} remaining={}", after.goalId(), payment.taken(), after.remaining());
        return true;
    }
}
