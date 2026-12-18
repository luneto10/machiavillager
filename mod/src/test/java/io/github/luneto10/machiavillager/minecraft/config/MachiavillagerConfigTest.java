package io.github.luneto10.machiavillager.minecraft.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MachiavillagerConfigTest {

    @TempDir
    Path folder;

    @BeforeEach
    void startFromDefaults() {
        MachiavillagerConfig.setLanguage(NpcLanguage.ENGLISH);
        MachiavillagerConfig.setProfanity(Profanity.MILD);
    }

    @Test
    void emptyFile_defaultsToEnglishAndMildProfanity() {
        MachiavillagerConfig.apply("{}");

        assertEquals(NpcLanguage.ENGLISH, MachiavillagerConfig.language());
        assertEquals(Profanity.MILD, MachiavillagerConfig.profanity());
    }

    @Test
    void parsesPortugueseAndFullProfanity() {
        MachiavillagerConfig.apply("{\"language\":\"pt-BR\",\"profanity\":\"full\"}");

        assertEquals(NpcLanguage.PORTUGUESE_BR, MachiavillagerConfig.language());
        assertEquals(Profanity.FULL, MachiavillagerConfig.profanity());
    }

    @Test
    void unknownValues_fallBackToDefaults() {
        MachiavillagerConfig.apply("{\"language\":\"fr\",\"profanity\":\"loud\"}");

        assertEquals(NpcLanguage.ENGLISH, MachiavillagerConfig.language());
        assertEquals(Profanity.MILD, MachiavillagerConfig.profanity());
    }

    @Test
    void brokenFile_keepsTheCurrentValues() {
        MachiavillagerConfig.setLanguage(NpcLanguage.PORTUGUESE_BR);

        MachiavillagerConfig.apply("{not json");

        assertEquals(NpcLanguage.PORTUGUESE_BR, MachiavillagerConfig.language());
    }

    @Test
    void savedFile_loadsBackTheSameValues() {
        Path file = folder.resolve("machiavillager.json");
        MachiavillagerConfig.setLanguage(NpcLanguage.PORTUGUESE_BR);
        MachiavillagerConfig.setProfanity(Profanity.OFF);
        MachiavillagerConfig.save(file);

        MachiavillagerConfig.setLanguage(NpcLanguage.ENGLISH);
        MachiavillagerConfig.setProfanity(Profanity.MILD);
        MachiavillagerConfig.load(file);

        assertEquals(NpcLanguage.PORTUGUESE_BR, MachiavillagerConfig.language());
        assertEquals(Profanity.OFF, MachiavillagerConfig.profanity());
    }

    @Test
    void missingFile_keepsTheDefaults() {
        MachiavillagerConfig.load(folder.resolve("missing.json"));

        assertEquals(NpcLanguage.ENGLISH, MachiavillagerConfig.language());
    }
}
