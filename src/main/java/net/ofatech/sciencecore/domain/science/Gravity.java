package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Gravity, weight and falling.
 *
 * @since API 1.0.0
 */
public final class Gravity {

    Gravity() {}

    /**
     * Gravity at the surface of a body: G M / r^2. Source: NASA Glenn, "Weight Equation".
     *
     * @param mass kg
     * @param radius m
     * @return m/s2
     */
    public double atSurface(double mass, double radius) {
        double r = Guard.aboveZero(radius, "radius");
        return Constants.GRAVITATION * Guard.aboveZero(mass, "mass") / (r * r);
    }

    /**
     * Gravity further out, weaker with the square of the distance. Source: NASA Glenn, "Free Falling Objects".
     *
     * @param surface m/s2 at the surface
     * @param radius of the body, in any unit
     * @param distance from its centre, in the same unit; not inside the body
     * @return m/s2
     */
    public double atDistance(double surface, double radius, double distance) {
        double radii = Guard.finite(distance, "distance") / Guard.aboveZero(radius, "radius");
        if (radii < 1) {
            throw new DomainException("distance must not be inside the body: " + distance + " is less than " + radius);
        }
        return Guard.aboveZero(surface, "surface gravity") / (radii * radii);
    }

    /**
     * Weight: m g. Source: NASA Glenn, "Weight Equation".
     *
     * @param mass kg
     * @param gravity m/s2; 0 far from everything
     * @return N
     */
    public double weight(double mass, double gravity) {
        return Guard.aboveZero(mass, "mass") * Guard.zeroOrMore(gravity, "gravity");
    }

    /**
     * Time to fall from rest, without air: sqrt(2 h / g). Source: NASA Glenn, "Motion of Free Falling Object".
     *
     * @param height m, small against the size of the planet
     * @param gravity m/s2
     * @return s
     */
    public double fallTime(double height, double gravity) {
        return Math.sqrt(2 * Guard.zeroOrMore(height, "height") / Guard.aboveZero(gravity, "gravity"));
    }

    /**
     * Speed after a fall from rest, without air: sqrt(2 g h). Source: NASA Glenn, "Motion of Free Falling Object".
     *
     * @param height m, small against the size of the planet
     * @param gravity m/s2
     * @return m/s
     */
    public double fallSpeed(double height, double gravity) {
        return Math.sqrt(2 * Guard.aboveZero(gravity, "gravity") * Guard.zeroOrMore(height, "height"));
    }

    /**
     * Speed to leave a body for good: sqrt(2 G M / r). Source: NASA, "From Stargazers to Starships", section 21.
     *
     * @param mass kg
     * @param distance m from its centre, for example its radius
     * @return m/s
     */
    public double escapeSpeed(double mass, double distance) {
        return Math.sqrt(
                2 * Constants.GRAVITATION * Guard.aboveZero(mass, "mass") / Guard.aboveZero(distance, "distance"));
    }

    /**
     * Pull between two masses: G times the first mass times the second mass divided by distance squared. Distance is
     * between the centres. Source: DOE, "Classical Physics", equation 3-2, PDF page 84.
     *
     * @param firstMass kg, above 0
     * @param secondMass kg, above 0
     * @param distance m between the centres, above 0
     * @return newton
     */
    public double attraction(double firstMass, double secondMass, double distance) {
        Guard.aboveZero(firstMass, "first mass");
        Guard.aboveZero(secondMass, "second mass");
        Guard.aboveZero(distance, "distance");
        double result = Calculations.ratio(Constants.GRAVITATION, firstMass, secondMass, distance, distance);
        return Guard.finite(result, "attraction");
    }
}
