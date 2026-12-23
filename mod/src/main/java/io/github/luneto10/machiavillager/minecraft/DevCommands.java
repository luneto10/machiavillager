package io.github.luneto10.machiavillager.minecraft;

import static io.github.luneto10.machiavillager.minecraft.CommandSupport.OPERATOR;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.fail;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.playerId;
import static io.github.luneto10.machiavillager.minecraft.CommandSupport.reply;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.luneto10.machiavillager.bridge.BridgeClient;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.behavior.Commitment;
import io.github.luneto10.machiavillager.domain.behavior.Mood;
import io.github.luneto10.machiavillager.domain.behavior.Stance;
import io.github.luneto10.machiavillager.domain.behavior.NpcAction;
import io.github.luneto10.machiavillager.domain.behavior.RelationshipNudges;
import io.github.luneto10.machiavillager.domain.bridge.DevModelEvent;
import io.github.luneto10.machiavillager.domain.bridge.BookEntry;
import io.github.luneto10.machiavillager.domain.bridge.DevModelOp;
import io.github.luneto10.machiavillager.domain.bridge.EventIds;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.domain.story.Plan;
import io.github.luneto10.machiavillager.domain.story.PlanRules;
import io.github.luneto10.machiavillager.domain.story.Scheme;
import io.github.luneto10.machiavillager.domain.story.StoryProgress;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.minecraft.npc.BlackBook;
import io.github.luneto10.machiavillager.minecraft.npc.Diary;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerEntity;
import io.github.luneto10.machiavillager.minecraft.bridge.RelationshipNudger;
import io.github.luneto10.machiavillager.minecraft.lines.NpcLines;
import io.github.luneto10.machiavillager.minecraft.npc.MachiavillagerLookup;
import io.github.luneto10.machiavillager.minecraft.npc.NpcRespawn;
import io.github.luneto10.machiavillager.minecraft.settings.SettingsCommands;
import io.github.luneto10.machiavillager.minecraft.army.ArmyCommands;
import io.github.luneto10.machiavillager.minecraft.army.FactionCommands;
import io.github.luneto10.machiavillager.minecraft.informant.InformantSpy;
import io.github.luneto10.machiavillager.minecraft.scepter.ScepterCommands;
import io.github.luneto10.machiavillager.minecraft.debt.DebtCommands;
import io.github.luneto10.machiavillager.minecraft.story.GoalCommands;
import io.github.luneto10.machiavillager.minecraft.story.MemoryCommands;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import io.github.luneto10.machiavillager.minecraft.story.StorySpeed;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

/**
 * Commands under /machiavillager. Spawn and brain are operators only. The always-on ones ({@code summons},
 * {@code spawn}, {@code bridge status}) live in {@link PlayerCommands}; the rest are registered in dev only.
 * <ul>
 *   <li>{@code bridge status}: show the backend link state (operators only).</li>
 *   <li>{@code summons on|off}: let him summon you, or not. Open to every player.</li>
 *   <li>{@code spawn}: summon him, or bring him to you if he already exists.</li>
 *   <li>{@code brain next}: force a new decision now (dev).</li>
 *   <li>{@code brain odds}: print the odds of his next decision, one line per NPC (dev).</li>
 *   <li>{@code brain nudge <-10..10>}: apply an affinity nudge for you, through the same limits as the AI (dev).</li>
 *   <li>{@code brain do <action>}: force follow, wander, bark, hint, summon or mutter aimed at you (dev).</li>
 *   <li>{@code brain respawn now}: bring him back now if he is dead and waiting to return (dev).</li>
 *   <li>{@code brain lines clear}: empty every line pool, in memory and saved, so fresh batches are asked for (dev).</li>
 *   <li>{@code brain set ambition|independence <0-100>}: edit the saved story (dev).</li>
 *   <li>{@code brain set affinity <0-100>}: set your own affinity exactly, no limits (dev).</li>
 *   <li>{@code brain set phase <partner|seeds|proposal|regime|war>}: put him in a phase, resetting the ratchet (dev).</li>
 *   <li>{@code brain set mood <calm|bored|irritated>}: change his mood (dev).</li>
 *   <li>{@code brain set stance <ally|dissident|undecided>}: set your stance on his plan (dev).</li>
 *   <li>{@code brain set scheme <legion|emerald_bank|the_order>}: set the scheme of his plan, even when locked (dev).</li>
 *   <li>{@code brain informant}: send the informant after you now (dev).</li>
 *   <li>{@code brain plan}: print his plan: scheme, target and lock (dev).</li>
 *   <li>{@code brain plan target here}: aim his plan at the block you stand on, even when it has a target (dev).</li>
 *   <li>{@code ai models}: list the models the backend offered in its welcome (dev, operators).</li>
 *   <li>{@code ai model <name>}: ask the backend to answer with this model; tab completes the list (dev, operators).</li>
 *   <li>{@code ai model reset}: go back to the backend's default model (dev, operators).</li>
 *   <li>{@code book}: a copy of his black book for you, with the entry count (dev, operators).</li>
 *   <li>{@code diary}: a copy of his Emperor's Diary for you, with the entry count (dev, operators).</li>
 * </ul>
 */
public final class DevCommands {
    private static final int MIN_DEV_VALUE = 0;
    private static final int MAX_DEV_VALUE = 100;
    private static final String VALUE_ARG = "value";
    private static final String NUDGE_ARG = "affinity_delta";
    // Dev nudges stay inside the range the policy accepts, so a typo cannot ask for more than a suggestion could.
    private static final int MIN_NUDGE = -10;
    private static final int MAX_NUDGE = 10;
    private static final String DEV_NUDGE_REASON = "dev command";
    private static final String MODEL_ARG = "name";
    private static final String NO_MODELS = "No model list: the backend is not connected or not in dev mode.";
    private static final String NOT_CONNECTED = "Bridge not connected.";
    private static final String NO_MODEL_NAME = "No model name given.";
    private static final String RESET_FEEDBACK = "Model reset requested.";
    private static final String NO_NPC = "No Machiavillager found.";

    // Dev shortcuts: name -> action aimed at the player who typed the command.
    // Adding a new NpcAction? Add one line here to test it from chat.
    private static final Map<String, Function<UUID, NpcAction>> DEV_ACTIONS = Map.of(
            "follow", NpcAction.Follow::new,
            "wander", player -> new NpcAction.Wander(),
            "bark", NpcAction.Bark::new,
            "hint", NpcAction.Hint::new,
            "summon", NpcAction.Summon::new,
            "mutter", player -> new NpcAction.Mutter());

    // Tab completion for "ai model": the models from the last welcome, filtered by what is typed so far.
    private static final SuggestionProvider<CommandSourceStack> MODEL_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(modelList(), builder);

    /** What one literal of an enum does when it is typed, given the value it names. */
    @FunctionalInterface
    private interface EnumRun<E> {
        int run(CommandContext<CommandSourceStack> context, E value) throws CommandSyntaxException;
    }

    private DevCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(root()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> root() {
        var root = Commands.literal("machiavillager")
                .then(PlayerCommands.summons())
                .then(PlayerCommands.insults())
                .then(PlayerCommands.spawn())
                .then(PlayerCommands.bridge())
                .then(SettingsCommands.settings())
                .then(MemoryCommands.memory())
                .then(GoalCommands.goals())
                .then(DebtCommands.debt())
                .then(ArmyCommands.army())
                .then(ArmyCommands.recruit())
                .then(FactionCommands.faction())
                .then(ScepterCommands.scepter());
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            root.then(brain()); // dev only: debugging shortcuts
            root.then(ai()); // dev only: pick the model that answers
            root.then(book()); // dev only: a copy of his black book, so testers can read it without killing him
            root.then(diary()); // dev only: a copy of his diary, the same way
        }
        return root;
    }

    // /machiavillager book: a copy of his black book for the player who typed it (dev only, operators).
    private static LiteralArgumentBuilder<CommandSourceStack> book() {
        return Commands.literal("book").requires(OPERATOR).executes(DevCommands::runBook);
    }

    // /machiavillager diary: a copy of his Emperor's Diary for the player who typed it (dev only, operators).
    private static LiteralArgumentBuilder<CommandSourceStack> diary() {
        return Commands.literal("diary").requires(OPERATOR).executes(DevCommands::runDiary);
    }

    private static int runDiary(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        var player = source.getPlayerOrException();
        StoryData data = StoryData.get(source.getServer());
        if (!player.addItem(Diary.create(data.diary(), data.npcLanguage().orElse(NpcLanguage.ENGLISH)))) {
            fail(source, "No room in your inventory for the Emperor's Diary.");
            return 0;
        }
        reply(source, "Gave you the Emperor's Diary: " + data.diary().size() + " entries.");
        return 1;
    }

    private static int runBook(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        var player = source.getPlayerOrException();
        StoryData data = StoryData.get(source.getServer());
        if (!player.addItem(BlackBook.create(
                data.blackBook(), data.openRequests(data.npcLanguage().orElse(NpcLanguage.ENGLISH)), data.npcLanguage().orElse(NpcLanguage.ENGLISH)))) {
            fail(source, "No room in your inventory for the Black Book.");
            return 0;
        }
        reply(source, "Gave you the Black Book: " + data.blackBook().size() + " entries.");
        return 1;
    }

    // /machiavillager ai models, ai model <name>, ai model reset (dev only, operators)
    private static LiteralArgumentBuilder<CommandSourceStack> ai() {
        return Commands.literal("ai")
                .requires(OPERATOR)
                .then(Commands.literal("models").executes(DevCommands::runAiModels))
                .then(Commands.literal("model")
                        // The literal is a sibling of the name argument, so "reset" is never read as a model name.
                        .then(Commands.literal("reset").executes(DevCommands::runAiReset))
                        .then(Commands.argument(MODEL_ARG, StringArgumentType.greedyString())
                                .suggests(MODEL_SUGGESTIONS)
                                .executes(DevCommands::runAiSet)));
    }

    private static List<String> modelList() {
        return BridgeLifecycle.current().map(BridgeClient::models).orElse(List.of());
    }

    private static int runAiModels(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        List<String> models = modelList();
        if (models.isEmpty()) {
            reply(source, NO_MODELS);
            return 0;
        }
        for (String model : models) {
            reply(source, model);
        }
        return models.size();
    }

    private static int runAiSet(CommandContext<CommandSourceStack> context) {
        String name = StringArgumentType.getString(context, MODEL_ARG).trim();
        if (name.isEmpty()) {
            fail(context.getSource(), NO_MODEL_NAME);
            return 0;
        }
        String feedback = "Model request sent: " + name + ". The next reply shows who answered.";
        return sendDevModel(context.getSource(), DevModelOp.SET, Optional.of(name), feedback);
    }

    private static int runAiReset(CommandContext<CommandSourceStack> context) {
        return sendDevModel(context.getSource(), DevModelOp.RESET, Optional.empty(), RESET_FEEDBACK);
    }

    // Sends the request only when the link is up; otherwise the operator is told the bridge is not connected.
    private static int sendDevModel(
            CommandSourceStack source, DevModelOp op, Optional<String> model, String feedback) {
        boolean sent = BridgeLifecycle.current()
                .map(client -> client.trySend(new DevModelEvent(EventIds.newEventId(), Instant.now(), op, model)))
                .orElse(false);
        if (!sent) {
            fail(source, NOT_CONNECTED);
            return 0;
        }
        reply(source, feedback);
        return 1;
    }

    // Runs the same dev action on every loaded Machiavillager and reports how many were affected.
    private static int forEachNpc(
            CommandSourceStack source, Consumer<MachiavillagerEntity> action, String doneMessage) {
        List<MachiavillagerEntity> all = MachiavillagerLookup.findAll(source.getServer());
        all.forEach(action);

        // With no NPC loaded, report that instead of a zero count.
        int count = all.size();
        reply(source, count == 0 ? NO_NPC : doneMessage.formatted(count));
        return count;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> brain() {
        var brain = Commands.literal("brain")
                .requires(OPERATOR)
                .then(Commands.literal("next").executes(DevCommands::runBrainNext))
                .then(Commands.literal("odds").executes(DevCommands::runBrainOdds));
        brain.then(nudge());
        brain.then(lines());
        brain.then(respawn());
        brain.then(plan());
        brain.then(Commands.literal("informant").executes(DevCommands::runInformant));

        var does = Commands.literal("do");
        DEV_ACTIONS.forEach((name, build) ->
                does.then(Commands.literal(name).executes(context -> runDo(context, name, build))));
        brain.then(does);

        brain.then(set());
        return brain;
    }

    // "brain informant": sends him after whoever typed it, without waiting for the dice.
    private static int runInformant(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (InformantSpy.send(source.getServer(), source.getPlayerOrException()).isEmpty()) {
            fail(source, "No informant: he needs the regime, no other visit out, and a good spot.");
            return 0;
        }
        reply(source, "The informant is out.");
        return Command.SINGLE_SUCCESS;
    }

    // "brain nudge <delta>": runs the same path as an AI suggestion, for the player who typed it.
    private static LiteralArgumentBuilder<CommandSourceStack> nudge() {
        return Commands.literal("nudge")
                .then(Commands.argument(NUDGE_ARG, IntegerArgumentType.integer(MIN_NUDGE, MAX_NUDGE))
                        .executes(DevCommands::runNudge));
    }

    // Applies the nudge through the bridge's nudger, so the caps and the refusal reasons are the real ones.
    private static int runNudge(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        UUID playerId = playerId(source);
        int delta = IntegerArgumentType.getInteger(context, NUDGE_ARG);

        // The nudger exists only while the bridge runs, so the operator is told when it is off.
        Optional<RelationshipNudger> nudger = BridgeLifecycle.nudger();
        if (nudger.isEmpty()) {
            fail(source, "Nudge refused: bridge is off.");
            return 0;
        }
        RelationshipNudges.Result result = nudger.get().suggest(playerId, delta, DEV_NUDGE_REASON);
        if (result instanceof RelationshipNudges.Applied applied) {
            reply(source, "Nudge applied: " + applied.delta());
            return 1;
        }
        String reason = ((RelationshipNudges.Rejected) result).reason().wire();
        fail(source, "Nudge refused: " + reason);
        return 0;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> lines() {
        return Commands.literal("lines").then(Commands.literal("clear").executes(DevCommands::runLinesClear));
    }

    private static int runLinesClear(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        // The lines exist only while the bridge runs, so the operator is told when they do not.
        Optional<NpcLines> lines = BridgeLifecycle.lines();
        if (lines.isEmpty()) {
            fail(source, "Clear refused: bridge is off.");
            return 0;
        }
        int cleared = lines.get().clear();
        reply(source, "Cleared " + cleared + " line pools.");
        return cleared;
    }

    // "brain respawn now": brings him back at once when he is dead and waiting. Same path as the timed check.
    private static LiteralArgumentBuilder<CommandSourceStack> respawn() {
        return Commands.literal("respawn").then(Commands.literal("now").executes(DevCommands::runRespawnNow));
    }

    private static int runRespawnNow(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        if (!NpcRespawn.isPending(server)) {
            reply(source, "No respawn pending.");
            return 0;
        }

        // Fails only when no safe spot exists yet: the plan stays pending and the timed check retries it.
        if (!NpcRespawn.respawnNow(server)) {
            fail(source, "Respawn failed: no safe spot yet. It retries every second.");
            return 0;
        }
        reply(source, "Respawned him.");
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> set() {
        var set = Commands.literal("set")
                .then(Commands.literal("ambition").then(valueArgument(DevCommands::runSetAmbition)))
                .then(Commands.literal("independence").then(valueArgument(DevCommands::runSetIndependence)))
                .then(Commands.literal("affinity").then(valueArgument(DevCommands::runSetAffinity)))
                .then(Commands.literal("speed").then(speedArgument()));

        // One literal per mood, phase, stance and scheme, named as on the wire: "brain set mood calm".
        return set.then(enumLiterals("mood", Mood.values(), DevCommands::runSetMood))
                .then(enumLiterals("phase", Phase.values(), DevCommands::runSetPhase))
                .then(enumLiterals("stance", Stance.values(), DevCommands::runSetStance))
                .then(enumLiterals("scheme", Scheme.values(), DevCommands::runSetScheme));
    }

    private static <E extends Enum<E>> LiteralArgumentBuilder<CommandSourceStack> enumLiterals(
            String name, E[] values, EnumRun<E> run) {
        var literal = Commands.literal(name);
        for (E value : values) {
            literal.then(Commands.literal(Wire.name(value)).executes(context -> run.run(context, value)));
        }
        return literal;
    }

    // Sets the typing player's stance on his plan, with no streak. Written to the saved relationships.
    private static int runSetStance(CommandContext<CommandSourceStack> context, Stance value)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        UUID playerId = playerId(source);
        StoryData data = StoryData.get(source.getServer());
        // Keeps the answer time: resetting the stance must not reset the one-hour independence cooldown.
        long answeredTick = data.relationships().commitmentOf(playerId).answeredTick();
        data.setCommitment(playerId, new Commitment(value, 0, answeredTick));
        reply(source, "Stance is now " + Wire.name(data.stanceOf(playerId)) + ".");
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> plan() {
        return Commands.literal("plan")
                .executes(DevCommands::runPlanShow)
                .then(Commands.literal("target")
                        .then(Commands.literal("here").executes(DevCommands::runPlanTargetHere)));
    }

    private static int runPlanShow(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Optional<Plan> plan = StoryData.get(source.getServer()).plan();
        reply(source, plan.map(DevCommands::describePlan)
                .orElse("Plan: none yet, it is made when he finds a village."));
        return 1;
    }

    private static String describePlan(Plan plan) {
        String target = plan.target().map(spot -> spot.x() + ", " + spot.z()).orElse("none");
        return "Plan: scheme " + Wire.name(plan.scheme()) + ", target " + target + ", locked " + plan.locked() + ".";
    }

    // Aims his plan at the block you stand on. Dev only: it replaces a target, which real play never does.
    private static int runPlanTargetHere(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        var player = source.getPlayerOrException();
        StoryData data = StoryData.get(source.getServer());
        Plan plan = data.ensurePlan(StoryData.planSeed(source.getServer()));
        BlockPos at = player.blockPosition();
        data.setPlan(PlanRules.forceTarget(plan, at.getX(), at.getZ()));
        reply(source, "Plan target is now " + at.getX() + ", " + at.getZ() + ".");
        return 1;
    }

    // Sets the scheme of his plan, even when it is locked. Dev only: creates the plan when there is none yet.
    private static int runSetScheme(CommandContext<CommandSourceStack> context, Scheme value) {
        MinecraftServer server = context.getSource().getServer();
        StoryData data = StoryData.get(server);
        Plan plan = data.ensurePlan(StoryData.planSeed(server));
        data.setPlan(PlanRules.forceScheme(plan, value));
        reply(context.getSource(), "Scheme is now " + Wire.name(value) + ".");
        return 1;
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> valueArgument(
            Command<CommandSourceStack> action) {
        return Commands.argument(VALUE_ARG, IntegerArgumentType.integer(MIN_DEV_VALUE, MAX_DEV_VALUE))
                .executes(action);
    }

    // Story seconds per real second, 1 to 600: "set speed 60" makes one real minute an hour of story.
    private static RequiredArgumentBuilder<CommandSourceStack, Integer> speedArgument() {
        return Commands.argument(VALUE_ARG, IntegerArgumentType.integer(StorySpeed.REAL_TIME, StorySpeed.MAX))
                .executes(context -> {
                    StorySpeed.set(IntegerArgumentType.getInteger(context, VALUE_ARG));
                    reply(context.getSource(), "Story speed is x" + StorySpeed.get() + " until the next restart.");
                    return 1;
                });
    }

    // Sets ambition in the saved story. Works even with no NPC spawned.
    private static int runSetAmbition(CommandContext<CommandSourceStack> context) {
        MinecraftServer server = context.getSource().getServer();
        StoryData data = StoryData.get(server);
        data.setAmbition(IntegerArgumentType.getInteger(context, VALUE_ARG), StoryData.personality(server));
        StoryProgress progress = data.progress();
        reply(context.getSource(), "Ambition is now " + (int) progress.ambition() + " (" + progress.phase() + ").");
        return 1;
    }

    // Sets independence in the saved story. Works even with no NPC spawned.
    private static int runSetIndependence(CommandContext<CommandSourceStack> context) {
        StoryData data = StoryData.get(context.getSource().getServer());
        data.setIndependence(IntegerArgumentType.getInteger(context, VALUE_ARG));
        reply(context.getSource(), "Independence is now " + data.relationships().independence() + ".");
        return 1;
    }

    // Sets the typing player's affinity exactly, skipping the AI limits, so testing can jump to any value.
    private static int runSetAffinity(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        UUID playerId = playerId(source);
        StoryData data = StoryData.get(source.getServer());
        int value = IntegerArgumentType.getInteger(context, VALUE_ARG);

        // Written straight to the saved relationships, not through the nudger, so no cap applies.
        data.setRelationships(data.relationships().withAffinity(playerId, value));
        reply(source, "Affinity is now " + data.relationships().affinityOf(playerId) + ".");
        return 1;
    }

    // Puts him straight in a phase and resets the ratchet, so testing can go back. Works even with no NPC spawned.
    private static int runSetPhase(CommandContext<CommandSourceStack> context, Phase phase) {
        MinecraftServer server = context.getSource().getServer();
        StoryData data = StoryData.get(server);
        data.setPhase(phase, StoryData.personality(server));

        StoryProgress progress = data.progress();
        reply(context.getSource(),
                "Phase is now " + progress.phase() + " (ambition " + (int) progress.ambition() + ").");
        return 1;
    }

    private static int runBrainNext(CommandContext<CommandSourceStack> context) {
        return forEachNpc(context.getSource(), MachiavillagerEntity::forceDecision,
                "Forced a new decision for %d Machiavillager(s).");
    }

    private static int runBrainOdds(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        List<MachiavillagerEntity> all = MachiavillagerLookup.findAll(source.getServer());
        if (all.isEmpty()) {
            reply(source, NO_NPC);
            return 0;
        }
        for (MachiavillagerEntity npc : all) {
            reply(source, "Odds: " + npc.describeOdds());
        }
        return all.size();
    }

    private static int runDo(
            CommandContext<CommandSourceStack> context, String name, Function<UUID, NpcAction> build)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();

        // Fails early from the console: only a player has a target to aim at.
        UUID playerId = playerId(source);
        NpcAction action = build.apply(playerId);

        return forEachNpc(source, npc -> npc.forceAction(action),
                "Forced " + name + " on %d Machiavillager(s).");
    }

    // Sets his mood on every loaded Machiavillager. The next decision already uses it.
    private static int runSetMood(CommandContext<CommandSourceStack> context, Mood mood) {
        return forEachNpc(context.getSource(), npc -> npc.setMood(mood),
                "Mood is now " + mood + " for %d Machiavillager(s).");
    }
}
