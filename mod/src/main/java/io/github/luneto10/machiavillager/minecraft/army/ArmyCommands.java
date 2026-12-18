package io.github.luneto10.machiavillager.minecraft.army;

import static io.github.luneto10.machiavillager.minecraft.CommandSupport.OPERATOR;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.fail;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.reply;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.luneto10.machiavillager.domain.army.ArmyRules;
import io.github.luneto10.machiavillager.domain.army.Rank;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;

/**
 * {@code /machiavillager army} counts the soldiers; {@code /machiavillager recruit [rank]} turns the nearest villager
 * (within 8 blocks) into a soldier of that rank, keeping its name. Operators only: the recruiting the story does comes
 * later, and these are the hands-on test of it.
 */
public final class ArmyCommands {
    private static final String RANK_ARG = "rank";
    private static final double REACH = 8.0;

    private ArmyCommands() {}

    public static LiteralArgumentBuilder<CommandSourceStack> army() {
        return Commands.literal("army").requires(OPERATOR).executes(ArmyCommands::count);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> recruit() {
        return Commands.literal("recruit")
                .requires(OPERATOR)
                .executes(context -> recruit(context, Rank.SOLDIER))
                .then(Commands.argument(RANK_ARG, StringArgumentType.word())
                        .suggests((context, builder) -> {
                            Arrays.stream(Rank.values()).map(Rank::id).forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            String id = StringArgumentType.getString(context, RANK_ARG);
                            Optional<Rank> rank = Rank.fromId(id);
                            if (rank.isEmpty()) {
                                fail(context.getSource(), "Unknown rank: " + id);
                                return 0;
                            }
                            return recruit(context, rank.get());
                        }));
    }

    private static int count(CommandContext<CommandSourceStack> context) {
        int soldiers = Recruiting.soldiers(context.getSource().getServer());
        reply(context.getSource(), soldiers + " of " + ArmyRules.MAX_SOLDIERS + " soldiers serve.");
        return soldiers;
    }

    private static int recruit(CommandContext<CommandSourceStack> context, Rank rank) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.level();
        Optional<Villager> nearest = level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(REACH))
                .stream()
                .min(Comparator.comparingDouble(villager -> villager.distanceToSqr(player)));
        if (nearest.isEmpty()) {
            fail(source, "No villager within " + (int) REACH + " blocks.");
            return 0;
        }
        if (Recruiting.recruit(level, nearest.get(), rank) == Recruiting.Result.ARMY_FULL) {
            fail(source, "The army is full: " + ArmyRules.MAX_SOLDIERS + " soldiers.");
            return 0;
        }
        reply(source, "Recruited a " + rank.id() + ".");
        return 1;
    }
}
