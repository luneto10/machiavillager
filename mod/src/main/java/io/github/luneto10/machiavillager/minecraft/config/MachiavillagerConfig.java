package io.github.luneto10.machiavillager.minecraft.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.luneto10.machiavillager.Machiavillager;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import net.fabricmc.loader.api.FabricLoader;

/**
 * The player's settings, read from config/machiavillager.json. Common code: the integrated server reads the same
 * values as the client. A missing or broken file keeps the defaults, so the game always starts.
 */
public final class MachiavillagerConfig {
    static final String FILE_NAME = "machiavillager.json";
    private static final String LANGUAGE = "language";
    private static final String PROFANITY = "profanity";

    private static volatile NpcLanguage language = NpcLanguage.ENGLISH;
    private static volatile Profanity profanity = Profanity.MILD;

    private MachiavillagerConfig() {}

    public static NpcLanguage language() {
        return language;
    }

    public static Profanity profanity() {
        return profanity;
    }

    public static void setLanguage(NpcLanguage value) {
        language = Objects.requireNonNull(value, "language");
    }

    public static void setProfanity(Profanity value) {
        profanity = Objects.requireNonNull(value, "profanity");
    }

    /** Reads the file in the game's config folder. Call once at mod start. */
    public static void load() {
        load(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME));
    }

    /** Writes the current values to the game's config folder. */
    public static void save() {
        save(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME));
    }

    static void load(Path file) {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            apply(Files.readString(file));
        } catch (IOException unreadable) {
            Machiavillager.LOGGER.warn("Config: could not read {}, using defaults", file, unreadable);
        }
    }

    static void save(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, toJson(language, profanity));
        } catch (IOException unwritable) {
            Machiavillager.LOGGER.error("Config: could not write {}", file, unwritable);
        }
    }

    // A broken file is logged and the current values stay. Both values are read before either is set.
    static void apply(String json) {
        JsonObject object;
        try {
            object = JsonParser.parseString(json).getAsJsonObject();
        } catch (RuntimeException broken) {
            Machiavillager.LOGGER.warn("Config: broken machiavillager.json, using defaults ({})", broken.getMessage());
            return;
        }
        NpcLanguage readLanguage = NpcLanguage.fromTag(text(object, LANGUAGE, NpcLanguage.ENGLISH.tag()));
        Profanity readProfanity = Profanity.fromWire(text(object, PROFANITY, Profanity.MILD.wire()));
        language = readLanguage;
        profanity = readProfanity;
    }

    private static String text(JsonObject object, String key, String fallback) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : fallback;
    }

    /** The file's content for the given values. Public for the tests; the save path uses it. */
    static String toJson(NpcLanguage language, Profanity profanity) {
        JsonObject object = new JsonObject();
        object.addProperty(LANGUAGE, language.tag());
        object.addProperty(PROFANITY, profanity.wire());
        return new GsonBuilder().setPrettyPrinting().create().toJson(object) + System.lineSeparator();
    }
}
