package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Electricity in SI units. Source: DOE, "Electrical Science".
 *
 * @since API 1.0.0
 */
public final class Electricity {

    /** N m2/C2. NIST does not print it, so it comes from the permittivity of empty space. */
    private static final double CHARGE = 1 / (4 * Math.PI * Constants.VACUUM_PERMITTIVITY);

    Electricity() {}

    /**
     * Voltage: current times resistance. Source: DOE, "Electrical Science", PDF page 35, equation 1-2.
     *
     * @param current ampere, may be negative for direction
     * @param resistance ohm, 0 or more
     * @return volt
     */
    public double voltage(double current, double resistance) {
        Guard.finite(current, "current");
        Guard.zeroOrMore(resistance, "resistance");
        double result = current * resistance;
        return result == 0 ? 0 : Guard.finite(result, "voltage");
    }

    /**
     * Current: voltage divided by resistance. Source: DOE, "Electrical Science", PDF page 35, equation 1-3.
     *
     * @param voltage volt, may be negative for direction
     * @param resistance ohm, above 0
     * @return ampere
     */
    public double current(double voltage, double resistance) {
        Guard.finite(voltage, "voltage");
        Guard.aboveZero(resistance, "resistance");
        double result = voltage / resistance;
        return result == 0 ? 0 : Guard.finite(result, "current");
    }

    /**
     * Resistance: voltage divided by current. Source: DOE, "Electrical Science", PDF page 36, equation 1-4. Voltage and
     * current with opposite signs are refused, because the resistance would be below 0.
     *
     * @param voltage volt, may be negative for direction
     * @param current ampere, not 0, may be negative for direction
     * @return ohm
     */
    public double resistance(double voltage, double current) {
        Guard.finite(voltage, "voltage");
        Guard.finite(current, "current");
        if (current == 0) {
            throw new DomainException(
                    "current must not be 0, because the resistance cannot be known without a current");
        }
        double result = voltage / current;
        if (voltage != 0 && voltage < 0 != current < 0) {
            throw new DomainException(
                    "resistance must be 0 or more, but voltage and current have opposite signs, so it would be below 0");
        }
        return result == 0 ? 0 : Guard.finite(result, "resistance");
    }

    /**
     * Power: voltage times current. Source: DOE, "Electrical Science", PDF page 37, equation 1-6.
     *
     * @param voltage volt, may be negative for direction
     * @param current ampere, may be negative for direction
     * @return watt, may be negative when the part gives power back
     */
    public double power(double voltage, double current) {
        Guard.finite(voltage, "voltage");
        Guard.finite(current, "current");
        double result = voltage * current;
        return result == 0 ? 0 : Guard.finite(result, "power");
    }

    /**
     * Heat from a wire: current squared times resistance. Source: DOE, "Electrical Science", PDF page 38, equation 1-7.
     *
     * @param current ampere, may be negative for direction
     * @param resistance ohm, 0 or more
     * @return watt, never below 0
     */
    public double wireHeat(double current, double resistance) {
        Guard.finite(current, "current");
        Guard.zeroOrMore(resistance, "resistance");
        double result = current * (current * resistance);
        return result == 0 ? 0 : Guard.finite(result, "wire heat");
    }

    /**
     * Resistance of a wire: resistivity times length divided by area. Source: DOE, "Electrical Science", PDF page 107,
     * equation 2-1.
     *
     * @param resistivity ohm m, 0 or more
     * @param length m, 0 or more
     * @param area m2, above 0
     * @return ohm
     */
    public double wireResistance(double resistivity, double length, double area) {
        Guard.zeroOrMore(resistivity, "resistivity");
        Guard.zeroOrMore(length, "length");
        Guard.aboveZero(area, "area");
        double result = Calculations.ratio(resistivity, length, 1, area, 1);
        return result == 0 ? 0 : Guard.finite(result, "wire resistance");
    }

    /**
     * Resistance after warming: resistance times (1 plus coefficient times warming). Source: DOE, "Electrical
     * Science", PDF page 109, equation 2-2. An approximation; an answer below 0 is refused, because it has ended there.
     *
     * @param resistance ohm at 20 C, 0 or more
     * @param coefficient per kelvin from 20 C, may be negative
     * @param warming degrees above 20 C, may be negative
     * @return ohm
     */
    public double warmResistance(double resistance, double coefficient, double warming) {
        Guard.zeroOrMore(resistance, "resistance");
        Guard.finite(coefficient, "coefficient");
        Guard.finite(warming, "warming");
        double factor = 1 + coefficient * warming;
        if (resistance > 0 && factor < 0) {
            throw new DomainException("warm resistance must be 0 or more, but the factor is " + factor);
        }
        double result = Double.isFinite(factor)
                ? resistance * factor
                : Calculations.ratio(resistance, coefficient, warming, 1, 1);
        return result == 0 ? 0 : Guard.finite(result, "warm resistance");
    }

    /**
     * Resistances in a row: the sum. Source: DOE, "Electrical Science", PDF page 114, equation 2-3.
     *
     * @param resistances ohm, each 0 or more
     * @return ohm
     */
    public double inRow(double... resistances) {
        if (resistances == null || resistances.length == 0) {
            throw new DomainException("resistance list must not be empty");
        }
        double sum = 0;
        for (double r : resistances) {
            Guard.zeroOrMore(r, "resistance");
            sum += r;
        }
        return Guard.finite(sum, "in row");
    }

    /**
     * Resistances side by side: one over the total is the sum of one over each. A 0 in the list makes the
     * total 0. Source: DOE, "Electrical Science", PDF page 124, equation 2-10.
     *
     * @param resistances ohm, each 0 or more
     * @return ohm
     */
    public double sideBySide(double... resistances) {
        if (resistances == null || resistances.length == 0) {
            throw new DomainException("resistance list must not be empty");
        }
        double smallest = Double.POSITIVE_INFINITY;
        for (double r : resistances) {
            Guard.zeroOrMore(r, "resistance");
            smallest = Math.min(smallest, r);
        }
        if (smallest == 0) {
            return 0;
        }
        double sum = 0;
        for (double r : resistances) {
            sum += smallest / r;
        }
        return smallest / sum;
    }

    /**
     * Charge: capacitance times voltage. Source: DOE, "Electrical Science", PDF page 38, equation 1-10.
     *
     * @param capacitance farad, 0 or more
     * @param voltage volt, may be negative for direction
     * @return coulomb
     */
    public double charge(double capacitance, double voltage) {
        Guard.zeroOrMore(capacitance, "capacitance");
        Guard.finite(voltage, "voltage");
        double result = capacitance * voltage;
        return result == 0 ? 0 : Guard.finite(result, "charge");
    }

    /**
     * Force between two charges: k times the first charge times the second charge divided by distance squared. For
     * small charged bodies in empty space. Above 0 pushes apart, below 0 pulls together. The charges are multiplied;
     * the sign of the product gives the direction. Source: DOE, "Electrical Science", PDF page 26, equation 1-1,
     * which prints a minus between the charges although its text says product.
     *
     * @param firstCharge coulomb, may be negative
     * @param secondCharge coulomb, may be negative
     * @param distance m between the centres, above 0
     * @return newton
     */
    public double chargeForce(double firstCharge, double secondCharge, double distance) {
        Guard.finite(firstCharge, "first charge");
        Guard.finite(secondCharge, "second charge");
        Guard.aboveZero(distance, "distance");
        double result = Calculations.ratio(CHARGE, firstCharge, secondCharge, distance, distance);
        return result == 0 ? 0 : Guard.finite(result, "charge force");
    }

    /**
     * Energy held by a capacitor: half of capacitance times voltage squared. Follows from DOE, "Electrical Science",
     * volume 1, equations 1-6 and 1-10: power is voltage times current, and the current is capacitance times the change
     * of voltage per second. Added up from 0 to the final voltage, that gives the half.
     *
     * @param capacitance farad, 0 or more
     * @param voltage volt, may be negative for direction
     * @return joule, never below 0
     */
    public double capacitorEnergy(double capacitance, double voltage) {
        Guard.zeroOrMore(capacitance, "capacitance");
        Guard.finite(voltage, "voltage");
        double result = Calculations.ratio(capacitance, voltage, voltage, 2, 1);
        return result == 0 ? 0 : Guard.finite(result, "capacitor energy");
    }

    /**
     * Energy held by a coil whose core is not full: half of inductance times current squared. Follows from DOE,
     * "Electrical Science", volume 1, equations 1-6 and 1-9, in the same way as {@link #capacitorEnergy}: the voltage
     * is inductance times the change of current per second.
     *
     * @param inductance henry, 0 or more
     * @param current ampere, may be negative for direction
     * @return joule, never below 0
     */
    public double coilEnergy(double inductance, double current) {
        Guard.zeroOrMore(inductance, "inductance");
        Guard.finite(current, "current");
        double result = Calculations.ratio(inductance, current, current, 2, 1);
        return result == 0 ? 0 : Guard.finite(result, "coil energy");
    }

    /**
     * Time constant of one resistance and one capacitor: resistance times capacitance. Follows from DOE, "Electrical
     * Science", volume 1, equations 1-2 and 1-10, see {@link #charging}. Volume 2, PDF page 36, equation 3-13, prints
     * the same.
     *
     * @param resistance ohm, 0 or more
     * @param capacitance farad, above 0
     * @return s
     */
    public double capacitorTime(double resistance, double capacitance) {
        Guard.zeroOrMore(resistance, "resistance");
        Guard.aboveZero(capacitance, "capacitance");
        double result = resistance * capacitance;
        return result == 0 ? 0 : Guard.finite(result, "capacitor time");
    }

    /**
     * Time constant of one coil and one resistance: inductance divided by resistance. Follows from DOE, "Electrical
     * Science", volume 1, equations 1-2 and 1-9, see {@link #charging}. Volume 2, PDF page 25, equation 3-5, prints
     * the same.
     *
     * @param inductance henry, above 0
     * @param resistance ohm, above 0
     * @return s
     */
    public double coilTime(double inductance, double resistance) {
        Guard.aboveZero(inductance, "inductance");
        Guard.aboveZero(resistance, "resistance");
        return Guard.finite(inductance / resistance, "coil time");
    }

    /**
     * Voltage of a capacitor, or current of a coil, that starts empty on a steady supply: final value times (1 - e^(-time
     * / time constant)). Follows from DOE, "Electrical Science", volume 1, equations 1-2, 1-9 and 1-10: the resistance
     * takes the part of the supply that is still missing, so that part shrinks at a rate of 1 / time constant.
     *
     * @param finalValue volt or ampere, may be negative for direction
     * @param time s, 0 or more
     * @param timeConstant s, above 0, from {@link #capacitorTime} or {@link #coilTime}
     * @return in the unit of the final value
     */
    public double charging(double finalValue, double time, double timeConstant) {
        Guard.finite(finalValue, "final value");
        Guard.zeroOrMore(time, "time");
        Guard.aboveZero(timeConstant, "time constant");
        double share = time / timeConstant;
        // below 1e-16, 1 - e^-share is the share itself, which alone could be too small for a double
        double result = share < 1e-16
                ? Calculations.ratio(finalValue, time, 1, timeConstant, 1)
                : finalValue * -Math.expm1(-share);
        return result == 0 ? 0 : result;
    }

    /**
     * Voltage of a capacitor, or current of a coil, that empties without a supply: start value times e^(-time / time
     * constant). Follows in the same way as {@link #charging}.
     *
     * @param startValue volt or ampere, may be negative for direction
     * @param time s, 0 or more
     * @param timeConstant s, above 0, from {@link #capacitorTime} or {@link #coilTime}
     * @return in the unit of the start value
     */
    public double emptying(double startValue, double time, double timeConstant) {
        Guard.finite(startValue, "start value");
        Guard.zeroOrMore(time, "time");
        Guard.aboveZero(timeConstant, "time constant");
        // in two halves, because e^-share alone can be too small for a double when the answer is not
        double half = Math.exp(-(time / timeConstant) / 2);
        double result = startValue * half * half;
        return result == 0 ? 0 : result;
    }
}
