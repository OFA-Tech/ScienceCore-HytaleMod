package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Classical energy, work and power in SI units.
 *
 * @since API 1.0.0
 */
public final class Energy {

    Energy() {}

    /**
     * Energy of motion far below light speed: half mass times speed squared.
     * Source: DOE, "Classical Physics", PDF page 133 in SI, and NASA Goddard, "Energy".
     *
     * @param mass kg, above 0
     * @param speed m/s, 0 or more
     * @return J
     * @throws DomainException if an input is invalid, speed reaches light speed or the result is not finite
     */
    public double kinetic(double mass, double speed) {
        Guard.aboveZero(mass, "mass");
        Guard.zeroOrMore(speed, "speed");
        Motion.belowLightSpeed(speed, "speed");
        return Guard.finite(mass * (0.5 * speed * speed), "kinetic energy");
    }

    /**
     * Energy above a reference height in steady gravity: mass times gravity times height.
     * Source: DOE, "Classical Physics", equation 5-1 in SI, and NASA Goddard, "Energy".
     *
     * @param mass kg, above 0
     * @param gravity m/s2, 0 or more
     * @param height m above the reference, 0 or more
     * @return J
     */
    public double height(double mass, double gravity, double height) {
        Guard.aboveZero(mass, "mass");
        Guard.zeroOrMore(gravity, "gravity");
        Guard.zeroOrMore(height, "height");
        return Guard.finite(mass * gravity * height, "height energy");
    }

    /**
     * Work by a steady force along the motion: force times distance. Source: DOE, "Classical Physics", equation 5-3.
     *
     * @param force N along the motion, 0 or more
     * @param distance m, 0 or more
     * @return J
     */
    public double work(double force, double distance) {
        Guard.zeroOrMore(force, "force");
        Guard.zeroOrMore(distance, "distance");
        return Guard.finite(force * distance, "work");
    }

    /**
     * Average power: work divided by time. Source: DOE, "Classical Physics", PDF page 139.
     *
     * @param work J, 0 or more
     * @param time s, above 0
     * @return W
     */
    public double power(double work, double time) {
        Guard.zeroOrMore(work, "work");
        Guard.aboveZero(time, "time");
        return Guard.finite(work / time, "power");
    }
}
