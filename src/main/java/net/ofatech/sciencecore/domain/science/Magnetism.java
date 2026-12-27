package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Magnetism in SI units. Source: DOE, "Electrical Science".
 *
 * @since API 1.0.0
 */
public final class Magnetism {

    Magnetism() {}

    /**
     * Magnetic flux density: the flux through a section at right angles to the field, divided by the area of that
     * section. The flux may be below 0 for direction. Source: DOE, "Electrical Science", PDF page 50, equation 1-11.
     *
     * @param flux weber, may be negative for direction
     * @param area m2, above 0
     * @return tesla, may be negative for direction
     */
    public double fieldFromFlux(double flux, double area) {
        Guard.finite(flux, "flux");
        Guard.aboveZero(area, "area");
        double result = flux / area;
        return result == 0 ? 0 : Guard.finite(result, "field");
    }

    /**
     * Field strength in a long coil, away from its ends: turns times current divided by length. This limit is
     * ScienceCore's own note, not the DOE page. The turns need not be a whole number and the current may be below 0
     * for direction. Source: DOE, "Electrical Science", PDF page 55, equation 1-14.
     *
     * @param turns number of turns, above 0, any finite number
     * @param current ampere, may be negative for direction
     * @param length m, above 0
     * @return ampere per metre, may be negative for direction
     */
    public double coilStrength(double turns, double current, double length) {
        Guard.aboveZero(turns, "turns");
        Guard.finite(current, "current");
        Guard.aboveZero(length, "length");
        double result = Calculations.ratio(turns, current, 1, length, 1);
        return result == 0 ? 0 : Guard.finite(result, "field strength");
    }

    /**
     * Field in a coil: permeability of the core material times the field strength of an empty coil. An iron core
     * fills up at some point (saturation) and this formula does not show it. The caller passes
     * {@link Constants#VACUUM_PERMEABILITY} for an empty coil. Source: DOE, "Electrical Science", PDF page 61,
     * equation 1-18, with 1-14.
     *
     * @param permeability H/m, above 0
     * @param turns number of turns, above 0
     * @param current ampere, may be negative for direction
     * @param length m, above 0
     * @return tesla, may be negative for direction
     */
    public double coilField(double permeability, double turns, double current, double length) {
        Guard.aboveZero(permeability, "permeability");
        Guard.aboveZero(turns, "turns");
        Guard.finite(current, "current");
        Guard.aboveZero(length, "length");
        double result = Calculations.ratio(permeability, turns, current, length, 1);
        return result == 0 ? 0 : Guard.finite(result, "field");
    }

    /**
     * Average voltage induced while the flux changes: minus turns times the flux change divided by the time. A
     * positive change gives a negative voltage and the other way round. Source: DOE, "Electrical Science", PDF page
     * 63, equation 1-20.
     *
     * @param turns number of turns, above 0
     * @param fluxChange weber, may be negative for direction
     * @param time s, above 0
     * @return volt, average over the time, may be negative
     */
    public double voltageFromFlux(double turns, double fluxChange, double time) {
        Guard.aboveZero(turns, "turns");
        Guard.finite(fluxChange, "flux change");
        Guard.aboveZero(time, "time");
        double result = -Calculations.ratio(turns, fluxChange, 1, time, 1);
        return result == 0 ? 0 : Guard.finite(result, "voltage");
    }

    /**
     * Average voltage induced while the current through an inductance changes: minus inductance times the current
     * change divided by the time. A positive change gives a negative voltage and the other way round. Inductance 0
     * gives 0. Source: DOE, "Electrical Science", PDF page 38, equation 1-9.
     *
     * @param inductance henry, 0 or more
     * @param currentChange ampere, may be negative for direction
     * @param time s, above 0
     * @return volt, average over the time, may be negative
     */
    public double voltageFromCurrent(double inductance, double currentChange, double time) {
        Guard.zeroOrMore(inductance, "inductance");
        Guard.finite(currentChange, "current change");
        Guard.aboveZero(time, "time");
        double result = -Calculations.ratio(inductance, currentChange, 1, time, 1);
        return result == 0 ? 0 : Guard.finite(result, "voltage");
    }

    /**
     * Field beside a long straight wire: permeability times current divided by (2 pi times distance). Source: Edward B.
     * Rosa, "The Self and Mutual Inductances of Linear Conductors", page 303, equation 1. That one is for a wire with
     * ends. With both ends far away it becomes 2 times current divided by distance in the old units, which is this in SI.
     *
     * @param permeability H/m of what is around the wire, above 0; {@link Constants#VACUUM_PERMEABILITY} for air or
     *     empty space
     * @param current ampere, may be negative for direction
     * @param distance m from the middle of the wire to a point outside it, above 0 and small beside the wire's length
     * @return tesla, may be negative for direction
     */
    public double wireField(double permeability, double current, double distance) {
        Guard.aboveZero(permeability, "permeability");
        Guard.finite(current, "current");
        Guard.aboveZero(distance, "distance");
        double result = Calculations.ratio(permeability, current, 1, 2 * Math.PI, distance);
        return result == 0 ? 0 : Guard.finite(result, "field");
    }

    /**
     * Force on a straight wire at right angles to an even field: field times current times length. For a wire at another
     * angle, pass only the part of the field at right angles to it. Source: Millikan and Mills, "A Short University
     * Course in Electricity, Sound, and Light", page 78, equation 2.
     *
     * @param field tesla, may be negative for direction
     * @param current ampere, may be negative for direction
     * @param length m of the wire inside the field, 0 or more
     * @return newton, may be negative for direction
     */
    public double wireForce(double field, double current, double length) {
        Guard.finite(field, "field");
        Guard.finite(current, "current");
        Guard.zeroOrMore(length, "length");
        double result = Calculations.ratio(field, current, length, 1, 1);
        return result == 0 ? 0 : Guard.finite(result, "wire force");
    }
}
