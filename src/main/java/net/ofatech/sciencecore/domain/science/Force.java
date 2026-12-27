package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Forces, momentum, and ideal machines and collisions in SI units, for speeds far below light speed.
 *
 * @since API 1.0.0
 */
public final class Force {

    Force() {}

    /**
     * Pressure: normal force divided by area. Source: Millikan and Gale, "A First Course in Physics",
     * page 13, equation 2.
     *
     * @param force N, 0 or more
     * @param area m2, above 0
     * @return Pa
     */
    public double pressure(double force, double area) {
        Guard.zeroOrMore(force, "force");
        Guard.aboveZero(area, "area");
        double result = force / area;
        return result == 0 ? 0 : Guard.finite(result, "pressure");
    }

    /**
     * Net force: mass times acceleration. Source: DOE, "Classical Physics", PDF page 104.
     *
     * @param mass kg, above 0
     * @param acceleration m/s2, 0 or more
     * @return N
     */
    public double fromAcceleration(double mass, double acceleration) {
        Guard.aboveZero(mass, "mass");
        Guard.zeroOrMore(acceleration, "acceleration");
        return Guard.finite(mass * acceleration, "force");
    }

    /**
     * Momentum on a line: mass times signed speed. Source: DOE, "Classical Physics", equation 3-3.
     *
     * @param mass kg, above 0
     * @param speed m/s along the line, may be negative
     * @return kg m/s along the line, may be negative
     */
    public double momentum(double mass, double speed) {
        Guard.aboveZero(mass, "mass");
        Guard.finite(speed, "speed");
        return Guard.finite(mass * speed, "momentum");
    }

    /**
     * Impulse: average force times time. Source: DOE, "Classical Physics", equation 3-6. Multiply both sides of
     * force = change in momentum / time by time to get the impulse.
     *
     * @param force N, 0 or more
     * @param time s, 0 or more
     * @return N s
     */
    public double impulse(double force, double time) {
        Guard.zeroOrMore(force, "force");
        Guard.zeroOrMore(time, "time");
        return Guard.finite(force * time, "impulse");
    }

    /**
     * Average stopping force over a distance; the peak may be higher. Source: DOE, "Classical Physics", PDF page
     * 133 and equation 5-3. Set work to the kinetic energy lost and divide by stopping distance.
     *
     * @param mass kg, above 0
     * @param speed starting speed in m/s, 0 or more
     * @param distance stopping distance in m, above 0
     * @return N
     */
    public double stoppingForceByDistance(double mass, double speed, double distance) {
        Guard.aboveZero(mass, "mass");
        Guard.zeroOrMore(speed, "speed");
        Guard.aboveZero(distance, "distance");
        return Guard.finite((0.5 * mass * speed) * (speed / distance), "stopping force");
    }

    /**
     * Average stopping force over a time; the peak may be higher. Source: DOE, "Classical Physics", equations
     * 3-3 and 3-6. The magnitude of momentum lost on stopping is mass times speed; divide by stopping time.
     *
     * @param mass kg, above 0
     * @param speed starting speed in m/s, 0 or more
     * @param time stopping time in s, above 0
     * @return N
     */
    public double stoppingForceByTime(double mass, double speed, double time) {
        Guard.aboveZero(mass, "mass");
        Guard.zeroOrMore(speed, "speed");
        Guard.aboveZero(time, "time");
        return Guard.finite(mass * (speed / time), "stopping force");
    }

    /**
     * Common speed after two bodies stick together: total momentum divided by combined mass.
     * Source: DOE, "Classical Physics", equation 3-11.
     *
     * @param firstMass kg, above 0
     * @param firstSpeed m/s along the line, may be negative
     * @param secondMass kg, above 0
     * @param secondSpeed m/s along the same line, may be negative
     * @return m/s along the line, may be negative
     */
    public double stickingCollision(double firstMass, double firstSpeed, double secondMass, double secondSpeed) {
        Guard.aboveZero(firstMass, "first mass");
        Guard.finite(firstSpeed, "first speed");
        Guard.aboveZero(secondMass, "second mass");
        Guard.finite(secondSpeed, "second speed");
        double total = Guard.finite(firstMass + secondMass, "combined mass");
        return Guard.finite((firstMass * firstSpeed + secondMass * secondSpeed) / total, "sticking collision speed");
    }

    /**
     * Speeds after a head-on collision without loss or outside force.
     * Source: DOE, "Classical Physics", PDF page 90. Factoring the conserved squared speeds and using conserved
     * momentum gives the reversal of relative speed: the final second speed minus the final first speed equals
     * the initial first speed minus the initial second speed. Solve that with the total momentum equation.
     *
     * @param firstMass kg, above 0
     * @param firstSpeed m/s along the line, may be negative
     * @param secondMass kg, above 0
     * @param secondSpeed m/s along the same line, may be negative
     * @return speeds in m/s along the line, in body order; either may be negative
     */
    public CollisionSpeeds elasticCollision(
            double firstMass, double firstSpeed, double secondMass, double secondSpeed) {
        Guard.aboveZero(firstMass, "first mass");
        Guard.finite(firstSpeed, "first speed");
        Guard.aboveZero(secondMass, "second mass");
        Guard.finite(secondSpeed, "second speed");
        double total = Guard.finite(firstMass + secondMass, "combined mass");
        double difference = (firstMass - secondMass) / total;
        double first = difference * firstSpeed + (2 * (secondMass / total)) * secondSpeed;
        double second = (2 * (firstMass / total)) * firstSpeed - difference * secondSpeed;
        return new CollisionSpeeds(
                Guard.finite(first, "first collision speed"), Guard.finite(second, "second collision speed"));
    }

    /**
     * The most static friction can hold on dry surfaces; the force acting now can be less.
     * Source: DOE, "Classical Physics", equation 4-5.
     *
     * @param coefficient static friction coefficient, 0 or more
     * @param normalForce N, 0 or more
     * @return maximum static friction in N
     */
    public double maximumStaticFriction(double coefficient, double normalForce) {
        Guard.zeroOrMore(coefficient, "coefficient");
        Guard.zeroOrMore(normalForce, "normal force");
        return Guard.finite(coefficient * normalForce, "maximum static friction");
    }

    /**
     * Sliding friction on dry surfaces: kinetic coefficient times normal force.
     * Source: DOE, "Classical Physics", equation 4-6.
     *
     * @param coefficient kinetic friction coefficient, 0 or more
     * @param normalForce N, 0 or more
     * @return kinetic friction in N
     */
    public double kineticFriction(double coefficient, double normalForce) {
        Guard.zeroOrMore(coefficient, "coefficient");
        Guard.zeroOrMore(normalForce, "normal force");
        return Guard.finite(coefficient * normalForce, "kinetic friction");
    }

    /**
     * Normal force when only weight presses a body onto a slope.
     * Source: DOE, "Classical Physics", PDF page 114, for splitting forces into components. In axes turned with
     * the slope, gravity makes the slope angle with the normal, so the perpendicular component is weight times cosine.
     *
     * @param mass kg, above 0
     * @param gravity m/s2, 0 or more
     * @param angle radians above level, from 0 up to but not including pi/2
     * @return normal force in N
     */
    public double slopeNormal(double mass, double gravity, double angle) {
        checkSlope(mass, gravity, angle);
        return Guard.finite(mass * (gravity * Math.cos(angle)), "slope normal");
    }

    /**
     * Downhill pull from weight alone. Source: DOE, "Classical Physics", PDF page 114, for splitting forces into
     * components. The downhill component is opposite the slope angle in the weight triangle: weight times sine.
     *
     * @param mass kg, above 0
     * @param gravity m/s2, 0 or more
     * @param angle radians above level, from 0 up to but not including pi/2
     * @return downhill pull in N
     */
    public double slopePull(double mass, double gravity, double angle) {
        checkSlope(mass, gravity, angle);
        return Guard.finite(mass * (gravity * Math.sin(angle)), "slope pull");
    }

    /**
     * Tension of a rope holding weight while a second, level rope takes the sideways pull.
     * Source: DOE, "Classical Physics", PDF pages 113–114. Vertical balance gives tension times sine = weight;
     * divide by sine for the tension.
     *
     * @param weight N, 0 or more
     * @param angle radians above level, above 0 and at most pi/2
     * @return tension in N
     */
    public double ropeTension(double weight, double angle) {
        Guard.zeroOrMore(weight, "weight");
        Guard.atMost(Guard.aboveZero(angle, "angle"), Math.PI / 2, "angle");
        return Guard.finite(weight / Math.sin(angle), "rope tension");
    }

    /**
     * Rocket thrust: exhaust flow times speed plus exit area times the pressure difference.
     * Source: NASA Glenn, "Thrust Equation", rocket form.
     *
     * @param flow exhaust mass flow in kg/s, 0 or more
     * @param exhaustSpeed m/s, 0 or more
     * @param exitArea m2, 0 or more
     * @param exitPressure Pa, 0 or more
     * @param outsidePressure Pa, 0 or more
     * @return N; higher outside pressure lowers thrust and can make it negative
     */
    public double rocketThrust(
            double flow, double exhaustSpeed, double exitArea, double exitPressure, double outsidePressure) {
        Guard.zeroOrMore(flow, "flow");
        Guard.zeroOrMore(exhaustSpeed, "exhaust speed");
        Guard.zeroOrMore(exitArea, "exit area");
        Guard.zeroOrMore(exitPressure, "exit pressure");
        Guard.zeroOrMore(outsidePressure, "outside pressure");
        return Guard.finite(flow * exhaustSpeed + exitArea * (exitPressure - outsidePressure), "rocket thrust");
    }

    /**
     * Lift: half density times speed squared times lift number times area. Source: NASA Glenn, "Lift Equation".
     *
     * @param liftNumber lift coefficient as a magnitude, 0 or more
     * @param density kg/m3, 0 or more
     * @param speed m/s through the air, 0 or more
     * @param area m2 used to define the lift number, 0 or more
     * @return lift in N
     */
    public double lift(double liftNumber, double density, double speed, double area) {
        Guard.zeroOrMore(liftNumber, "lift number");
        Guard.zeroOrMore(density, "density");
        Guard.zeroOrMore(speed, "speed");
        Guard.zeroOrMore(area, "area");
        return Guard.finite(0.5 * density * speed * speed * liftNumber * area, "lift");
    }

    /**
     * Load balanced by an ideal lever. Source: Millikan and Gale, "A First Course in Physics", page 137, equation 4.
     * Effort times effort arm equals load times load arm; divide by load arm.
     *
     * @param effort N, 0 or more
     * @param effortArm perpendicular distance in m from the pivot to the effort's line, above 0
     * @param loadArm perpendicular distance in m from the pivot to the load's line, above 0
     * @return balanced load in N
     */
    public double lever(double effort, double effortArm, double loadArm) {
        Guard.zeroOrMore(effort, "effort");
        Guard.aboveZero(effortArm, "effort arm");
        Guard.aboveZero(loadArm, "load arm");
        return Guard.finite(effort * effortArm / loadArm, "lever load");
    }

    /**
     * Effort needed to hold a load on an ideal pulley. Source: Millikan and Gale, "A First Course in Physics",
     * page 135. Equate effort times pull distance to load times lift distance, which is pull distance divided by
     * the number of supporting ropes. Cancel pull distance to get load divided by rope count.
     *
     * @param load N, 0 or more
     * @param supportingRopes number of vertical rope strands supporting the load, above 0
     * @return effort in N
     */
    public double pulley(double load, int supportingRopes) {
        Guard.zeroOrMore(load, "load");
        Guard.aboveZero(supportingRopes, "supporting ropes");
        return Guard.finite(load / supportingRopes, "pulley effort");
    }

    /**
     * Force of a stretched straight spring: stiffness times stretch. The spring must not be overstretched: past that,
     * the force no longer grows in step with the stretch.
     * Source: Millikan, "Mechanics, Molecular Physics and Heat", pages 89 and 90, where the force constant is force
     * divided by stretch.
     *
     * @param stiffness N/m, above 0
     * @param stretch m from the resting length, 0 or more
     * @return N, pulling back towards the resting length
     */
    public double spring(double stiffness, double stretch) {
        Guard.aboveZero(stiffness, "stiffness");
        Guard.zeroOrMore(stretch, "stretch");
        return Guard.finite(stiffness * stretch, "spring force");
    }

    /**
     * Rolling friction of a wheel that rolls steadily: coefficient times normal force. Source: US Army and Marine Corps,
     * "Earthmoving Operations", TM 3-34.62/MCRP 3-40D.9, page 39, which gives it as pounds per ton of weight, a plain
     * share. On level ground the normal force is the weight. Using the normal force on a slope is ScienceCore's own note.
     *
     * @param coefficient for one wheel on one ground, 0 or more; not a coefficient of static or kinetic friction
     * @param normalForce N, 0 or more
     * @return newton
     */
    public double rollingFriction(double coefficient, double normalForce) {
        Guard.zeroOrMore(coefficient, "coefficient");
        Guard.zeroOrMore(normalForce, "normal force");
        double result = coefficient * normalForce;
        return result == 0 ? 0 : Guard.finite(result, "rolling friction");
    }

    /** The signed speeds in m/s after a head-on elastic collision, in the order the bodies were passed. */
    public record CollisionSpeeds(double first, double second) {}

    private static void checkSlope(double mass, double gravity, double angle) {
        Guard.aboveZero(mass, "mass");
        Guard.zeroOrMore(gravity, "gravity");
        if (Guard.zeroOrMore(angle, "angle") >= Math.PI / 2) {
            throw new DomainException("angle must be below pi/2 radians: " + angle);
        }
    }
}
