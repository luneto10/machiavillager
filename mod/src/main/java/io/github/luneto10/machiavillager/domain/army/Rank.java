package io.github.luneto10.machiavillager.domain.army;

import java.util.Optional;

/** The rank of a recruited villager. The wire and save name is the lowercase enum name. */
public enum Rank {
    // Health and attack damage grow with rank, and every rank stays well below the Machiavillager himself.
    WORKER(20.0, 1.0),
    SOLDIER(60.0, 5.0),
    SECRET_POLICE(70.0, 6.0),
    OFFICER(100.0, 8.0);

    private final double maxHealth;
    private final double attackDamage;

    Rank(double maxHealth, double attackDamage) {
        this.maxHealth = maxHealth;
        this.attackDamage = attackDamage;
    }

    /** The health points of this rank, 20 being a player's. */
    public double maxHealth() {
        return maxHealth;
    }

    /** The damage of one hit of this rank. */
    public double attackDamage() {
        return attackDamage;
    }

    /** The saved name, such as "secret_police". */
    public String id() {
        return name().toLowerCase();
    }

    /** The rank with this saved name, or empty when none has it. */
    public static Optional<Rank> fromId(String id) {
        for (Rank rank : values()) {
            if (rank.id().equals(id)) {
                return Optional.of(rank);
            }
        }
        return Optional.empty();
    }
}
