package io.github.luneto10.machiavillager.minecraft.settings;

import static io.github.luneto10.machiavillager.minecraft.CommandSupport.OPERATOR;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.fail;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.reply;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.MinecraftServer;

/** {@code /machiavillager settings}: shows or changes this world's NPC settings. Operators only. */
public final class SettingsCommands {
    private static final String VALUE_ARG = "value";
    private static final List<String> LANGUAGE_TAGS =
            Arrays.stream(NpcLanguage.values()).map(NpcLanguage::tag).toList();
    private static final List<String> PROFANITY_WIRES =
            Arrays.stream(Profanity.values()).map(Profanity::wire).toList();

    private SettingsCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> settings() {
        return Commands.literal("settings")
                .requires(OPERATOR)
                .executes(SettingsCommands::runShow)
                .then(Commands.literal("language").then(valueArgument(LANGUAGE_TAGS, SettingsCommands::runLanguage)))
                .then(Commands.literal("profanity")
                        .then(valueArgument(PROFANITY_WIRES, SettingsCommands::runProfanity)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> valueArgument(
            List<String> choices, Command<CommandSourceStack> run) {
        return Commands.argument(VALUE_ARG, StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(choices, builder))
                .executes(run);
    }

    private static int runShow(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerSettings.Values values = ServerSettings.current(source.getServer());
        reply(source, "NPC language: " + values.language().tag() + ", profanity: " + values.profanity().wire()
                + " (this world).");
        return 1;
    }

    private static int runLanguage(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        String word = StringArgumentType.getString(context, VALUE_ARG);
        Optional<NpcLanguage> language = NpcLanguage.parseTag(word);
        if (language.isEmpty()) {
            fail(source, unknown("language", word, LANGUAGE_TAGS));
            return 0;
        }
        ServerSettings.apply(server, language.get(), ServerSettings.current(server).profanity());
        reply(source, "NPC language is now " + language.get().tag() + ".");
        return 1;
    }

    private static int runProfanity(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        String word = StringArgumentType.getString(context, VALUE_ARG);
        Optional<Profanity> level = Profanity.parseWire(word);
        if (level.isEmpty()) {
            fail(source, unknown("profanity", word, PROFANITY_WIRES));
            return 0;
        }
        ServerSettings.apply(server, ServerSettings.current(server).language(), level.get());
        reply(source, "Profanity is now " + level.get().wire() + ".");
        return 1;
    }

    private static String unknown(String setting, String given, List<String> choices) {
        return "Unknown " + setting + " '" + given + "'. Use one of: " + String.join(", ", choices) + ".";
    }
}
