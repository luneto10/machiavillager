package io.github.luneto10.machiavillager.domain.army;

import java.util.Optional;

/** The rank of a recruited villager. The wire and save name is the lowercase enum name. */
public enum Rank {
    WORKER(false),
    SOLDIER(true),
    SECRET_POLICE(true),
    OFFICER(true);

    private final boolean fights;

    Rank(boolean fights) {
        this.fights = fights;
    }

    /** Whether this rank defends the army. A worker only follows and strolls. */
    public boolean fights() {
        return fights;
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
