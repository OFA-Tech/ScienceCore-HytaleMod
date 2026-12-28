package net.ofatech.sciencecore.domain.science;

import java.util.Optional;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Orbits of one body around another.
 *
 * @since API 1.0.0
 */
public final class Orbits {

    Orbits() {}

    /**
     * Time for one turn: 2 pi sqrt(a^3 / (G M)). Source: NASA Glenn, "Flight To Orbit".
     *
     * @param distance m between the two centres, half the long axis if the orbit is not a circle
     * @param mass kg of both bodies together; the small one hardly counts if it is much lighter
     * @return s
     */
    public double period(double distance, double mass) {
        double a = Guard.aboveZero(distance, "distance");
        return 2 * Math.PI * Math.sqrt(a * a * a / (Constants.GRAVITATION * Guard.aboveZero(mass, "mass")));
    }

    /**
     * Speed on a circle around a body: sqrt(G M / r). Source: NASA Glenn, "Flight To Orbit".
     *
     * @param mass kg of the body in the middle; what circles it must be much lighter
     * @param distance m from its centre, not from its surface
     * @return m/s
     */
    public double circularSpeed(double mass, double distance) {
        return Math.sqrt(Constants.GRAVITATION * Guard.aboveZero(mass, "mass") / Guard.aboveZero(distance, "distance"));
    }

    /**
     * Height at which one turn takes as long as the body needs to turn once: cbrt(G M T^2 / (4 pi^2)) - R. Over the equator
     * and in the direction of the body's turning, it stays above the same spot. Source: NASA Glenn, "Flight To Orbit", its
     * period solved for the height.
     *
     * <p>Only this body pulls here. Around one that turns slowly, such as Venus or the Moon, the height can be so far out
     * that the Sun or a planet would pull a satellite away.
     *
     * @param mass kg of the body
     * @param rotationPeriod s for one turn against the stars, not from noon to noon. Below 0 for a body that turns backward,
     *     which gives the same height: the orbit then runs backward too. 0 is refused
     * @param radius m of the body; its radius at the equator for the height above the equator
     * @return m above the surface, always more than 0; empty if there is no such orbit, because it would be at or below the
     *     surface
     */
    public Optional<Double> synchronousAltitude(double mass, double rotationPeriod, double radius) {
        double turn = Guard.aboveZero(Math.abs(rotationPeriod), "rotation period") / (2 * Math.PI);
        double distance = Math.cbrt(Constants.GRAVITATION * Guard.aboveZero(mass, "mass") * turn * turn);
        double height = distance - Guard.aboveZero(radius, "radius");
        return height > 0 ? Optional.of(height) : Optional.empty();
    }

    /**
     * Smallest distance on an oval orbit: a (1 - e). Source: NASA Goddard, "Kepler's First Law of Planetary Motion".
     *
     * @param halfLength half the long axis of the oval, in any unit of length, above 0
     * @param ovalness eccentricity: 0 for a circle, and below 1
     * @return distance from the centre of the body in the middle, in the unit of {@code halfLength}
     */
    public double nearest(double halfLength, double ovalness) {
        return Guard.aboveZero(halfLength, "half-length") * (1 - oval(ovalness));
    }

    /**
     * Largest distance on an oval orbit: a (1 + e). Source: NASA Goddard, "Kepler's First Law of Planetary Motion".
     *
     * @param halfLength half the long axis of the oval, in any unit of length, above 0
     * @param ovalness eccentricity: 0 for a circle, and below 1
     * @return distance from the centre of the body in the middle, in the unit of {@code halfLength}
     */
    public double farthest(double halfLength, double ovalness) {
        return Guard.finite(Guard.aboveZero(halfLength, "half-length") * (1 + oval(ovalness)), "farthest distance");
    }

    /**
     * Where a body on an oval orbit is, from Kepler's equation M = E - e sin E, solved for E, and r = a (1 - e cos E).
     * Source: NASA Goddard, "How Orbital Motion is Calculated". Only the two bodies pull on each other here.
     *
     * @param halfLength half the long axis of the oval, in any unit of length, above 0
     * @param ovalness eccentricity: 0 for a circle, and below 1
     * @param meanAngle radians that a body with an even speed would have turned since the closest point: 2 pi times the time
     *     since then, divided by the period. Whole turns are taken off; after very many of them it loses digits
     */
    public Place placeAt(double halfLength, double ovalness, double meanAngle) {
        double a = Guard.aboveZero(halfLength, "half-length");
        double e = oval(ovalness);
        double mean = Math.IEEEremainder(Guard.finite(meanAngle, "mean angle"), 2 * Math.PI);
        double half = Math.copySign(eccentricAngle(Math.abs(mean), e), mean) / 2;
        double sin = Math.sin(half);
        double angle = 2 * Math.atan2(Math.sqrt(1 + e) * sin, Math.sqrt(1 - e) * Math.cos(half));
        // The same as 1 - e cos E, without losing digits when that is close to 0.
        return new Place(angle, Guard.finite(a * (1 - e + 2 * e * sin * sin), "distance"));
    }

    /**
     * The way back from {@link Place#angle()}: how far a body with an even speed would have turned. Source: NASA Goddard,
     * "How Orbital Motion is Calculated".
     *
     * @param ovalness eccentricity: 0 for a circle, and below 1
     * @param angle radians from the closest point, as seen from the body in the middle. Whole turns are taken off. Near the
     *     far end of a very oval orbit its last digit already moves the answer: 3e-8 at the most oval orbit a double can say
     * @return radians, from -pi to pi
     */
    public double meanAngle(double ovalness, double angle) {
        double e = oval(ovalness);
        double half = Math.IEEEremainder(Guard.finite(angle, "angle"), 2 * Math.PI) / 2;
        double eccentric = 2 * Math.atan2(Math.sqrt(1 - e) * Math.sin(half), Math.sqrt(1 + e) * Math.cos(half));
        return Math.copySign(mean(Math.abs(eccentric), e), eccentric);
    }

    /**
     * A place on an oval orbit.
     *
     * @param angle radians from the closest point, as seen from the body in the middle, from -pi to pi. Below 0 on the way
     *     back to the closest point
     * @param distance from the centre of the body in the middle, in the unit of the half-length
     */
    public record Place(double angle, double distance) {}

    private static double oval(double ovalness) {
        if (Guard.zeroOrMore(ovalness, "ovalness") >= 1) {
            throw new DomainException("ovalness must be below 1, not " + ovalness);
        }
        return ovalness;
    }

    /** Solves M = E - e sin E for E, with M from 0 to pi. */
    private static double eccentricAngle(double mean, double e) {
        // Each of these is at or above the answer, and Newton's steps from there only go down. The last one is needed
        // close to the closest point: from farther away, rounding can carry a step past a very small answer.
        double angle = Math.min(Math.min(Math.PI, mean + e), mean / (1 - e));
        for (int i = 0; i < 60; i++) {
            double sin = Math.sin(angle / 2);
            double next = angle - (mean(angle, e) - mean) / (1 - e + 2 * e * sin * sin);
            if (!(next < angle)) {
                break;
            }
            angle = next;
        }
        return angle;
    }

    /** E - e sin E, written so that it keeps its digits when e is close to 1 and E close to 0. */
    private static double mean(double angle, double e) {
        return (1 - e) * angle + e * minusSine(angle);
    }

    private static double minusSine(double x) {
        if (x > 1) {
            return x - Math.sin(x);
        }
        double sum = 1;
        for (int n = 18; n >= 4; n -= 2) {
            sum = 1 - x * x / (n * (n + 1)) * sum;
        }
        return x * x * x / 6 * sum;
    }
}
