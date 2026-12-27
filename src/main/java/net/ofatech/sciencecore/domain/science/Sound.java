package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Sound pressure level: the logarithmic level of a sound pressure, in decibels.
 * Source: NIST Special Publication 811, section 8.7 ("Logarithmic quantities and units:
 * level, neper, bel"), which defines {@code LF = 20 lg(F/F0) dB} for a field quantity and
 * gives {@code 20 microPascal} as the reference pressure {@code p0} for sound pressure.
 * This is the sound-pressure level of a sound wave, not the volume of Hytale's sound
 * files: that is a change in decibels, not a level, so never pass it in. See
 * {@link HytaleScale#soundPressureRatio(double)}.
 *
 * @since API 1.0.0
 */
public final class Sound {

    /** Reference sound pressure for sound level: 20 microPascal. NIST SP 811, section 8.7. */
    private static final double REFERENCE_PRESSURE = 20e-6;

    Sound() {}

    /**
     * Sound pressure for a level: {@code p = p0 * 10^(level / 20)}. A level below 0 is
     * allowed (quieter than the reference).
     *
     * @param level dB, reference 20 microPascal; below 0 allowed
     * @return Pa, above 0
     */
    public double pressure(double level) {
        Guard.finite(level, "level");
        double pressure = REFERENCE_PRESSURE * Math.pow(10, level / 20);
        return Guard.aboveZero(pressure, "pressure");
    }

    /**
     * Level of a sound pressure: {@code L = 20 lg(p / p0)}. A pressure of 0 or less is
     * refused: it has no level.
     *
     * @param pressure Pa, above 0
     * @return dB, reference 20 microPascal
     */
    public double level(double pressure) {
        Guard.aboveZero(pressure, "pressure");
        return Guard.finite(20 * Math.log10(pressure / REFERENCE_PRESSURE), "level");
    }

    /**
     * Level of several sounds together: {@code L = 10 lg(sum of 10^(Ln / 10))}. It adds powers, not decibels: two equal
     * levels give about 3.01 dB more. Leave a silent source out and never pass 0 for it, because 0 dB is a real level.
     * Source: OSHA, "Technical Manual Section III Chapter 5: Noise", appendix B.3.
     * ScienceCore's own note, not on that page: this holds only for sounds that are not in step with each other.
     *
     * @param levels dB, reference 20 microPascal; at least one, because silence has no level
     * @return dB, reference 20 microPascal
     * @throws DomainException if there is no level, or one is not finite
     */
    public double sum(double... levels) {
        Guard.notNull(levels, "levels");
        if (levels.length == 0) {
            throw new DomainException("levels must not be empty: silence has no level");
        }
        double loudest = Double.NEGATIVE_INFINITY;
        for (double level : levels) {
            loudest = Math.max(loudest, Guard.finite(level, "level"));
        }
        double powers = 0; // relative to the loudest, so that high levels cannot overflow
        for (double level : levels) {
            powers += Math.pow(10, (level - loudest) / 10);
        }
        return loudest + 10 * Math.log10(powers);
    }

    /**
     * Level at another distance from a small source: {@code L2 = L1 + 20 lg(d1 / d2)}. Twice as far is about 6.02 dB
     * less. Only for a small source in open space, with no walls or other obstructions.
     * Source: OSHA, "Technical Manual Section III Chapter 5: Noise", appendix B.6.
     * ScienceCore's own note, not in that section: loss in the air is not counted.
     *
     * @param level dB at the first distance
     * @param measuredAt m, the first distance, above 0
     * @param distance m, the other distance, above 0
     * @return dB at the other distance
     * @throws DomainException if the level is not finite, or a distance is not finite and above 0
     */
    public double atDistance(double level, double measuredAt, double distance) {
        Guard.finite(level, "level");
        Guard.aboveZero(measuredAt, "measuredAt");
        Guard.aboveZero(distance, "distance");
        return level + 20 * (Math.log10(measuredAt) - Math.log10(distance));
    }

    /**
     * Speed of sound in an ideal gas: the square root of the heat ratio times the molar gas constant times the
     * temperature divided by the molar mass. NASA Glenn prints the speed of sound as the square root of gamma times
     * the gas constant times the temperature, where that gas constant is the universal gas constant divided by the
     * molecular weight, so the molar form divides by the molar mass.
     * Source: NASA Glenn Research Center, "Speed of Sound Interactive".
     *
     * @param heatRatio ratio of specific heats, 1 or more
     * @param molarMass kg/mol, above 0
     * @param temperature K, above 0
     * @return m/s
     */
    public double speedInGas(double heatRatio, double molarMass, double temperature) {
        Guard.finite(heatRatio, "heat ratio");
        if (heatRatio < 1) {
            throw new DomainException("heat ratio must be 1 or more, not " + heatRatio);
        }
        Guard.aboveZero(molarMass, "molar mass");
        Guard.aboveZero(temperature, "temperature");
        return Guard.finite(
                Math.sqrt(heatRatio) * Math.sqrt(Constants.GAS) * (Math.sqrt(temperature) / Math.sqrt(molarMass)),
                "speed of sound");
    }

    /**
     * Mach number: speed divided by the speed of sound. That is what the name means, so it needs no source.
     *
     * @param speed m/s, 0 or more
     * @param speedOfSound m/s, above 0, for example from {@link #speedInGas}
     * @return 1 at the speed of sound
     */
    public double machNumber(double speed, double speedOfSound) {
        Guard.zeroOrMore(speed, "speed");
        Guard.aboveZero(speedOfSound, "speed of sound");
        double result = speed / speedOfSound;
        return result == 0 ? 0 : Guard.finite(result, "mach number");
    }
}
