package io.github.luneto10.machiavillager.domain.language;

/** How much the NPC swears. The wire value is the lowercase name. */
public enum Profanity {
    OFF,
    MILD,
    FULL;

    public String wire() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The level with this wire value, or MILD when the value is unknown. */
    public static Profanity fromWire(String wire) {
        for (Profanity level : values()) {
            if (level.wire().equals(wire)) {
                return level;
            }
        }
        return MILD;
    }
}
