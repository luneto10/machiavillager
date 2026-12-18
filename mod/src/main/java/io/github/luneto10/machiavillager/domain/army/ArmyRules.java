package io.github.luneto10.machiavillager.domain.army;

/** How big the army may grow. Pure rules: counting the soldiers in the world is the adapter's job. */
public final class ArmyRules {
    /** The most soldiers at once, kept low so the army never costs the server noticeable ticks. */
    public static final int MAX_SOLDIERS = 12;

    private ArmyRules() {}

    /** Whether one more villager may be recruited when this many soldiers already serve. */
    public static boolean canRecruit(int soldiers) {
        return soldiers < MAX_SOLDIERS;
    }
}
