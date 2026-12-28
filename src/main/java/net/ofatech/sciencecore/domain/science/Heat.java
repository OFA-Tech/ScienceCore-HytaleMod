package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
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
     * Energy to warm something to the temperature where it melts or boils, and then to melt or boil all of it:
     * m (c (changesAt - from) + L). The way back, from there to cold, gives the same energy off. Source: DOE,
     * "Thermodynamics, Heat Transfer, and Fluid Flow", volume 1, PDF page 89: m c times the warming, and m times the change
     * in enthalpy for a change of state.
     *
     * @param mass kg
     * @param specificHeat J/(kg K), one for the whole way
     * @param from K, at most {@code changesAt}
     * @param changesAt K where it melts or boils
     * @param heatOfChange J/kg to melt or boil it there, 0 or more. The materials have it in kJ/kg: times 1,000
     * @return J
     */
    public double energyToWarmAndChange(
            double mass, double specificHeat, double from, double changesAt, double heatOfChange) {
        Guard.aboveZero(mass, "mass");
        Guard.aboveZero(specificHeat, "specific heat");
        Guard.zeroOrMore(from, "from temperature");
        if (Guard.zeroOrMore(changesAt, "temperature of the change") < from) {
            throw new DomainException(
                    "temperature of the change must be at least the from temperature, " + from + ", not " + changesAt);
        }
        Guard.zeroOrMore(heatOfChange, "heat of the change");
        return Guard.finite(mass * (specificHeat * (changesAt - from) + heatOfChange), "energy to warm and change");
    }

    /**
     * Steady heat flow through a flat wall of one material: conductivity times area times the difference between its
     * two surface temperatures, divided by thickness. Below 0 when the "from" side is colder. Source: DOE,
     * "Thermodynamics, Heat Transfer, and Fluid Flow", volume 2, PDF page 28, equation 2-4.
     *
     * @param conductivity W/(m K), 0 or more
     * @param area m2, 0 or more
     * @param thickness m, above 0
     * @param from K at the "from" surface, 0 or more
     * @param to K at the "to" surface, 0 or more
     * @return W, below 0 when heat flows from the "to" side
     */
    public double throughWall(double conductivity, double area, double thickness, double from, double to) {
        Guard.zeroOrMore(conductivity, "conductivity");
        Guard.zeroOrMore(area, "area");
        Guard.aboveZero(thickness, "thickness");
        Guard.zeroOrMore(from, "from temperature");
        Guard.zeroOrMore(to, "to temperature");
        double result = Calculations.ratio(conductivity, area, from - to, thickness, 1);
        return result == 0 ? 0 : Guard.finite(result, "heat through wall");
    }

    /**
     * Steady heat from a surface into air or liquid: coefficient times area times the difference between the surface
     * and fluid temperatures. Below 0 when the fluid is warmer. The caller must know the coefficient for the fluid
     * and flow. Source: DOE, "Thermodynamics, Heat Transfer, and Fluid Flow", volume 2, PDF page 41, equation 2-9.
     *
     * @param coefficient W/(m2 K), 0 or more, from the caller
     * @param area m2, 0 or more
     * @param surface K at the surface, 0 or more
     * @param fluid K in the air or liquid away from the surface, 0 or more
     * @return W, below 0 when the fluid is warmer
     */
    public double intoFluid(double coefficient, double area, double surface, double fluid) {
        Guard.zeroOrMore(coefficient, "coefficient");
        Guard.zeroOrMore(area, "area");
        Guard.zeroOrMore(surface, "surface temperature");
        Guard.zeroOrMore(fluid, "fluid temperature");
        double result = Calculations.ratio(coefficient, area, surface - fluid, 1, 1);
        return result == 0 ? 0 : Guard.finite(result, "heat into fluid");
    }

    /**
     * Largest share of heat that any engine between two temperatures can turn into work; no real engine reaches it:
     * (hot - cold) / hot. Source: DOE, "Thermodynamics, Heat Transfer, and Fluid Flow", volume 1, PDF page 99,
     * equation 1-23.
     *
     * @param hot K of the hot reservoir, above 0
     * @param cold K of the cold reservoir, above 0 and not above {@code hot}
     * @return share from 0 to 1
     */
    public double bestEngine(double hot, double cold) {
        Guard.aboveZero(hot, "hot temperature");
        Guard.aboveZero(cold, "cold temperature");
        Guard.atMost(cold, hot, "cold temperature");
        return (hot - cold) / hot;
    }

    /**
     * Growth in length of a solid: length times coefficient times warming, for a small change. Source: Millikan,
     * "Mechanics, Molecular Physics and Heat", page 218, equation 186. The book starts from the length at 0 C and this
     * from the length given, which for a solid differs far less than the coefficient itself is known to.
     *
     * @param length m, 0 or more
     * @param coefficient per kelvin, for length; below 0 for a material that shrinks when warmed
     * @param warming kelvin, below 0 for cooling
     * @return m, below 0 when it shrinks; shrinking by the whole length or more is refused
     */
    public double lengthGrowth(double length, double coefficient, double warming) {
        Guard.zeroOrMore(length, "length");
        Guard.finite(coefficient, "coefficient");
        Guard.finite(warming, "warming");
        if (coefficient * warming <= -1) {
            throw new DomainException("length growth must not be a shrinking by the whole length or more");
        }
        double result = Calculations.ratio(length, coefficient, warming, 1, 1);
        return result == 0 ? 0 : Guard.finite(result, "length growth");
    }

    /**
     * Growth in volume of a solid that grows alike in all directions: volume times 3 times coefficient times warming,
     * for a small change. Not for liquids, which have only a coefficient for volume. Source: Millikan, "Mechanics,
     * Molecular Physics and Heat", page 219, equation 190. It starts from the volume given, as {@link #lengthGrowth}.
     *
     * @param volume m3, 0 or more
     * @param coefficient per kelvin, for length; below 0 for a material that shrinks when warmed
     * @param warming kelvin, below 0 for cooling
     * @return m3, below 0 when it shrinks; shrinking by the whole volume or more is refused
     */
    public double volumeGrowth(double volume, double coefficient, double warming) {
        Guard.zeroOrMore(volume, "volume");
        Guard.finite(coefficient, "coefficient");
        Guard.finite(warming, "warming");
        if (Calculations.ratio(3, coefficient, warming, 1, 1) <= -1) {
            throw new DomainException("volume growth must not be a shrinking by the whole volume or more");
        }
        double result = 3 * Calculations.ratio(volume, coefficient, warming, 1, 1);
        return result == 0 ? 0 : Guard.finite(result, "volume growth");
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
