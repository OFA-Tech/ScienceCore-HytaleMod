package net.ofatech.sciencecore.domain.science;

import java.util.Optional;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Straight-line motion at steady acceleration and throws without air resistance.
 *
 * @since API 1.0.0
 */
public final class Motion {

    Motion() {}

    /**
     * Signed distance from the start: start speed times time plus half acceleration times time squared.
     * Source: NASA Goddard, "The Way Things Fall", replacing steady gravity with steady acceleration.
     *
     * <p>The acceleration points along the positive direction. For slowing down, make the start speed negative.
     *
     * @param startSpeed m/s along the line, may be negative
     * @param time s, 0 or more
     * @param acceleration m/s2, 0 or more
     * @return m from the start, may be negative
     */
    public double distance(double startSpeed, double time, double acceleration) {
        Guard.finite(startSpeed, "start speed");
        Guard.zeroOrMore(time, "time");
        Guard.zeroOrMore(acceleration, "acceleration");
        return Guard.finite(startSpeed * time + 0.5 * acceleration * time * time, "distance");
    }

    /**
     * Distance to stop with steady slowing. Source: NASA Goddard, "The Way Things Fall". With acceleration
     * equal to minus slowing, speed reaches 0 at time = speed / slowing. Substituting gives speed squared / (2 slowing).
     *
     * @param speed starting speed in m/s, 0 or more
     * @param slowing m/s2, 0 or more
     * @return m; 0 at rest, otherwise empty if slowing is 0
     */
    public Optional<Double> stoppingDistance(double speed, double slowing) {
        Guard.zeroOrMore(speed, "speed");
        Guard.zeroOrMore(slowing, "slowing");
        if (speed == 0) {
            return Optional.of(0.0);
        }
        if (slowing == 0) {
            return Optional.empty();
        }
        return Optional.of(Guard.finite((0.5 * speed) * (speed / slowing), "stopping distance"));
    }

    /**
     * Horizontal position: horizontal launch speed times time. Source: NASA Glenn, "Ballistic Flight Equations".
     * The horizontal launch speed is speed times cosine of the angle.
     *
     * @param speed launch speed in m/s, 0 or more
     * @param angle radians above level, from 0 to pi/2 inclusive
     * @param time s since launch, 0 or more
     * @return m sideways from the start
     */
    public double throwPosition(double speed, double angle, double time) {
        checkThrow(speed, angle);
        Guard.zeroOrMore(time, "time");
        return Guard.finite(horizontalSpeed(speed, angle) * time, "throw position");
    }

    /**
     * Height: vertical launch speed times time minus half gravity times time squared.
     * Source: NASA Glenn, "Ballistic Flight Equations". The vertical launch speed is speed times sine of the angle.
     *
     * @param speed launch speed in m/s, 0 or more
     * @param angle radians above level, from 0 to pi/2 inclusive
     * @param time s since launch, 0 or more
     * @param gravity m/s2, 0 or more
     * @return m above the launch height; negative if below it
     */
    public double throwHeight(double speed, double angle, double time, double gravity) {
        checkThrow(speed, angle);
        Guard.zeroOrMore(time, "time");
        Guard.zeroOrMore(gravity, "gravity");
        return Guard.finite(speed * Math.sin(angle) * time - 0.5 * gravity * time * time, "throw height");
    }

    /**
     * Time to return to launch height. Source: NASA Glenn, "Ballistic Flight Equations". Set height to 0 and factor
     * out time; the remaining equation gives twice the vertical launch speed divided by gravity.
     *
     * <p>A level throw, angle 0, gives 0, because it is at launch height only at the start. To throw from a height, use
     * {@link #throwPosition} and {@link #throwHeight}.
     *
     * @param speed launch speed in m/s, 0 or more
     * @param angle radians above level, from 0 to pi/2 inclusive
     * @param gravity m/s2, 0 or more
     * @return s, or empty if gravity is 0
     */
    public Optional<Double> flightTime(double speed, double angle, double gravity) {
        checkThrow(speed, angle);
        Guard.zeroOrMore(gravity, "gravity");
        if (gravity == 0) {
            return Optional.empty();
        }
        return Optional.of(Guard.finite(2 * (speed * Math.sin(angle) / gravity), "flight time"));
    }

    /**
     * Greatest height: vertical launch speed squared divided by twice gravity.
     * Source: NASA Glenn, "Ballistic Flight Equations".
     *
     * @param speed launch speed in m/s, 0 or more
     * @param angle radians above level, from 0 to pi/2 inclusive
     * @param gravity m/s2, 0 or more
     * @return m above the start, or empty if gravity is 0
     */
    public Optional<Double> greatestHeight(double speed, double angle, double gravity) {
        checkThrow(speed, angle);
        Guard.zeroOrMore(gravity, "gravity");
        if (gravity == 0) {
            return Optional.empty();
        }
        double vertical = speed * Math.sin(angle);
        return Optional.of(Guard.finite((0.5 * vertical) * (vertical / gravity), "greatest height"));
    }

    /**
     * Range on flat ground. Source: NASA Glenn, "Ballistic Flight Equations". Use horizontal position at return
     * time: horizontal launch speed times twice the vertical launch speed divided by gravity.
     *
     * <p>The ground is at launch height, so a level throw, angle 0, gives 0. To throw from a height, use
     * {@link #throwPosition} and {@link #throwHeight}.
     *
     * @param speed launch speed in m/s, 0 or more
     * @param angle radians above level, from 0 to pi/2 inclusive
     * @param gravity m/s2, 0 or more
     * @return m, or empty if gravity is 0
     */
    public Optional<Double> range(double speed, double angle, double gravity) {
        checkThrow(speed, angle);
        Guard.zeroOrMore(gravity, "gravity");
        if (gravity == 0) {
            return Optional.empty();
        }
        double horizontal = horizontalSpeed(speed, angle);
        double vertical = speed * Math.sin(angle);
        if (horizontal == 0) {
            return Optional.of(0.0);
        }
        return Optional.of(Guard.finite(2 * (horizontal * (vertical / gravity)), "range"));
    }

    /**
     * Adds speeds on the same line for motion far below light speed. Source: NASA Goddard, "Frames of Reference: The Basics".
     *
     * @param firstSpeed m/s along the line, may be negative
     * @param secondSpeed m/s along the line, may be negative
     * @return combined speed in m/s, may be negative
     * @throws DomainException if either input or the sum reaches light speed in either direction
     */
    public double addSpeeds(double firstSpeed, double secondSpeed) {
        belowLightSpeed(Guard.finite(firstSpeed, "first speed"), "first speed");
        belowLightSpeed(Guard.finite(secondSpeed, "second speed"), "second speed");
        double combined = firstSpeed + secondSpeed;
        belowLightSpeed(combined, "combined speed");
        return combined;
    }

    static void belowLightSpeed(double speed, String name) {
        if (Math.abs(speed) >= Constants.LIGHT_SPEED) {
            throw new DomainException(name + " must be far below light speed for this classical formula: " + speed);
        }
    }

    private static void checkThrow(double speed, double angle) {
        Guard.zeroOrMore(speed, "speed");
        Guard.atMost(Guard.zeroOrMore(angle, "angle"), Math.PI / 2, "angle");
    }

    private static double horizontalSpeed(double speed, double angle) {
        return angle == Math.PI / 2 ? 0 : speed * Math.cos(angle);
    }
}
