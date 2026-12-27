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

    private static boolean ordinary(double value) {
        return value == 0 || (value >= SMALLEST_ORDINARY && value <= LARGEST_ORDINARY);
    }
}
