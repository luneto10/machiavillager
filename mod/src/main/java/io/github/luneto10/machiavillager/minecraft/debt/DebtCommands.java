package io.github.luneto10.machiavillager.minecraft.debt;

import static io.github.luneto10.machiavillager.minecraft.CommandSupport.OPERATOR;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.reply;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.luneto10.machiavillager.domain.debt.Debt;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.MinecraftServer;

/**
 * {@code /machiavillager debt expire}: makes every open request run out now, so the overdue path (affinity loss, the
 * failed-request news, his rebuke) can be tried without waiting a game day. Operators only; a dev aid.
 */
public final class DebtCommands {
    private DebtCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> debt() {
        return Commands.literal("debt")
                .requires(OPERATOR)
                .then(Commands.literal("expire").executes(DebtCommands::expire));
    }

    private static int expire(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        StoryData data = StoryData.get(server);
        // World time, the clock the deadlines read; the next deadline check finds them overdue.
        long now = server.overworld().getGameTime();
        var expired = data.debts().stream()
                .map(debt -> debt.open() && !debt.defaulted() ? withDeadline(debt, now) : debt)
                .toList();
        data.setDebts(expired);
        long open = expired.stream().filter(Debt::open).count();
        reply(source, open + " open request(s) run out now.");
        return (int) open;
    }

    // A debt is immutable, so the same request comes back with its deadline moved to now.
    private static Debt withDeadline(Debt debt, long tick) {
        return new Debt(
                debt.goalId(), debt.debtor(), debt.debtorName(), debt.item(), debt.owed(), debt.paid(), tick);
    }
}
