package io.github.luneto10.machiavillager.domain.army;

/** The rule for a soldier's name, so a bad one from the backend never reaches the world. */
public final class SoldierNames {
    /** The most characters a name may have; the backend cuts its names to the same limit. */
    public static final int MAX_LENGTH = 24;

    private SoldierNames() {}

    /** Whether the name is 1 to {@link #MAX_LENGTH} characters, has no control character and is not only spaces. */
    public static boolean valid(String name) {
        if (name == null || name.isBlank() || name.length() > MAX_LENGTH) {
            return false;
        }
        return name.chars().noneMatch(Character::isISOControl);
    }
}
