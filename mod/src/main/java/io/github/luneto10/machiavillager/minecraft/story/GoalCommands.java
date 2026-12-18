package io.github.luneto10.machiavillager.minecraft.story;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.OPERATOR;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.reply;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** {@code /machiavillager goals}: prints his unfinished goals, as last written in his Black Book. Operators only. */
public final class GoalCommands {
    private GoalCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> goals() {
        return Commands.literal("goals").requires(OPERATOR).executes(GoalCommands::run);
    }

    private static int run(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        StoryData data = StoryData.get(source.getServer());
        List<String> pending = data.openRequests(data.npcLanguage().orElse(NpcLanguage.ENGLISH));
        if (pending.isEmpty()) {
            reply(source, "He has no pending goals.");
            return 1;
        }
        reply(source, "Pending goals:\n" + pending.stream().map(text -> "- " + text).collect(Collectors.joining("\n")));
        return pending.size();
    }
}
