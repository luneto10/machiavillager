package io.github.luneto10.machiavillager.minecraft.story;

import static io.github.luneto10.machiavillager.minecraft.CommandSupport.OPERATOR;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.reply;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/**
 * {@code /machiavillager memory wipe}: explains what a wipe erases, and with {@code confirm} erases it. Operators only.
 */
public final class MemoryCommands {
    private static final String CONFIRM = "confirm";

    private MemoryCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> memory() {
        return Commands.literal("memory")
                .requires(OPERATOR)
                .then(Commands.literal("wipe")
                        .executes(MemoryCommands::explain)
                        .then(Commands.literal(CONFIRM).executes(MemoryCommands::wipe)));
    }

    private static int explain(CommandContext<CommandSourceStack> context) {
        reply(context.getSource(), "This erases his chat history, notes, summaries, goals and Black Book of this "
                + "world. His affinity, story progress and settings stay. Run /machiavillager memory wipe confirm "
                + "to erase it.");
        return 1;
    }

    private static int wipe(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MemoryWipe.wipe(source.getServer());
        reply(source, "His memory of this world is erased.");
        return 1;
    }
}
