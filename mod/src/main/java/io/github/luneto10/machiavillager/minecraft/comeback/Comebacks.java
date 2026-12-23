package io.github.luneto10.machiavillager.minecraft.comeback;

import io.github.luneto10.machiavillager.domain.comeback.ComebackRules;
import io.github.luneto10.machiavillager.domain.comeback.ComebackRules.Part;
import io.github.luneto10.machiavillager.domain.comeback.ComebackSpeech;
import io.github.luneto10.machiavillager.domain.comeback.ComebackWords;
import io.github.luneto10.machiavillager.domain.debt.DebtRules;
import io.github.luneto10.machiavillager.domain.faction.Faction;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Phrase;
import io.github.luneto10.machiavillager.domain.story.Phase;
import io.github.luneto10.machiavillager.minecraft.debt.DebtItems;
import io.github.luneto10.machiavillager.minecraft.meeting.Tellings;
import io.github.luneto10.machiavillager.minecraft.npc.NpcSpeech;
import io.github.luneto10.machiavillager.minecraft.story.StoryData;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * The way back into his favour. A player in the Resistance asks in chat, he calls them in and names a price, they
 * answer yes or no, and bring it to him before the deadline. The game decides all of it; no model is asked.
 */
public final class Comebacks {
    private static final int CHECK_EVERY_TICKS = 20;

    private Comebacks() {}

    /** Hooks the chat and the deadlines. Call once from the entrypoint. */
    public static void register() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, bound) -> {
            if (bound.chatType().is(ChatType.CHAT)) {
                String text = message.signedContent();
                sender.level().getServer().execute(() -> hear(sender, text));
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % CHECK_EVERY_TICKS == 0) {
                lapse(server);
            }
        });
    }

    /** One chat line: an ask for a way back, or the answer to a named price. Server thread only. */
    public static void hear(ServerPlayer player, String text) {
        MinecraftServer server = player.level().getServer();
        ComebackData data = ComebackData.get(server);
        UUID id = player.getUUID();
        ComebackData.State state = data.of(id);
        long now = server.overworld().getGameTime();

        if (!state.owed().isEmpty()) {
            if (!state.accepted() && ComebackWords.accepts(text)) {
                int days = state.deserter() ? ComebackRules.DESERTER_DAYS : ComebackRules.REBEL_DAYS;
                data.put(id, new ComebackData.State(state.owed(), true, now + days * DebtRules.TICKS_PER_DAY,
                        state.next(), state.last(), state.returns(), state.deserter()));
                tell(server, player, ComebackSpeech.ACCEPTED);
            } else if (!state.accepted() && ComebackWords.refuses(text)) {
                close(data, id, state, now);
                tell(server, player, ComebackSpeech.REFUSED);
            }
            return;
        }
        if (ComebackWords.asks(text) && mayAsk(server, id, state, now)) {
            offer(server, player);
        }
    }

    private static boolean mayAsk(MinecraftServer server, UUID id, ComebackData.State state, long now) {
        StoryData story = StoryData.get(server);
        Phase phase = story.progress().phase();
        return (phase == Phase.REGIME || phase == Phase.WAR)
                && story.standingOf(id) == Faction.RESISTANCE
                && now >= state.next();
    }

    // He calls them in; the price is drawn as he says it.
    private static void offer(MinecraftServer server, ServerPlayer player) {
        UUID id = player.getUUID();
        Tellings.add(server, id, () -> ComebackData.get(server).of(id).owed().isEmpty(), Comebacks::name);
    }

    private static List<String> name(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        ComebackData data = ComebackData.get(server);
        UUID id = player.getUUID();
        ComebackData.State state = data.of(id);
        boolean deserter = state.deserter() || StoryData.get(server).factionOf(id) == Faction.LOYAL;
        int pick = ComebackRules.draw(deserter, state.last(), player.getRandom()::nextInt);
        List<Part> price = ComebackRules.price(deserter, pick, state.returns());
        long now = server.overworld().getGameTime();
        data.put(id, new ComebackData.State(
                price, false, now + DebtRules.TICKS_PER_DAY, state.next(), pick, state.returns(), deserter));
        return ComebackSpeech.offer(language(server), player.getPlainTextName(), deserter, price);
    }

    /** Takes a held item toward an accepted price. False, with nothing taken, when it is not part of one. */
    public static boolean pay(Entity machi, ServerPlayer player, ItemStack held) {
        MinecraftServer server = player.level().getServer();
        ComebackData data = ComebackData.get(server);
        UUID id = player.getUUID();
        ComebackData.State state = data.of(id);
        String item = DebtItems.idOf(held.getItem());
        if (!state.accepted() || held.isEmpty() || state.owed().stream().noneMatch(part -> part.item().equals(item))) {
            return false;
        }

        List<Part> left = new ArrayList<>();
        for (Part part : state.owed()) {
            if (!part.item().equals(item)) {
                left.add(part);
                continue;
            }
            int taken = Math.min(part.count(), held.getCount());
            held.consume(taken, player);
            if (part.count() > taken) {
                left.add(new Part(item, part.count() - taken));
            }
        }
        if (left.isEmpty()) {
            takeBack(machi, player, data, state);
        } else {
            data.put(id, new ComebackData.State(left, true, state.due(), state.next(), state.last(),
                    state.returns(), state.deserter()));
            NpcSpeech.say(machi, new Phrase("Still to bring: %s.", "Ainda falta: %s.")
                    .with(ComebackSpeech.words(language(server), left))
                    .in(language(server)));
        }
        return true;
    }

    private static void takeBack(Entity machi, ServerPlayer player, ComebackData data, ComebackData.State state) {
        MinecraftServer server = player.level().getServer();
        StoryData.get(server).setFaction(player.getUUID(), Faction.LOYAL);
        data.put(player.getUUID(), new ComebackData.State(
                List.of(), false, 0, state.next(), state.last(), state.returns() + 1, false));
        NpcSpeech.say(machi, ComebackSpeech.TAKEN_BACK.with(player.getPlainTextName()).in(language(server)));
    }

    // A price that ran out is gone, with whatever was already brought.
    private static void lapse(MinecraftServer server) {
        ComebackData data = ComebackData.get(server);
        long now = server.overworld().getGameTime();
        data.all().forEach((id, state) -> {
            if (state.owed().isEmpty() || now < state.due()) {
                return;
            }
            close(data, id, state, now);
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (state.accepted() && player != null) {
                tell(server, player, ComebackSpeech.LAPSED);
            }
        });
    }

    private static void close(ComebackData data, UUID id, ComebackData.State state, long now) {
        data.put(id, new ComebackData.State(List.of(), false, 0,
                now + ComebackRules.RETRY_DAYS * DebtRules.TICKS_PER_DAY, state.last(), state.returns(),
                state.deserter()));
    }

    private static NpcLanguage language(MinecraftServer server) {
        return StoryData.get(server).npcLanguage().orElse(NpcLanguage.ENGLISH);
    }

    private static void tell(MinecraftServer server, ServerPlayer player, Phrase line) {
        player.sendSystemMessage(Component.literal("<Machiavillager> " + line.in(language(server))));
    }
}
