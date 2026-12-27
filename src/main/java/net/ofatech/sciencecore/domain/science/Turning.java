package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Motion in a circle in SI units. Turning speed is always in rad/s; {@link Unit#REVOLUTION} and
 * {@link Unit#REVOLUTION_PER_MINUTE} convert turns to radians.
 *
 * @since API 1.0.0
 */
public final class Turning {

    Turning() {}

    /**
     * Speed at the rim: turning speed times radius. Source: NASA Goddard, "Motion in a Circle". That page prints
     * 2 pi times turns a second times radius; turning speed in rad/s equals 2 pi times turns a second.
     *
     * @param turningSpeed rad/s, 0 or more
     * @param radius m, above 0
     * @return m/s
     */
    public double rimSpeed(double turningSpeed, double radius) {
        Guard.zeroOrMore(turningSpeed, "turning speed");
        Guard.aboveZero(radius, "radius");
        return Guard.finite(turningSpeed * radius, "rim speed");
    }

    /**
     * Acceleration towards the centre for steady speed in a circle: speed squared divided by radius.
     * Source: NASA Goddard, "Motion in a Circle".
     *
     * @param speed m/s along the circle, 0 or more
     * @param radius m, above 0
     * @return m/s2
     */
    public double centripetalAcceleration(double speed, double radius) {
        Guard.zeroOrMore(speed, "speed");
        Guard.aboveZero(radius, "radius");
        return Guard.finite(speed * (speed / radius), "centripetal acceleration");
    }

    /**
     * Acceleration towards the centre from turning speed: turning speed squared times radius.
     * Source: NASA Goddard, "The Rotating Earth", v2 / r with v = 2 pi N R gives (2 pi N)2 R.
     *
     * @param turningSpeed rad/s, 0 or more
     * @param radius m, above 0
     * @return m/s2
     */
    public double centripetalAccelerationFromTurning(double turningSpeed, double radius) {
        Guard.zeroOrMore(turningSpeed, "turning speed");
        Guard.aboveZero(radius, "radius");
        return Guard.finite(turningSpeed * (turningSpeed * radius), "centripetal acceleration");
    }

    /**
     * Force towards the centre: mass times centripetal acceleration. Source: NASA Goddard,
     * "Accelerated Frames of Reference: Inertial Forces", F = m V2/R.
     *
     * <p>The centrifugal force seen from inside the turning body has the same size and points outwards. It is only
     * apparent: seen from outside, the body would fly off along a tangent if the inward force stopped.
     *
     * @param mass kg, above 0
     * @param speed m/s along the circle, 0 or more
     * @param radius m, above 0
     * @return N
     */
    public double centripetalForce(double mass, double speed, double radius) {
        Guard.aboveZero(mass, "mass");
        Guard.zeroOrMore(speed, "speed");
        Guard.aboveZero(radius, "radius");
        return Guard.finite(mass * (speed * (speed / radius)), "centripetal force");
    }

    /**
     * Force towards the centre from turning speed, mass times turning speed squared times radius.
     * Source: NASA Goddard, "Accelerated Frames of Reference: Inertial Forces", F = m V2/R, with V = 2 pi N R
     * from "Motion in a Circle" giving m (2 pi N)2 R.
     *
     * <p>The centrifugal force seen from inside the turning body has the same size and points outwards. It is only
     * apparent; see {@link #centripetalForce}.
     *
     * @param mass kg, above 0
     * @param turningSpeed rad/s, 0 or more
     * @param radius m, above 0
     * @return N
     */
    public double centripetalForceFromTurning(double mass, double turningSpeed, double radius) {
        Guard.aboveZero(mass, "mass");
        Guard.zeroOrMore(turningSpeed, "turning speed");
        Guard.aboveZero(radius, "radius");
        return Guard.finite(mass * (turningSpeed * (turningSpeed * radius)), "centripetal force");
    }

    /**
     * Size of the Coriolis force seen from inside the turning body for movement at right angles to the axis:
     * 2 times mass times turning speed times speed. Source: NASA Marshall, "Artificial Gravity in Mars Orbit for Crew
     * Acclimation" (2020), PDF page 4, Fc = -2 m (omega x v).
     *
     * @param mass kg, above 0
     * @param turningSpeed rad/s, 0 or more
     * @param speed m/s at right angles to the axis, as measured inside the turning body, 0 or more
     * @return N
     */
    public double coriolisForce(double mass, double turningSpeed, double speed) {
        Guard.aboveZero(mass, "mass");
        Guard.zeroOrMore(turningSpeed, "turning speed");
        Guard.zeroOrMore(speed, "speed");
        return Guard.finite(2 * (mass * (turningSpeed * speed)), "coriolis force");
    }

    /**
     * Turning speed needed for the wanted acceleration at the rim: square root of gravity divided by radius.
     * Source: NASA Goddard, "Motion in a Circle", acceleration = speed2 / radius, with speed = turning speed
     * times radius. Solve turning speed2 = gravity / radius.
     *
     * <p>Gravity is weaker nearer the axis, so the head and feet of a tall body feel different amounts. Pass the
     * radius to the feet.
     *
     * @param gravity m/s2, 0 or more
     * @param radius m to the feet, above 0
     * @return rad/s
     */
    public double spinForGravity(double gravity, double radius) {
        Guard.zeroOrMore(gravity, "gravity");
        Guard.aboveZero(radius, "radius");
        return Guard.finite(Math.sqrt(gravity / radius), "spin for gravity");
    }

    /**
     * Moment of a force at right angles to its lever arm: force times arm.
     * Source: Millikan and Gale, "A First Course in Physics", page 137, equation 4, F l = F' l'.
     *
     * @param force N, 0 or more
     * @param arm perpendicular distance in m, 0 or more
     * @return N m
     */
    public double torque(double force, double arm) {
        Guard.zeroOrMore(force, "force");
        Guard.zeroOrMore(arm, "arm");
        return Guard.finite(force * arm, "torque");
    }

    /**
     * Energy of a turning body: half its moment of inertia times turning speed squared.
     * Source: Millikan, "Mechanics, Molecular Physics and Heat", page 81, equation 88, K.E. = 1/2 I omega2.
     *
     * @param inertia kg m2, above 0
     * @param turningSpeed rad/s, 0 or more
     * @return J
     */
    public double turningEnergy(double inertia, double turningSpeed) {
        Guard.aboveZero(inertia, "inertia");
        Guard.zeroOrMore(turningSpeed, "turning speed");
        return Guard.finite(inertia * (0.5 * turningSpeed * turningSpeed), "turning energy");
    }
}
