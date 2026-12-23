package io.github.luneto10.machiavillager.minecraft.gazette;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.Wire;
import io.github.luneto10.machiavillager.domain.bridge.GazetteSection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The latest edition and the blocks the mod placed for it, saved with the world. Server thread only. */
public final class GazetteData extends SavedData {

    /** One edition as the backend sent it. */
    public record Edition(int day, int number, List<GazetteSection> sections) {}

    private static final Codec<GazetteSection> SECTION_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING
                            .xmap(
                                    name -> Wire.parse(GazetteSection.Kind.class, name)
                                            .orElse(GazetteSection.Kind.FRONT),
                                    Wire::name)
                            .fieldOf("kind")
                            .forGetter(GazetteSection::kind),
                    Codec.STRING.fieldOf("text").forGetter(GazetteSection::text))
            .apply(instance, GazetteSection::new));

    private static final Codec<Edition> EDITION_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.INT.fieldOf("day").forGetter(Edition::day),
                    Codec.INT.fieldOf("number").forGetter(Edition::number),
                    SECTION_CODEC.listOf().fieldOf("sections").forGetter(Edition::sections))
            .apply(instance, Edition::new));

    static final Codec<GazetteData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    EDITION_CODEC.optionalFieldOf("edition").forGetter(data -> Optional.ofNullable(data.edition)),
                    Codec.BOOL.optionalFieldOf("waiting", false).forGetter(data -> data.waiting),
                    BlockPos.CODEC.optionalFieldOf("lectern").forGetter(data -> Optional.ofNullable(data.lectern)),
                    BlockPos.CODEC.optionalFieldOf("sign").forGetter(data -> Optional.ofNullable(data.sign)))
            .apply(instance, GazetteData::new));

    private static final SavedDataType<GazetteData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Machiavillager.MOD_ID, "gazette"), GazetteData::new, CODEC, null);

    private Edition edition;
    // True from a new edition until it is on the lectern: the village may not be loaded when it arrives.
    private boolean waiting;
    private BlockPos lectern;
    private BlockPos sign;

    public GazetteData() {}

    private GazetteData(
            Optional<Edition> edition, boolean waiting, Optional<BlockPos> lectern, Optional<BlockPos> sign) {
        this.edition = edition.orElse(null);
        this.waiting = waiting;
        this.lectern = lectern.orElse(null);
        this.sign = sign.orElse(null);
    }

    public static GazetteData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public Optional<Edition> edition() {
        return Optional.ofNullable(edition);
    }

    public boolean waiting() {
        return waiting;
    }

    public Optional<BlockPos> lectern() {
        return Optional.ofNullable(lectern);
    }

    public Optional<BlockPos> sign() {
        return Optional.ofNullable(sign);
    }

    /** Replaces the edition; it goes on the lectern as soon as the village is loaded. */
    public void publish(Edition latest) {
        edition = Objects.requireNonNull(latest, "latest");
        waiting = true;
        setDirty();
    }

    /** Remembers where the paper now sits. */
    void placed(BlockPos lecternAt, BlockPos signAt) {
        lectern = lecternAt;
        sign = signAt;
        waiting = false;
        setDirty();
    }

    /** Forgets the edition but not the blocks, so the next one reuses them. */
    public void forget() {
        edition = null;
        waiting = false;
        setDirty();
    }
}
