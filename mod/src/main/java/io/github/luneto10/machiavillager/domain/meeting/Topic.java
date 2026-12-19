package io.github.luneto10.machiavillager.domain.meeting;

/** One part of a summoned meeting, in the order it is spoken. */
public enum Topic {
    /** Greeting. */
    OPENING,
    /** What he is up to; depends on the story phase. */
    STATUS,
    /** The village he found. */
    VILLAGE,
    /** He talks badly about one player he has low feelings for, named in the meeting. */
    GOSSIP,
    /** He charges the player for the emeralds they still owe him. */
    DEBT,
    /** He asks the player for a new request: an item, and how many of it. Never with a debt. */
    REQUEST,
    /** How he feels about you. */
    BOND,
    /** That he needs nobody. */
    INDEPENDENCE,
    /** The closing question: he asks where the player stands, and waits for one reply. */
    QUESTION,
    /** The meeting is over. */
    CLOSING,
    /** A piece of his secret story, in the place of the status. Only in a confession meeting. */
    CONFESSION,
    /** A short odd story from his past, in the place of the status. */
    ANECDOTE,
    /** He brags about the empire, in the place of the status. */
    GLOAT,
    /** He questions the player, in the place of the status. */
    INTERROGATION,
    /** He announces a new law, in the place of the status. */
    DECREE,
    /** He offers a deal in words, in the place of the status. */
    BARGAIN
}
