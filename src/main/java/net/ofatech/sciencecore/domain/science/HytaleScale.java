package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Real measures in Hytale's scale. One block is one metre, one played second is one second on the action clock, and one
 * unit of mass is one kilogram: a number in the game is the number in the SI unit. That 1 block = 1 metre is our
 * conclusion from Hytale's own numbers, not something Hytale says. Falling on the ground and the calendar clock are the
 * two exceptions, each with its own call here. Source: plain arithmetic with {@link Unit}, and Hytale's server files
 * (0.8.3) for its gravity and its normal day.
 *
 * @since API 1.0.0
 */
public final class HytaleScale {

    /** Blocks/s2. */
    private static final double HYTALE_GRAVITY = 32;

    private HytaleScale() {}

    /**
     * Where the scale of a quantity comes from.
     *
     * @since API 1.0.0
     */
    public enum Basis {
        /** Hytale's own number, read from the game's files. */
        HYTALE,
        /** A number our mods already use. */
        MODS,
        /** Proposed: nothing in the game uses it yet, never presented as something Hytale does. */
        PROPOSED
    }

    /**
     * A real value in Hytale's scale, on the action clock (1 s real = 1 s played). Temperatures come out in kelvin.
     * Machines and formulas use this number, not {@link #fallAcceleration(double)}. A dose rate comes out per played
     * second on the action clock: it does not include the pace of ScienceCore's radiation bar. To turn a real rate
     * into what the game bar shows per hour played, see {@code RadiationApi.barRate}.
     *
     * @param unit the unit of the real value
     * @param value a real value in that unit
     * @return the same value in Hytale's scale
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the value is not finite, or below zero where
     *     that cannot be
     */
    public static double toGame(Unit unit, double value) {
        Guard.notNull(unit, "unit");
        return unit.toSi(value);
    }

    /**
     * A value from Hytale's scale back to real measures, on the action clock (1 s real = 1 s played). A temperature goes in
     * as kelvin and comes out in the unit asked for.
     *
     * @param unit the unit to give the real value in
     * @param value a value in Hytale's scale
     * @return the real value in that unit
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the input or result is not finite, or the input
     *     is below zero where that cannot be
     */
    public static double toReal(Unit unit, double value) {
        Guard.notNull(unit, "unit");
        return unit.fromSi(value);
    }

    /** Where the scale of a quantity comes from. */
    public static Basis basis(Unit.Quantity quantity) {
        Guard.notNull(quantity, "quantity");
        return switch (quantity) {
            case LENGTH, MASS, TIME, SPEED, ACCELERATION, DENSITY, ANGLE -> Basis.HYTALE;
            case TEMPERATURE,
                    TEMPERATURE_DIFFERENCE,
                    PRESSURE,
                    ENERGY,
                    POWER,
                    ABSORBED_DOSE,
                    DOSE_EQUIVALENT,
                    ACTIVITY,
                    ABSORBED_DOSE_RATE,
                    DOSE_EQUIVALENT_RATE,
                    IRRADIANCE,
                    HEAT_PER_MASS,
                    HEAT_CAPACITY,
                    VOLUME,
                    VOLUME_FLOW,
                    MASS_FLOW,
                    TORQUE,
                    ANGULAR_SPEED,
                    ENERGY_DENSITY -> Basis.MODS;
            case SPECIFIC_HEAT,
                    AREA,
                    FORCE,
                    SOLID_ANGLE,
                    LUMINOUS_INTENSITY,
                    LUMINOUS_FLUX,
                    ILLUMINANCE,
                    LUMINANCE,
                    ELECTRIC_CURRENT,
                    ELECTRIC_CHARGE,
                    VOLTAGE,
                    CAPACITANCE,
                    RESISTANCE,
                    CONDUCTANCE,
                    MAGNETIC_FLUX,
                    MAGNETIC_FIELD,
                    INDUCTANCE,
                    AMOUNT_OF_SUBSTANCE,
                    FREQUENCY,
                    CATALYTIC_ACTIVITY,
                    MOMENTUM,
                    HEAT_CONDUCTION,
                    INSULATION,
                    VISCOSITY,
                    AMOUNT_CONCENTRATION,
                    FRACTION,
                    DATA_SIZE,
                    SURFACE_TENSION,
                    FORCE_PER_LENGTH,
                    ENERGY_PER_AREA,
                    KINEMATIC_VISCOSITY,
                    THERMAL_DIFFUSIVITY,
                    ANGULAR_ACCELERATION,
                    MOMENT_OF_INERTIA,
                    SECOND_MOMENT_OF_AREA,
                    THERMAL_EXPANSION,
                    HEAT_TRANSFER,
                    THERMAL_RESISTANCE,
                    ELECTRIC_FIELD,
                    MAGNETIC_FIELD_STRENGTH,
                    RESISTIVITY,
                    CONDUCTIVITY,
                    CURRENT_DENSITY,
                    CHARGE_DENSITY,
                    CHARGE_PER_AREA,
                    PERMITTIVITY,
                    PERMEABILITY,
                    MOLAR_MASS,
                    MOLAR_ENERGY,
                    MOLAR_HEAT_CAPACITY,
                    EXPOSURE,
                    RADIANT_INTENSITY,
                    RADIANCE,
                    CATALYTIC_CONCENTRATION,
                    WAVENUMBER,
                    SPECIFIC_VOLUME,
                    MASS_PER_AREA,
                    MASS_PER_LENGTH,
                    DISTANCE_PER_VOLUME -> Basis.PROPOSED;
        };
    }

    /**
     * Played seconds on the calendar clock: {@code realSeconds * daySeconds / 86400}. The caller passes the world's
     * real day length, because admins can change it. At Hytale's normal day length of 2880 played seconds, one real
     * hour is 120 played seconds.
     *
     * @param realSeconds 0 or more, finite
     * @param daySeconds played seconds in one full day of the world, above 0 and finite
     * @return played seconds on the calendar clock
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if either number is not finite, or outside its
     *     range
     */
    public static double calendarSeconds(double realSeconds, double daySeconds) {
        return Guard.zeroOrMore(realSeconds, "real seconds")
                * Guard.aboveZero(daySeconds, "day seconds")
                / Unit.DAY.toSi(1);
    }

    /**
     * Ground gravity in blocks/s2 for falling on the ground: real gravity scaled so Earth's standard gravity gives
     * Hytale's 32. This 32 is read from Hytale's server files (0.8.3, {@code PhysicsConstants.GRAVITY_ACCELERATION})
     * and is not yet proven for a player's own fall in the game. Use it only for falling on the ground; machines and
     * formulas use the real number, and {@link #toGame(Unit, double)} keeps acceleration 1 to 1. Open space has no
     * gravity, so there is no call for it here.
     *
     * @param real ground gravity in m/s2, 0 or more
     * @return blocks/s2
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the value is not finite or below 0
     */
    public static double fallAcceleration(double real) {
        return Guard.zeroOrMore(real, "gravity") * HYTALE_GRAVITY / Constants.STANDARD_GRAVITY;
    }
}
