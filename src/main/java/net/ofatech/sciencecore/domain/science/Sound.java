package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Sound pressure level: the logarithmic level of a sound pressure, in decibels.
 * Source: NIST Special Publication 811, section 8.7 ("Logarithmic quantities and units:
 * level, neper, bel"), which defines {@code LF = 20 lg(F/F0) dB} for a field quantity and
 * gives {@code 20 microPascal} as the reference pressure {@code p0} for sound pressure.
 * This is the sound-pressure level of a sound wave, not the volume of Hytale's sound
 * files; we do not know that number's unit, so never pass it in.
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
}
