package net.ofatech.sciencecore.domain.model.radiation;

import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * What an admin can change about radiation. All of these are game rules.
 *
 * @param pace how many hours of slow dose one hour played counts as; 1 is real time
 * @param fall mSv the game bar loses per hour played
 * @param speed how many times as fast quick dose comes in
 * @param length how many times as long the sickness lasts
 * @param deadly whether the illness can kill
 */
public record Rules(double pace, double fall, double speed, double length, boolean deadly) {

    public static final Rules DEFAULT = new Rules(290, 3, 1, 1, true);

    public Rules {
        Guard.aboveZero(pace, "pace");
        Guard.zeroOrMore(fall, "fall");
        Guard.aboveZero(speed, "speed");
        Guard.aboveZero(length, "length");
    }

    /** mSv that come into the game bar per hour played, before the fall. */
    public double barRate(double millisievertPerDay) {
        return Guard.zeroOrMore(millisievertPerDay, "millisievertPerDay") / 24 * pace;
    }
}
