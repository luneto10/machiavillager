package io.github.luneto10.machiavillager.domain.scepter;

import java.util.UUID;

/**
 * Who holds the Scepter. The holder is a player, or null when the Machiavillager himself rules. A player's reign is
 * borrowed: it ends on its own, sooner the more rebels the Machiavillager has conscripted meanwhile. Immutable: every
 * change returns a new throne.
 *
 * @param holder the player who holds the Scepter, or null when the Machiavillager does
 * @param sinceTick the game time when the holder took it
 */
public record Throne(UUID holder, long sinceTick) {
    /** How long a player may rule before the army deserts, two game days. */
    public static final long REIGN_TICKS = 2 * 24_000L;

    /** Each rebel soldier the Machiavillager conscripts under a player's reign cuts this much from it, two minutes. */
    public static final long REBEL_BITE_TICKS = 2 * 60 * 20L;

    /** A reign never gets shorter than this, five minutes, however many rebels there are. */
    public static final long MIN_REIGN_TICKS = 5 * 60 * 20L;

    /** The throne at the start: the Machiavillager rules. */
    public static Throne machiavillager() {
        return new Throne(null, 0);
    }

    public boolean heldByPlayer() {
        return holder != null;
    }

    /** A player takes the Scepter now. */
    public Throne seizedBy(UUID player, long now) {
        return new Throne(player, now);
    }

    /** The Machiavillager has the Scepter back. */
    public Throne returnedToHim(long now) {
        return new Throne(null, now);
    }

    /** He was killed. A player who kills him while he rules takes the Scepter; any other death changes nothing. */
    public Throne afterHeDied(UUID killer, long now) {
        return !heldByPlayer() && killer != null ? seizedBy(killer, now) : this;
    }

    /**
     * The holder died. A player who killed them takes the Scepter; any other death, such as a fall or a mob, gives it
     * back to the Machiavillager. A death of anyone but the holder changes nothing.
     */
    public Throne afterPlayerDied(UUID victim, UUID killer, long now) {
        if (!victim.equals(holder)) {
            return this;
        }
        return killer != null && !killer.equals(victim) ? seizedBy(killer, now) : returnedToHim(now);
    }

    /** Whether the reign is over, given how many rebels he has conscripted since. The Machiavillager's never ends. */
    public boolean reignOver(long now, int rebels) {
        long limit = Math.max(MIN_REIGN_TICKS, REIGN_TICKS - rebels * REBEL_BITE_TICKS);
        return heldByPlayer() && now - sinceTick >= limit;
    }
}
