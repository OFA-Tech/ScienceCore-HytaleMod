package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * How radiation gets weaker: with distance, with time and behind a shield. It says nothing about what a dose does.
 *
 * @since API 1.0.0
 */
public final class Radiation {

    Radiation() {}

    /**
     * Rate at another distance from a small source: I1 d1^2 / d2^2. Source: OSHA, "Ionizing Radiation Equations".
     *
     * @param rate measured at the first distance, in any unit; 0 if there is none
     * @param measuredAt the first distance, in any unit
     * @param distance the other distance, in the same unit
     * @return the rate there, in the unit of {@code rate}
     * @throws DomainException if the rate is below 0, or a distance is not above 0
     */
    public double atDistance(double rate, double measuredAt, double distance) {
        double times = Guard.aboveZero(measuredAt, "measuredAt") / Guard.aboveZero(distance, "distance");
        return Guard.zeroOrMore(rate, "rate") * (times * times);
    }

    /**
     * What is left of a radioactive material, or of its activity: A0 / 2^(t / T). Source: OSHA, "Ionizing Radiation
     * Equations".
     *
     * @param amount at the start, in any unit
     * @param halfLife in any unit of time
     * @param time that went by, in the same unit
     * @return what is left, in the unit of {@code amount}
     * @throws DomainException if the amount or the time is below 0, or the half-life is not above 0
     */
    public double left(double amount, double halfLife, double time) {
        double halfLives = Guard.zeroOrMore(time, "time") / Guard.aboveZero(halfLife, "half-life");
        return Guard.zeroOrMore(amount, "amount") * Math.pow(0.5, halfLives);
    }

    /**
     * Rate behind a shield, for a narrow beam of gamma rays of one energy: I0 e^(-(mu/rho) rho x). A real wall lets more
     * through, because rays scatter in it. Source: OSHA, "Ionizing Radiation Equations", which writes it as I0 / 2^(x / HVL);
     * the thickness that halves the rate, HVL, is ln 2 / ((mu/rho) rho).
     *
     * @param rate in front of the shield, in any unit
     * @param coefficient mass attenuation coefficient of the material for that energy, m2/kg; or cm2/g with the density in
     *     g/cm3 and the thickness in cm
     * @param density kg/m3
     * @param thickness m; 0 is no shield
     * @return the rate behind it, in the unit of {@code rate}
     * @throws DomainException if the rate or the thickness is below 0, or another value is not above 0
     */
    public double behindShield(double rate, double coefficient, double density, double thickness) {
        double depth = Guard.aboveZero(coefficient, "coefficient")
                * Guard.aboveZero(density, "density")
                * Guard.zeroOrMore(thickness, "thickness");
        return Guard.zeroOrMore(rate, "rate") * Math.exp(-depth);
    }
}
