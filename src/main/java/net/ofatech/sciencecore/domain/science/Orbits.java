package net.ofatech.sciencecore.domain.science;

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
}
