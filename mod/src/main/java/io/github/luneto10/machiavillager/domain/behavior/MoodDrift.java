package io.github.luneto10.machiavillager.domain.behavior;

import java.util.Objects;

/**
 * His mood and how it moves by itself: repeated offences irritate him, irritation wears off, and a long time
 * with nobody paying attention bores him. Times are game ticks. Pure Java: no Minecraft imports.
 */
public final class MoodDrift {
    /** Two offences this close together irritate him: 2 minutes. */
    public static final long REPEAT_OFFENCE_TICKS = 2_400;
    /** Irritation with no new offence wears off after 3 minutes. */
    public static final long CALMS_AFTER_TICKS = 3_600;
    /** Calm with no contact from anyone turns into boredom after 5 minutes. */
    public static final long BORED_AFTER_TICKS = 6_000;

    private static final long NEVER = -1;

    private Mood mood = Mood.CALM;
    private long lastContact = NEVER;
    private long lastOffence = NEVER;
    // A mood set from outside (a meeting, a dev command) starts its clock on the next tick.
    private boolean restart = true;

    public Mood mood() {
        return mood;
    }

    /** Sets the mood from outside; it then drifts like any other. */
    public void set(Mood mood) {
        this.mood = Objects.requireNonNull(mood, "mood");
        restart = true;
    }

    /** Someone paid attention to him: a chat line, a click, a gift, a kind word. It ends boredom. */
    public void contact(long now) {
        lastContact = now;
        if (mood == Mood.BORED) {
            mood = Mood.CALM;
        }
    }

    /** Someone hit or offended him. Once is forgiven by the mood; twice in a short while is not. */
    public void offended(long now) {
        boolean again = lastOffence != NEVER && now - lastOffence <= REPEAT_OFFENCE_TICKS;
        contact(now);
        lastOffence = now;
        if (again) {
            mood = Mood.IRRITATED;
        }
    }

    /** Lets time pass. Call once per server tick. */
    public void tick(long now) {
        if (restart) {
            restart = false;
            lastContact = now;
            if (mood == Mood.IRRITATED) {
                lastOffence = now;
            }
        }
        if (mood == Mood.IRRITATED && now - lastOffence >= CALMS_AFTER_TICKS) {
            mood = Mood.CALM;
            lastContact = now;
        } else if (mood == Mood.CALM && now - lastContact >= BORED_AFTER_TICKS) {
            mood = Mood.BORED;
        }
    }
}
