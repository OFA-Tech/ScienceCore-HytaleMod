package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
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

    /** Calendar seconds in a full day and in its daytime part (0.6 of the day, from 04:48 to 19:12). */
    private static final double DAY_SECONDS = 86400;

    private static final double DAYTIME_CALENDAR_SECONDS = 51840;
    private static final double NIGHTTIME_CALENDAR_SECONDS = 34560;
    private static final double DAYTIME_START = 17280;
    private static final double SUNSET = 69120;

    /** Hytale's own limits for TickingThread.setTps. */
    private static final int MAX_TICKS_PER_SECOND = 2048;

    /** dB: Hytale plays nothing at this volume or below (AudioUtil). */
    private static final double SILENCE = -100;

    /** 2 to the 63rd: from here up a number does not fit in a long. */
    private static final double LONG_LIMIT = 0x1.0p63;

    /**
     * Midnight, sunrise and sunset cut a day into 3 stretches. Less than one day crosses at most 4 from any start, and
     * rounding can add a few: the first stretch and two full rounds are always enough.
     */
    private static final int MAX_STRETCHES = 7;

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
     * hour is 120 played seconds. This is the average over a whole day, so it is only right for part of a day when
     * day and night run at the same pace; otherwise use {@link #playedSeconds(double, double, double, double)}.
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

    /**
     * Whole server steps on the steps clock, rounded up so a time above 0 is never 0 steps. Pass the world's own
     * step rate ({@code world.getTps()}); Hytale allows 1 to 2048. On a slow server steps come later than planned,
     * so count seconds unless you must count steps. A number within one part in a billion of a whole step of 1 or
     * more counts as that whole step.
     *
     * @param seconds 0 or more, finite
     * @param rate the world's steps a second, 1 to 2048
     * @return the whole steps, 0 or more
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the seconds are not finite or below 0, the
     *     rate is outside 1 to 2048, or the ticks are not finite or do not fit in a long
     */
    public static long ticks(double seconds, int rate) {
        double s = Guard.zeroOrMore(seconds, "seconds");
        checkRate(rate);
        double exact = s * rate;
        double whole = Math.rint(exact);
        double steps = Math.abs(exact - whole) <= 1e-9 * whole ? whole : Math.ceil(exact);
        if (!Double.isFinite(steps) || steps >= LONG_LIMIT) {
            throw new DomainException("ticks must be a finite number that fits in a long, not " + exact);
        }
        return (long) steps;
    }

    /**
     * Played seconds on the steps clock for a whole number of server steps, at the world's own step rate (Hytale
     * allows 1 to 2048). On a slow server steps come later than planned, so count seconds unless you must count
     * steps.
     *
     * @param ticks 0 or more
     * @param rate the world's steps a second, 1 to 2048
     * @return played seconds
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the ticks are below 0 or the rate is
     *     outside 1 to 2048
     */
    public static double tickSeconds(long ticks, int rate) {
        if (ticks < 0) {
            throw new DomainException("ticks must be 0 or more, not " + ticks);
        }
        checkRate(rate);
        return ticks / (double) rate;
    }

    /**
     * Real seconds that a time on the calendar clock stands for: {@code calendarSeconds * 86400 / daySeconds}, the
     * way back from {@link #calendarSeconds(double, double)}. A paused calendar
     * ({@code world.getWorldConfig().isGameTimePaused()}) cannot be known here, so the caller checks it and the
     * answer while paused is "never". This is the average over a whole day, so it is only right for part of a day
     * when day and night run at the same pace; otherwise use {@link #timeAfter(double, double, double, double)}.
     *
     * @param calendarSeconds played seconds, as {@link #calendarSeconds(double, double)} gives them; 0 or more, finite
     * @param daySeconds played seconds in one full day of the world, above 0 and finite
     * @return real seconds
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if either number is not finite, or outside its
     *     range, or the result is not finite
     */
    public static double realSeconds(double calendarSeconds, double daySeconds) {
        double calendar = Guard.zeroOrMore(calendarSeconds, "calendar seconds");
        double day = Guard.aboveZero(daySeconds, "day seconds");
        return Guard.finite(calendar * DAY_SECONDS / day, "real seconds");
    }

    /**
     * Played seconds on the calendar clock until {@code calendarSeconds} later, starting at {@code timeOfDay}.
     * Daytime is 51840 calendar seconds (04:48 to 19:12) lasting {@code daytimeSeconds}; night is the other 34560
     * lasting {@code nighttimeSeconds}. A paused calendar ({@code world.getWorldConfig().isGameTimePaused()}) cannot
     * be known here, so the caller checks it and the answer while paused is "never".
     *
     * @param timeOfDay calendar seconds since midnight, 0 or more and below 86400
     * @param calendarSeconds 0 or more, finite
     * @param daytimeSeconds played seconds of daytime, above 0 and finite
     * @param nighttimeSeconds played seconds of night, above 0 and finite
     * @return played seconds on the calendar clock
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if any number is not finite, or outside its
     *     range, or the result is not finite
     */
    public static double playedSeconds(
            double timeOfDay, double calendarSeconds, double daytimeSeconds, double nighttimeSeconds) {
        double start = checkTimeOfDay(timeOfDay);
        double calendar = Guard.zeroOrMore(calendarSeconds, "calendar seconds");
        double daytime = Guard.aboveZero(daytimeSeconds, "daytime seconds");
        double nighttime = Guard.aboveZero(nighttimeSeconds, "nighttime seconds");

        double cycle = Guard.finite(daytime + nighttime, "daytime and nighttime seconds");
        double rest = calendar % DAY_SECONDS;
        double wholeDays = Math.rint((calendar - rest) / DAY_SECONDS);
        return Guard.finite(wholeDays * cycle + walk(start, rest, daytime, nighttime, true), "played seconds");
    }

    /**
     * Calendar seconds passed (not the new time of day, and it may be above 86400) on the calendar clock after
     * {@code playedSeconds}, starting at {@code timeOfDay}. Daytime is 51840 calendar seconds (04:48 to 19:12)
     * lasting {@code daytimeSeconds}; night is the other 34560 lasting {@code nighttimeSeconds}. A paused calendar
     * ({@code world.getWorldConfig().isGameTimePaused()}) cannot be known here, so the caller checks it and the
     * answer while paused is "never".
     *
     * @param timeOfDay calendar seconds since midnight, 0 or more and below 86400
     * @param playedSeconds 0 or more, finite
     * @param daytimeSeconds played seconds of daytime, above 0 and finite
     * @param nighttimeSeconds played seconds of night, above 0 and finite
     * @return calendar seconds passed
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if any number is not finite, or outside its
     *     range, or the result is not finite
     */
    public static double timeAfter(
            double timeOfDay, double playedSeconds, double daytimeSeconds, double nighttimeSeconds) {
        double start = checkTimeOfDay(timeOfDay);
        double played = Guard.zeroOrMore(playedSeconds, "played seconds");
        double daytime = Guard.aboveZero(daytimeSeconds, "daytime seconds");
        double nighttime = Guard.aboveZero(nighttimeSeconds, "nighttime seconds");

        double cycle = Guard.finite(daytime + nighttime, "daytime and nighttime seconds");
        double rest = played % cycle;
        double wholeDays = Math.rint((played - rest) / cycle);
        return Guard.finite(wholeDays * DAY_SECONDS + walk(start, rest, daytime, nighttime, false), "calendar seconds");
    }

    /**
     * Real gravity in m/s2 from ground gravity in blocks/s2, on the action clock: the way back from
     * {@link #fallAcceleration(double)}, so 32 blocks/s2 gives Earth's 9.80665 m/s2. This is for the ground only;
     * open space has no gravity.
     *
     * @param blocks ground gravity in blocks/s2, 0 or more
     * @return real gravity in m/s2
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the value is not finite or below 0, or the
     *     result is not finite
     */
    public static double realGravity(double blocks) {
        return Guard.finite(
                Guard.zeroOrMore(blocks, "blocks") * Constants.STANDARD_GRAVITY / HYTALE_GRAVITY, "real gravity");
    }

    /**
     * Volume of the liquid in one block: its level divided by that liquid's own highest level, of a block of 1 m3
     * (1,000 L). Hytale's flowing water has a highest level of 8, so level 4 is 500 L; a source has 1 of 1, a full
     * block. That a full block of liquid is 1 m3 is our scale. Hytale divides the same way for boats (0.8.3).
     *
     * @param level the liquid's level in the block, 0 to {@code maxLevel}; 0 is no liquid
     * @param maxLevel that liquid's own highest level ({@code Fluid.getMaxFluidLevel()}), above 0
     * @return m3, 0 to 1
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if either number is outside its range
     */
    public static double liquidVolume(int level, int maxLevel) {
        Guard.aboveZero(maxLevel, "max level");
        Guard.zeroOrMore(level, "level");
        Guard.atMost(level, maxLevel, "level");
        return level / (double) maxLevel;
    }

    /**
     * Level of a volume of liquid in one block, the way back from {@link #liquidVolume(int, int)}. It is not rounded:
     * Hytale has only whole levels, and the caller decides what happens to the rest.
     *
     * @param volume m3, 0 to 1
     * @param maxLevel that liquid's own highest level ({@code Fluid.getMaxFluidLevel()}), above 0
     * @return the level, 0 to {@code maxLevel}, not rounded
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if either number is not finite, or outside its
     *     range
     */
    public static double liquidLevel(double volume, int maxLevel) {
        Guard.aboveZero(maxLevel, "max level");
        Guard.zeroOrMore(volume, "volume");
        Guard.atMost(volume, 1, "volume");
        return volume * maxLevel + 0.0; // + 0.0 turns -0 into 0
    }

    /**
     * How many times the sound pressure of the recording a {@code Volume} in Hytale's sound files gives:
     * {@code 10^(volume / 20)}, so 0 changes nothing and about +6 doubles it. The volume is a change in decibels, not
     * how loud the sound is, so never pass it to {@link Sound}. As in Hytale (0.8.3, {@code AudioUtil}), -100 and
     * below is silence. Source of the formula: NIST Special Publication 811, section 8.7.
     *
     * @param volume a change in dB, below 0 for quieter
     * @return times the recording's sound pressure, 0 for silence
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the volume or the result is not finite
     */
    public static double soundPressureRatio(double volume) {
        if (Guard.finite(volume, "volume") <= SILENCE) {
            return 0;
        }
        return Guard.finite(Math.pow(10, volume / 20), "pressure ratio");
    }

    /**
     * The {@code Volume} for Hytale's sound files that makes the sound pressure {@code ratio} times as high, the way
     * back from {@link #soundPressureRatio(double)}. Sound files take -100 to 10.
     *
     * @param ratio times the recording's sound pressure, 0 or more
     * @return a change in dB, never below -100, which is silence
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the ratio is not finite or below 0
     */
    public static double soundVolume(double ratio) {
        return Math.max(SILENCE, 20 * Math.log10(Guard.zeroOrMore(ratio, "pressure ratio")));
    }

    /**
     * How many times the frequency of the recording a {@code Pitch} in Hytale's sound files gives:
     * {@code 2^(pitch / 12)}. The pitch is a change in semitones, so 12 doubles the frequency. Source: Hytale's own
     * conversion (0.8.3, {@code AudioUtil}).
     *
     * @param pitch a change in semitones, below 0 for lower
     * @return times the recording's frequency, above 0
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the pitch is not finite, or the result is not
     *     finite or too small to store
     */
    public static double frequencyRatio(double pitch) {
        return Guard.aboveZero(Math.pow(2, Guard.finite(pitch, "pitch") / 12), "frequency ratio");
    }

    /**
     * The {@code Pitch} for Hytale's sound files that makes the frequency {@code ratio} times as high, the way back
     * from {@link #frequencyRatio(double)}. Sound files take -12 to 12.
     *
     * @param ratio times the recording's frequency, above 0
     * @return a change in semitones
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the ratio is not finite, or not above 0
     */
    public static double soundPitch(double ratio) {
        return 12 * Math.log(Guard.aboveZero(ratio, "frequency ratio")) / Math.log(2);
    }

    private static void checkRate(int rate) {
        Guard.aboveZero(rate, "rate");
        Guard.atMost(rate, MAX_TICKS_PER_SECOND, "rate");
    }

    private static double checkTimeOfDay(double timeOfDay) {
        double t = Guard.zeroOrMore(timeOfDay, "time of day");
        if (t >= DAY_SECONDS) {
            throw new DomainException("time of day must be below " + DAY_SECONDS + ", not " + timeOfDay);
        }
        return t;
    }

    /**
     * Walks less than one day forward from a time of day, one stretch of day or night at a time. It turns calendar
     * seconds into played seconds, or played into calendar.
     */
    private static double walk(double start, double amount, double daytime, double nighttime, boolean toPlayed) {
        double at = start;
        double rest = amount;
        double total = 0;
        for (int stretches = 0; stretches < MAX_STRETCHES; stretches++) {
            boolean day = at >= DAYTIME_START && at < SUNSET;
            double end = day ? SUNSET : at < DAYTIME_START ? DAYTIME_START : DAY_SECONDS;
            double calendar = day ? DAYTIME_CALENDAR_SECONDS : NIGHTTIME_CALENDAR_SECONDS;
            double played = day ? daytime : nighttime;
            double from = toPlayed ? calendar : played;
            double to = toPlayed ? played : calendar;

            double stretch = (end - at) * from / calendar;
            if (rest <= stretch) {
                return total + rest * to / from;
            }
            total += (end - at) * to / calendar;
            rest -= stretch;
            at = end == DAY_SECONDS ? 0 : end;
        }
        throw new IllegalStateException("less than one day did not end within " + MAX_STRETCHES
                + " stretches of day and night, from time of day " + start);
    }
}
