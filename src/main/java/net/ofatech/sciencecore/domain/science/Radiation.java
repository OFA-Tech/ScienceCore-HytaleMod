package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * How radiation gets weaker, with distance, with time and behind a shield, and the energy that holds an atom together.
 * It says nothing about what a dose does.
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

    /**
     * Energy from mass: mass times light speed squared. All of the mass is turned into energy.
     * Source: DOE-HDBK-1019/1-93, "Nuclear Physics and Reactor Theory", Volume 1, PDF page 42,
     * Einstein's mass-energy relation E = mc^2.
     *
     * @param mass kg, 0 or more
     * @return J
     * @throws DomainException if the mass is not finite or below 0, or the result is not finite
     */
    public double energyFromMass(double mass) {
        double m = Guard.zeroOrMore(mass, "mass");
        double result = m * Constants.LIGHT_SPEED * Constants.LIGHT_SPEED;
        double checked = Guard.finite(result, "energy from mass");
        return checked == 0 ? 0 : checked;
    }

    /**
     * Missing mass of an atom: protons times (proton plus electron) plus neutrons times neutron, minus the mass of
     * the whole atom. It leaves out the energy that holds the electrons, so a measured hydrogen mass gives a tiny value
     * above 0. Source: DOE-HDBK-1019/1-93, "Nuclear Physics and
     * Reactor Theory", Volume 1, equation 1-1, PDF page 41.
     *
     * @param protons 0 or more
     * @param neutrons 0 or more, not both zero together with protons
     * @param atomMass kg, the mass of the whole atom, electrons included, above 0
     * @return kg, 0 or more
     * @throws DomainException if a count is below 0, both counts are 0, or the atom mass is not finite, not above 0,
     *     or heavier than its parts
     */
    public double missingMass(int protons, int neutrons, double atomMass) {
        if (protons < 0) {
            throw new DomainException("protons must be 0 or more, not " + protons);
        }
        if (neutrons < 0) {
            throw new DomainException("neutrons must be 0 or more, not " + neutrons);
        }
        if (protons == 0 && neutrons == 0) {
            throw new DomainException("protons and neutrons must not both be 0");
        }
        Guard.aboveZero(atomMass, "atom mass");
        double parts = protons * (Constants.PROTON_MASS + Constants.ELECTRON_MASS) + neutrons * Constants.NEUTRON_MASS;
        double missing = parts - atomMass;
        if (missing < 0) {
            throw new DomainException(
                    "atom mass must not be above the mass of its parts, " + parts + ", not " + atomMass);
        }
        return missing;
    }

    /**
     * Binding energy of an atom: its missing mass times light speed squared. Follows from energy from mass and
     * missing mass. Source: DOE-HDBK-1019/1-93, "Nuclear Physics and Reactor Theory", Volume 1, equation 1-2,
     * PDF page 43.
     *
     * @param protons 0 or more
     * @param neutrons 0 or more, not both zero together with protons
     * @param atomMass kg, the mass of the whole atom, electrons included, above 0
     * @return J
     * @throws DomainException as for {@link #missingMass(int, int, double)} and {@link #energyFromMass(double)}
     */
    public double bindingEnergy(int protons, int neutrons, double atomMass) {
        return energyFromMass(missingMass(protons, neutrons, atomMass));
    }
}
