package io.github.luneto10.machiavillager.domain.behavior;

/** Where a player stands on his plan. Wire names (see Wire): undecided, ally, dissident. */
public enum Stance {
    /** Has not taken a side yet. */
    UNDECIDED,
    /** Backs his plan. */
    ALLY,
    /** Opposes his plan. */
    DISSIDENT
}
