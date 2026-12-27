package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Light's travel time and what happens near light speed, in SI units. For ordinary speeds use {@link Motion} and
 * {@link Energy}.
 *
 * @since API 1.0.0
 */
public final class Relativity {

    Relativity() {}

    /**
     * Light's travel time across a distance in empty space: distance divided by light speed.
     * Source: NIST Technical Note 1385, PDF page 9, for the constant speed of light.
     *
     * @param distance m, 0 or more
     * @return s
     */
    public double lightTime(double distance) {
        return Guard.zeroOrMore(distance, "distance") / Constants.LIGHT_SPEED;
    }

    /**
     * Share of light speed: speed divided by light speed. Plain arithmetic with the constant speed of light of NIST
     * Technical Note 1385, PDF page 9.
     *
     * @param speed m/s, 0 or more and below light speed
     * @return from 0 up to but not including 1
     */
    public double shareOfLight(double speed) {
        return belowLightSpeed(speed) / Constants.LIGHT_SPEED;
    }

    /**
     * How many times slower a moving clock runs: 1 divided by the square root of 1 minus the share of light speed
     * squared. Source: Einstein, "Relativity: The Special and General Theory", page 44; also NIST Technical Note 1385,
     * PDF page 14, equation 2.
     *
     * @param speed m/s, 0 or more and below light speed
     * @return 1 at rest, growing without limit towards light speed
     */
    public double timeFactor(double speed) {
        belowLightSpeed(speed);
        // the same formula times light speed: dividing first is 5% off just below light speed
        return Constants.LIGHT_SPEED / Math.sqrt((Constants.LIGHT_SPEED - speed) * (Constants.LIGHT_SPEED + speed));
    }

    /**
     * Share by which a clock higher up runs faster: gravity times height divided by light speed squared. For weak and
     * steady gravity, such as near the ground of a planet, never black holes. Source: NIST Technical Note 1385, PDF
     * page 50, equation D.14, with gravity times height as the difference in potential.
     *
     * @param gravity m/s2, 0 or more
     * @param height m, 0 or more
     * @return share, so 1e-13 is one second in 1e13 seconds
     */
    public double gravityTimeShift(double gravity, double height) {
        Guard.zeroOrMore(gravity, "gravity");
        Guard.zeroOrMore(height, "height");
        return Guard.finite((gravity / Constants.LIGHT_SPEED) * (height / Constants.LIGHT_SPEED), "gravity time shift");
    }

    /**
     * Length of a moving body along its movement: length at rest divided by the time factor. Source: Einstein,
     * "Relativity: The Special and General Theory", page 42.
     *
     * @param length m at rest, above 0
     * @param speed m/s, 0 or more and below light speed
     * @return m, at most the length at rest
     */
    public double shorterLength(double length, double speed) {
        return Guard.aboveZero(length, "length") / timeFactor(speed);
    }

    /**
     * Energy of movement at any speed below light speed: the time factor minus 1, times mass times light speed squared.
     * Source: Einstein, "Relativity: The Special and General Theory", page 53, minus the energy at rest, which the
     * page includes.
     *
     * @param mass kg, above 0
     * @param speed m/s, 0 or more and below light speed
     * @return J
     */
    public double kineticEnergy(double mass, double speed) {
        Guard.aboveZero(mass, "mass");
        double factor = timeFactor(speed);
        // equal to (factor - 1) mass c2, without the subtraction that loses small speeds
        return Guard.finite((mass * speed) * (speed * factor * (factor / (factor + 1))), "kinetic energy");
    }

    /**
     * Two speeds on one line added: their sum divided by 1 plus their product divided by light speed squared.
     * Source: Einstein, "Relativity: The Special and General Theory", page 46, equation B.
     *
     * @param firstSpeed m/s, may be negative, up to and including light speed
     * @param secondSpeed m/s, may be negative, up to and including light speed
     * @return m/s, never beyond light speed
     * @throws DomainException also for light speed plus its exact opposite, which has no answer (0 / 0)
     */
    public double addSpeeds(double firstSpeed, double secondSpeed) {
        upToLightSpeed(firstSpeed, "first speed");
        upToLightSpeed(secondSpeed, "second speed");
        double sum = firstSpeed + secondSpeed;
        if (sum == 0 && Math.abs(firstSpeed) == Constants.LIGHT_SPEED) {
            throw new DomainException("combined speed of light speed and its exact opposite has no answer: 0 / 0");
        }
        // equation B with c2 + ab written as c (a + b) + (c - a)(c - b), so rounding cannot pass light speed
        double side = sum < 0 ? -1 : 1;
        double size = Math.abs(sum);
        double rest = (Constants.LIGHT_SPEED - side * firstSpeed)
                * ((Constants.LIGHT_SPEED - side * secondSpeed) / Constants.LIGHT_SPEED);
        return side * Constants.LIGHT_SPEED * (size / (size + rest));
    }

    private static double belowLightSpeed(double speed) {
        if (Guard.zeroOrMore(speed, "speed") >= Constants.LIGHT_SPEED) {
            throw new DomainException("speed must be below light speed, not " + speed);
        }
        return speed;
    }

    private static void upToLightSpeed(double speed, String name) {
        if (Math.abs(Guard.finite(speed, name)) > Constants.LIGHT_SPEED) {
            throw new DomainException(name + " must not be beyond light speed, not " + speed);
        }
    }
}
