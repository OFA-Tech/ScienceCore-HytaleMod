package net.ofatech.sciencecore.domain.science;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Optional;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Drag and terminal speed for a body falling straight down in still air of one density, with drag that grows with the
 * square of speed. The drag number depends on shape. The caller must know it and use the area it was measured with.
 *
 * @since API 1.0.0
 */
public final class Fluids {

    /** Five factors from 1e-60 to 1e60 multiply to 1e-300 to 1e300, which a double holds. */
    private static final double SMALLEST_ORDINARY = 1e-60;

    private static final double LARGEST_ORDINARY = 1e60;

    Fluids() {}

    /**
     * Drag force: 0.5 times density times speed squared times drag number times area.
     * Source: NASA Glenn, "Drag Equation".
     *
     * @param density kg/m3, 0 or more
     * @param speed m/s through the air, 0 or more
     * @param dragNumber no unit, 0 or more
     * @param area m2, 0 or more
     * @return N, or 0 if any input is 0
     * @throws DomainException if an input is invalid or the result is not finite
     */
    public double drag(double density, double speed, double dragNumber, double area) {
        Guard.zeroOrMore(density, "density");
        Guard.zeroOrMore(speed, "speed");
        Guard.zeroOrMore(dragNumber, "drag number");
        Guard.zeroOrMore(area, "area");

        if (ordinary(density) && ordinary(speed) && ordinary(dragNumber) && ordinary(area)) {
            return 0.5 * density * speed * speed * dragNumber * area;
        }
        // Slow but exact: with extreme inputs a product on the way could overflow or underflow a double.
        BigDecimal force = BigDecimal.valueOf(0.5)
                .multiply(new BigDecimal(density))
                .multiply(new BigDecimal(speed).pow(2))
                .multiply(new BigDecimal(dragNumber))
                .multiply(new BigDecimal(area));
        return Guard.finite(force.doubleValue(), "drag");
    }

    /**
     * Speed at which drag balances weight. Source: NASA Glenn, "Terminal Velocity Interactive", with weight replaced by
     * mass times gravity.
     *
     * <p>The caller passes gravity. With Earth's standard 9.80665, this gives real terminal speed. With Hytale's 32,
     * it gives speed in the game's scale, about 1.81 times the real speed. A player's own fall in the game has not
     * been proven to follow this formula.
     *
     * @param mass kg, above 0
     * @param gravity m/s2, 0 or more
     * @param density kg/m3, 0 or more
     * @param area m2, 0 or more
     * @param dragNumber no unit, 0 or more
     * @return m/s; 0 if gravity is 0, otherwise empty if density, area or drag number is 0
     * @throws DomainException if an input is invalid or the result is not finite
     */
    public Optional<Double> terminalSpeed(double mass, double gravity, double density, double area, double dragNumber) {
        Guard.aboveZero(mass, "mass");
        Guard.zeroOrMore(gravity, "gravity");
        Guard.zeroOrMore(density, "density");
        Guard.zeroOrMore(area, "area");
        Guard.zeroOrMore(dragNumber, "drag number");

        if (gravity == 0) {
            return Optional.of(0.0);
        }
        if (density == 0 || area == 0 || dragNumber == 0) {
            return Optional.empty();
        }

        if (ordinary(mass) && ordinary(gravity) && ordinary(density) && ordinary(area) && ordinary(dragNumber)) {
            return Optional.of(Math.sqrt(2 * mass * gravity / (density * area * dragNumber)));
        }
        BigDecimal twiceWeight =
                BigDecimal.valueOf(2).multiply(new BigDecimal(mass)).multiply(new BigDecimal(gravity));
        BigDecimal air = new BigDecimal(density).multiply(new BigDecimal(area)).multiply(new BigDecimal(dragNumber));
        double speed = twiceWeight
                .divide(air, MathContext.DECIMAL128)
                .sqrt(MathContext.DECIMAL128)
                .doubleValue();
        return Optional.of(Guard.finite(speed, "terminal speed"));
    }

    /**
     * Pressure from the liquid alone, leaving out the air above it. Source: Millikan and Gale,
     * "A First Course in Physics", page 13, equation 2. The book uses grams of weight, so multiply by gravity
     * to get pressure in SI.
     *
     * @param density kg/m3, 0 or more
     * @param gravity m/s2, 0 or more
     * @param depth m below the surface, 0 or more
     * @return Pa
     */
    public double pressureAtDepth(double density, double gravity, double depth) {
        Guard.zeroOrMore(density, "density");
        Guard.zeroOrMore(gravity, "gravity");
        Guard.zeroOrMore(depth, "depth");
        double result = Calculations.ratio(density, gravity, depth, 1, 1);
        return result == 0 ? 0 : Guard.finite(result, "pressure at depth");
    }

    /**
     * Upward force equal to the weight of the displaced liquid. Source: Millikan and Gale,
     * "A First Course in Physics", page 22.
     *
     * @param density liquid density in kg/m3, 0 or more
     * @param volume submerged volume in m3, 0 or more
     * @param gravity m/s2, 0 or more
     * @return N
     */
    public double buoyancy(double density, double volume, double gravity) {
        Guard.zeroOrMore(density, "density");
        Guard.zeroOrMore(volume, "volume");
        Guard.zeroOrMore(gravity, "gravity");
        double result = Calculations.ratio(density, volume, gravity, 1, 1);
        return result == 0 ? 0 : Guard.finite(result, "buoyancy");
    }

    /**
     * Volume crossing an area per second. Source: DOE, "Thermodynamics, Heat Transfer, and Fluid Flow", volume 3,
     * PDF pages 31 and 32, equations 3-1 to 3-3.
     *
     * @param area m2, 0 or more
     * @param speed average across the area in m/s, 0 or more
     * @return m3/s
     */
    public double volumeFlow(double area, double speed) {
        Guard.zeroOrMore(area, "area");
        Guard.zeroOrMore(speed, "speed");
        double result = area * speed;
        return result == 0 ? 0 : Guard.finite(result, "volume flow");
    }

    /**
     * Mass crossing an area per second. Source: DOE, "Thermodynamics, Heat Transfer, and Fluid Flow", volume 3,
     * PDF pages 31 and 32, equations 3-1 to 3-3.
     *
     * @param density kg/m3, 0 or more
     * @param area m2, 0 or more
     * @param speed average across the area in m/s, 0 or more
     * @return kg/s
     */
    public double massFlow(double density, double area, double speed) {
        Guard.zeroOrMore(density, "density");
        Guard.zeroOrMore(area, "area");
        Guard.zeroOrMore(speed, "speed");
        double result = Calculations.ratio(density, area, speed, 1, 1);
        return result == 0 ? 0 : Guard.finite(result, "mass flow");
    }

    /**
     * Average speed after narrowing or widening. In steady liquid flow with no leak, {@link #volumeFlow}
     * is the same at both points: area times speed equals new area times new speed. Divide by the new area.
     * Source: DOE, "Thermodynamics, Heat Transfer, and Fluid Flow", volume 3, PDF pages 31 and 32,
     * equations 3-1 to 3-3, for volume flow.
     *
     * @param speed average speed in m/s, 0 or more
     * @param area starting area in m2, 0 or more
     * @param newArea new area in m2, above 0
     * @return m/s
     */
    public double speedAfterNarrowing(double speed, double area, double newArea) {
        Guard.zeroOrMore(speed, "speed");
        Guard.zeroOrMore(area, "area");
        Guard.aboveZero(newArea, "new area");
        double result = Calculations.ratio(speed, area, 1, newArea, 1);
        return result == 0 ? 0 : Guard.finite(result, "speed after narrowing");
    }

    /**
     * Absolute pressure after a change in speed along one streamline. Source: NASA Glenn,
     * "Bernoulli's Equation". Use for level, steady flow with no friction or added heat, far below the speed of
     * sound. A real liquid boils before pressure reaches 0. A small positive result does not show it stays liquid.
     *
     * @param pressure starting absolute pressure in Pa, 0 or more
     * @param density kg/m3, 0 or more
     * @param speed starting speed in m/s, 0 or more
     * @param newSpeed new speed in m/s, 0 or more
     * @return absolute pressure in Pa
     * @throws DomainException if an input is invalid or the result is negative or not finite
     */
    public double pressureAfterSpeedChange(double pressure, double density, double speed, double newSpeed) {
        Guard.zeroOrMore(pressure, "pressure");
        Guard.zeroOrMore(density, "density");
        Guard.zeroOrMore(speed, "speed");
        Guard.zeroOrMore(newSpeed, "new speed");

        if (ordinary(pressure) && ordinary(density) && ordinary(speed) && ordinary(newSpeed)) {
            double result = pressure + 0.5 * density * (speed - newSpeed) * (speed + newSpeed);
            if (result > pressure * 1e-3) {
                return result;
            }
        }
        // Slow but exact: for extreme inputs, and near or below 0, where rounding could change the sign.
        BigDecimal exact = new BigDecimal(speed)
                .subtract(new BigDecimal(newSpeed))
                .multiply(new BigDecimal(speed).add(new BigDecimal(newSpeed)))
                .multiply(new BigDecimal(density))
                .multiply(BigDecimal.valueOf(0.5))
                .add(new BigDecimal(pressure));
        if (exact.signum() < 0) {
            throw new DomainException("pressure after speed change must be 0 or more, not " + exact.doubleValue());
        }
        return Guard.finite(exact.doubleValue(), "pressure after speed change");
    }

    private static boolean ordinary(double value) {
        return value == 0 || (value >= SMALLEST_ORDINARY && value <= LARGEST_ORDINARY);
    }
}
