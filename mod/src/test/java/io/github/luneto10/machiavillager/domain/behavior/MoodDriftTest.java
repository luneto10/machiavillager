package io.github.luneto10.machiavillager.domain.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MoodDriftTest {
    private static final long START = 1_000;

    private static MoodDrift started() {
        MoodDrift drift = new MoodDrift();
        drift.tick(START);
        return drift;
    }

    @Test
    void getsBoredOnlyAfterFiveQuietMinutes() {
        MoodDrift drift = started();
        drift.tick(START + MoodDrift.BORED_AFTER_TICKS - 1);
        assertEquals(Mood.CALM, drift.mood());
        drift.tick(START + MoodDrift.BORED_AFTER_TICKS);
        assertEquals(Mood.BORED, drift.mood());
    }

    @Test
    void contactEndsBoredomAtOnce() {
        MoodDrift drift = started();
        drift.tick(START + MoodDrift.BORED_AFTER_TICKS);
        drift.contact(START + MoodDrift.BORED_AFTER_TICKS + 1);
        assertEquals(Mood.CALM, drift.mood());
    }

    @Test
    void twoCloseOffencesIrritateAndOneDoesNot() {
        MoodDrift drift = started();
        drift.offended(START);
        assertEquals(Mood.CALM, drift.mood());
        drift.offended(START + MoodDrift.REPEAT_OFFENCE_TICKS);
        assertEquals(Mood.IRRITATED, drift.mood());
    }

    @Test
    void farApartOffencesDoNotAddUp() {
        MoodDrift drift = started();
        drift.offended(START);
        drift.offended(START + MoodDrift.REPEAT_OFFENCE_TICKS + 1);
        assertEquals(Mood.CALM, drift.mood());
    }

    @Test
    void irritationWearsOffEvenWhenSetFromOutside() {
        MoodDrift drift = started();
        drift.set(Mood.IRRITATED);
        drift.tick(START);
        drift.tick(START + MoodDrift.CALMS_AFTER_TICKS - 1);
        assertEquals(Mood.IRRITATED, drift.mood());
        drift.tick(START + MoodDrift.CALMS_AFTER_TICKS);
        assertEquals(Mood.CALM, drift.mood());
    }
}
