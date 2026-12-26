package net.ofatech.sciencecore.domain.science;

import java.util.Optional;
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
}
