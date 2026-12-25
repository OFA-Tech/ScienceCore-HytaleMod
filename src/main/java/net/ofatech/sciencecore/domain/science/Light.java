package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Sunlight, and how discs in the sky look and cover each other.
 *
 * @since API 1.0.0
 */
public final class Light {

    Light() {}

    /**
     * Sunlight at a distance: L / (4 pi d^2). Source: NASA, "The Inverse Square Law of Light".
     *
     * @param luminosity W the star gives off
     * @param distance m
     * @return W/m2 on a surface that faces the star
     */
    public double sunlight(double luminosity, double distance) {
        double d = Guard.aboveZero(distance, "distance");
        return Guard.aboveZero(luminosity, "luminosity") / (4 * Math.PI * (d * d));
    }

    /**
     * Half the width a ball has in the sky: asin(r / d). Source: geometry, the right triangle between the eye,
     * the middle of the ball and the edge of what is seen.
     *
     * @param radius of the ball, in any unit
     * @param distance to its centre, in the same unit; not inside the ball
     * @return radians
     */
    public double apparentRadius(double radius, double distance) {
        double share = Guard.aboveZero(radius, "radius") / Guard.aboveZero(distance, "distance");
        if (share > 1) {
            throw new DomainException("distance must not be inside the ball: " + distance + " is less than " + radius);
        }
        return Math.asin(share);
    }

    /**
     * Share of one disc that another covers: the two circle segments they have in common. Source: geometry, the law of
     * cosines. For the Sun and the Moon this is what NASA's eclipse glossary calls obscuration.
     *
     * @param disc radius of the disc that is covered, in any unit
     * @param cover radius of the disc in front, in the same unit
     * @param apart distance between their middles, in the same unit
     * @return from 0 to 1
     */
    public double covered(double disc, double cover, double apart) {
        Guard.aboveZero(disc, "disc");
        Guard.aboveZero(cover, "cover");
        Guard.zeroOrMore(apart, "apart");
        if (apart >= disc + cover) {
            return 0;
        }
        if (apart <= Math.abs(disc - cover)) {
            return Math.min(1, cover * cover / (disc * disc));
        }
        double one = angle(disc, cover, apart);
        double two = angle(cover, disc, apart);
        double shared = disc * disc * (one - Math.sin(2 * one) / 2) + cover * cover * (two - Math.sin(2 * two) / 2);
        return Math.clamp(shared / (Math.PI * disc * disc), 0.0, 1.0);
    }

    /** Rounding can push the cosine just past 1 when the discs barely touch. */
    private static double angle(double own, double other, double apart) {
        return Math.acos(Math.clamp((apart * apart + own * own - other * other) / (2 * apart * own), -1.0, 1.0));
    }
}
