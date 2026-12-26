package net.ofatech.sciencecore.domain.model.radiation;

import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * How much of what heals a player still works, such as food and potions.
 *
 * @param share from 0 (nothing heals) to 1 (everything heals as always)
 * @param cause why it is less
 * @since API 1.1.0
 */
public record Healing(double share, Cause cause) {

    public static final Healing FULL = new Healing(1, Cause.NONE);

    public enum Cause {
        NONE,
        /** The illness stage of the radiation sickness. */
        ILLNESS,
        /** A full bar of slow dose, until it is under half. */
        SLOW_DOSE
    }

    public Healing {
        Guard.atMost(Guard.zeroOrMore(share, "share"), 1, "share");
        Guard.notNull(cause, "cause");
    }

    public boolean weakened() {
        return share < 1;
    }
}
