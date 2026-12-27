package net.ofatech.sciencecore.domain.science;

import java.util.Optional;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Swinging of a pendulum and of a mass on a spring, in SI units. Angles are in radians, measured from hanging
 * straight down to the furthest point.
 *
 * <p>The period follows from force equals mass times acceleration along the arc: the pull back is mass times
 * gravity times sin(angle), so length times angular acceleration equals minus gravity times sin(angle). For a
 * small angle in radians, sin(angle) is almost the angle, which gives angular acceleration equals minus
 * (gravity divided by length) times angle. That repeats with period 2 pi times the square root of length divided
 * by gravity.
 *
 * <p>Source: Millikan, "Mechanics, Molecular Physics and Heat", page 96, equation 108 (simple pendulum) and page
 * 96, equation 106 (real body), page 89, equation 98 (straight spring) and page 90, equation 100 (turning spring).
 * That book's t is half a swing, so it prints pi where we use 2 pi. Source: NBS Research Paper 946 (1936), page
 * 828, equation 8 (large swing), a series cut after the angle squared term. Formulas only. These calls only
 * calculate and change nothing in the game.
 *
 * @since API 1.0.0
 */
public final class Swinging {

    private static final double TWO_PI = 2 * Math.PI;

    /** The largest angle the large-swing formula is good for: 60 degrees, in radians. */
    private static final double LARGEST_GOOD_ANGLE = Math.toRadians(60);

    Swinging() {}

    /**
     * Period of a small swing: 2 pi times the square root of length divided by gravity, in seconds.
     *
     * <p>For small swings: the real period is longer, so this is 1% short at 23 degrees and 7% short at 60 degrees.
     * Gravity of zero means open space: nothing pulls, so it does not swing and the result is empty.
     *
     * @param length m, above 0
     * @param gravity m/s2, above 0; zero means open space
     * @return s, or empty when gravity is 0
     * @throws DomainException if length or gravity is not finite, length is 0 or less, or gravity is below 0
     */
    public Optional<Double> period(double length, double gravity) {
        Guard.aboveZero(length, "length");
        Guard.zeroOrMore(gravity, "gravity");
        if (gravity == 0) {
            return Optional.empty();
        }
        // sqrt(length) / sqrt(gravity), because length / gravity can overflow on the way
        return Optional.of(Guard.finite(TWO_PI * Math.sqrt(length) / Math.sqrt(gravity), "period"));
    }

    /**
     * Length for a wanted period: gravity times (period divided by 2 pi) squared, in metres. Follows from
     * {@link #period}.
     *
     * <p>Gravity of zero means open space, so the result is empty.
     *
     * @param period s, above 0
     * @param gravity m/s2, above 0; zero means open space
     * @return m, or empty when gravity is 0
     * @throws DomainException if period or gravity is not finite, period is 0 or less, or gravity is below 0
     */
    public Optional<Double> lengthForPeriod(double period, double gravity) {
        Guard.aboveZero(period, "period");
        Guard.zeroOrMore(gravity, "gravity");
        if (gravity == 0) {
            return Optional.empty();
        }
        double share = period / TWO_PI;
        return Optional.of(Guard.finite(gravity * share * share, "length for period"));
    }

    /**
     * Period of a large swing: the small-swing period times (1 plus angle squared divided by 16), in seconds.
     *
     * <p>The angle is in radians, measured from hanging straight down to the furthest point, from 0 up to and
     * including 60 degrees. Angle 0 equals {@link #period}. A swing of 180 degrees or more would balance on top
     * and is refused. Between 60 and 180 degrees this series formula is not good enough and is refused.
     *
     * <p>Source: NBS Research Paper 946 (1936), page 828, equation 8. It is a series cut after the angle squared
     * term, so the result is slightly short: 0.14% at 45 degrees and 0.43% at 60 degrees.
     *
     * @param length m, above 0
     * @param gravity m/s2, above 0; zero means open space
     * @param angle radians, from 0 to 60 degrees inclusive
     * @return s, or empty when gravity is 0
     * @throws DomainException if length or gravity is not finite, length is 0 or less, gravity is below 0, or the
     *     angle is not finite, negative, beyond 60 degrees in the simple formula, or 180 degrees or more
     */
    public Optional<Double> largeSwingPeriod(double length, double gravity, double angle) {
        Guard.aboveZero(length, "length");
        Guard.zeroOrMore(gravity, "gravity");
        checkAngle(angle);
        if (gravity == 0) {
            return Optional.empty();
        }
        double base = TWO_PI * Math.sqrt(length) / Math.sqrt(gravity);
        return Optional.of(Guard.finite(base * (1 + angle * angle / 16), "large swing period"));
    }

    /**
     * Period of a real body swinging about the axis it hangs from: 2 pi times the square root of inertia divided
     * by (mass times gravity times distance), in seconds. Inertia is about the axis it hangs from; distance is
     * from that axis to the centre of gravity.
     *
     * <p>Gravity of zero means open space, so the result is empty.
     *
     * @param inertia kg m2, above 0
     * @param mass kg, above 0
     * @param gravity m/s2, above 0; zero means open space
     * @param distance m from the axis to the centre of gravity, above 0
     * @return s, or empty when gravity is 0
     * @throws DomainException if an input is not finite, inertia, mass or distance is 0 or less, or gravity is
     *     below 0
     */
    public Optional<Double> bodyPeriod(double inertia, double mass, double gravity, double distance) {
        Guard.aboveZero(inertia, "inertia");
        Guard.aboveZero(mass, "mass");
        Guard.aboveZero(distance, "distance");
        Guard.zeroOrMore(gravity, "gravity");
        if (gravity == 0) {
            return Optional.empty();
        }
        // two square roots on each side of the division, so neither side overflows or underflows on the way
        return Optional.of(Guard.finite(
                TWO_PI * (Math.sqrt(inertia) / Math.sqrt(mass) / (Math.sqrt(gravity) * Math.sqrt(distance))),
                "body period"));
    }

    /**
     * Period of a mass on a straight spring: 2 pi times the square root of mass divided by stiffness, in
     * seconds. Stiffness is in N/m. The spring must not be overstretched.
     *
     * @param mass kg, above 0
     * @param stiffness N/m, above 0
     * @return s
     * @throws DomainException if mass or stiffness is not finite or is 0 or less
     */
    public double springPeriod(double mass, double stiffness) {
        Guard.aboveZero(mass, "mass");
        Guard.aboveZero(stiffness, "stiffness");
        return Guard.finite(TWO_PI * Math.sqrt(mass) / Math.sqrt(stiffness), "spring period");
    }

    /**
     * Period of a turning spring: 2 pi times the square root of inertia divided by turning stiffness, in seconds.
     * Turning stiffness is in N m/rad. The spring must not be overtwisted.
     *
     * @param inertia kg m2, above 0
     * @param turningStiffness N m/rad, above 0
     * @return s
     * @throws DomainException if inertia or turning stiffness is not finite or is 0 or less
     */
    public double turningSpringPeriod(double inertia, double turningStiffness) {
        Guard.aboveZero(inertia, "inertia");
        Guard.aboveZero(turningStiffness, "turning stiffness");
        return Guard.finite(TWO_PI * Math.sqrt(inertia) / Math.sqrt(turningStiffness), "turning spring period");
    }

    private static void checkAngle(double angle) {
        if (Guard.zeroOrMore(angle, "angle") >= Math.PI) {
            throw new DomainException(
                    "angle must be below 180 degrees, where it would balance on top, not " + angle + " radians");
        }
        if (angle > LARGEST_GOOD_ANGLE) {
            throw new DomainException("angle must be at most 60 degrees for this formula, not " + angle + " radians");
        }
    }
}
