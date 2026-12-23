package io.github.luneto10.machiavillager.minecraft.comeback;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.comeback.ComebackRules.Part;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Each player's way back, saved with the world. Server thread only. */
public final class ComebackData extends SavedData {

    /**
     * One player's way back.
     *
     * @param owed what is still to be brought; empty when no price is open
     * @param accepted whether they took the price; until then it is only named
     * @param due the game tick an accepted price runs out, or a named one is forgotten
     * @param next the game tick from which he names another price
     * @param last the index of the price last named, -1 before the first
     * @param returns how many times they were taken back
     * @param deserter whether they were once his, which makes the price the lighter one
     */
    public record State(
            List<Part> owed, boolean accepted, long due, long next, int last, int returns, boolean deserter) {
        static final State NONE = new State(List.of(), false, 0, 0, -1, 0, false);
    }

    private static final Codec<Part> PART_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.fieldOf("item").forGetter(Part::item),
                    Codec.INT.fieldOf("count").forGetter(Part::count))
            .apply(instance, Part::new));

    private static final Codec<State> STATE_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    PART_CODEC.listOf().fieldOf("owed").forGetter(State::owed),
                    Codec.BOOL.fieldOf("accepted").forGetter(State::accepted),
                    Codec.LONG.fieldOf("due").forGetter(State::due),
                    Codec.LONG.fieldOf("next").forGetter(State::next),
                    Codec.INT.fieldOf("last").forGetter(State::last),
                    Codec.INT.fieldOf("returns").forGetter(State::returns),
                    Codec.BOOL.fieldOf("deserter").forGetter(State::deserter))
            .apply(instance, State::new));

    static final Codec<ComebackData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.unboundedMap(UUIDUtil.STRING_CODEC, STATE_CODEC)
                            .optionalFieldOf("players", Map.of())
                            .forGetter(data -> data.players))
            .apply(instance, ComebackData::new));

    private static final SavedDataType<ComebackData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, "comeback"), ComebackData::new, CODEC, null);

    private final Map<UUID, State> players = new HashMap<>();

    public ComebackData() {}

    private ComebackData(Map<UUID, State> saved) {
        players.putAll(saved);
    }

    public static ComebackData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public State of(UUID player) {
        return players.getOrDefault(player, State.NONE);
    }

    Map<UUID, State> all() {
        return Map.copyOf(players);
    }

    void put(UUID player, State state) {
        players.put(player, state);
        setDirty();
    }

    /** Remembers that this player was once his. */
    public void markDeserter(UUID player) {
        State state = of(player);
        put(player, new State(
                state.owed(), state.accepted(), state.due(), state.next(), state.last(), state.returns(), true));
    }

    /** Forgets every way back: the world's memory was wiped. */
    public void forget() {
        players.clear();
        setDirty();
    }
}
