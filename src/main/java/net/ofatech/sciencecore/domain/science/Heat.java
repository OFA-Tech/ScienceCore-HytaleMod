package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Warming, radiated heat and sunlight on a surface.
 *
 * @since API 1.0.0
 */
public final class Heat {

    /** The sunlit part of the surface that gives off heat, for a flat surface that faces the sun. Source: geometry. */
    public static final double FACING = 1;

    /**
     * The same for a ball that turns fast enough to be warm all around. Source: geometry, it catches light on pi r^2 and
     * gives off heat on 4 pi r^2.
     */
    public static final double TURNING_BALL = 0.25;

    Heat() {}

    /**
     * Energy to bring something from one temperature to another: m c (to - from). It does not count melting or boiling
     * on the way. Source: USGS Water Science School, "Specific Heat Capacity and Water".
     *
     * @param mass kg
     * @param specificHeat J/(kg K)
     * @param from K
     * @param to K
     * @return J, below 0 if it cools
     */
    public double energyToWarm(double mass, double specificHeat, double from, double to) {
        return Guard.aboveZero(mass, "mass")
                * Guard.aboveZero(specificHeat, "specific heat")
                * (Guard.zeroOrMore(to, "temperature") - Guard.zeroOrMore(from, "temperature"));
    }

    /**
     * Heat a surface radiates: e A sigma T^4. Source: NASA, "Introduction to On-Orbit Thermal Environments", 2014.
     *
     * @param area m2
     * @param emissivity above 0, to 1 for a perfectly dark surface
     * @param temperature K
     * @return W
     */
    public double radiated(double area, double emissivity, double temperature) {
        double t = Guard.zeroOrMore(temperature, "temperature");
        return emissivity(emissivity) * Guard.aboveZero(area, "area") * Constants.STEFAN_BOLTZMANN * (t * t * t * t);
    }

    /**
     * Temperature of a dark flat surface that faces the sun, without air. Source: the formula of
     * {@link #sunlitTemperature(double, double, double, double)}.
     *
     * @param sunlight W/m2
     * @return K
     */
    public double sunlitTemperature(double sunlight) {
        return sunlitTemperature(sunlight, 0, 1, FACING);
    }

    /**
     * Temperature at which a surface gives off as much heat as it takes from sunlight, without air:
     * (part S (1 - reflected) / (e sigma))^(1/4). Source: NASA, "Introduction to On-Orbit Thermal Environments", 2014.
     *
     * @param sunlight W/m2
     * @param reflected share of the sunlight that is reflected, from 0 to 1
     * @param emissivity above 0, to 1 for a perfectly dark surface
     * @param sunlitPart the area that catches light divided by the area that gives off heat: {@link #FACING},
     *     {@link #TURNING_BALL}, or another part above 0, to 1
     * @return K
     */
    public double sunlitTemperature(double sunlight, double reflected, double emissivity, double sunlitPart) {
        double taken = Guard.atMost(Guard.aboveZero(sunlitPart, "sunlit part"), 1, "sunlit part")
                * Guard.zeroOrMore(sunlight, "sunlight")
                * (1 - Guard.atMost(Guard.zeroOrMore(reflected, "reflected share"), 1, "reflected share"));
        return Math.pow(taken / (emissivity(emissivity) * Constants.STEFAN_BOLTZMANN), 0.25);
    }

    private static double emissivity(double value) {
        return Guard.atMost(Guard.aboveZero(value, "emissivity"), 1, "emissivity");
    }
}
