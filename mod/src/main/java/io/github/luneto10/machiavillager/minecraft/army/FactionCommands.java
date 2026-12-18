package io.github.luneto10.machiavillager.minecraft.army;

import static io.github.luneto10.machiavillager.minecraft.CommandSupport.OPERATOR;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.fail;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.reply;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /machiavillager faction} shows your side; {@code /machiavillager faction <player> <side>} sets one. Operators
 * only: the story takes sides on its own later, and this is the hands-on test of it.
 */
public final class FactionCommands {
    private static final String PLAYER_ARG = "player";
    private static final String SIDE_ARG = "side";

    private FactionCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> faction() {
        return Commands.literal("faction")
                .requires(OPERATOR)
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    return show(context.getSource(), player);
                })
                .then(Commands.argument(PLAYER_ARG, EntityArgument.player())
                        .then(Commands.argument(SIDE_ARG, StringArgumentType.word())
                                .suggests((context, builder) -> {
                                    Arrays.stream(Faction.values()).map(Faction::id).forEach(builder::suggest);
                                    return builder.buildFuture();
                                })
                                .executes(context -> {
                                    String id = StringArgumentType.getString(context, SIDE_ARG);
                                    Optional<Faction> side = Faction.fromId(id);
                                    if (side.isEmpty()) {
                                        fail(context.getSource(), "Unknown side: " + id);
                                        return 0;
                                    }
                                    return set(context.getSource(), EntityArgument.getPlayer(context, PLAYER_ARG), side.get());
                                })));
    }

    private static int show(CommandSourceStack source, ServerPlayer player) throws CommandSyntaxException {
        Faction side = StoryData.get(source.getServer()).factionOf(player.getUUID());
        reply(source, player.getName().getString() + " is " + side.id() + ".");
        return 1;
    }

    private static int set(CommandSourceStack source, ServerPlayer player, Faction side) {
        StoryData.get(source.getServer()).setFaction(player.getUUID(), side);
        reply(source, player.getName().getString() + " is now " + side.id() + ".");
        return 1;
    }
}
