package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Waves and the Doppler effect for light and sound, in SI units.
 *
 * <p>Source: Millikan and Gale, "A First Course in Physics", page 318, equation 1 (wavelength). Source: NIST
 * Technical Note 1385, PDF page 14, equations 1 and 2 (light Doppler). With the receiver at rest and the
 * transmitter moving straight at it at v, f / F = 1 / (gamma (1 - v/c)) = sqrt((1 + v/c) / (1 - v/c)).
 * Formulas only. These calls only calculate and change nothing in the game.
 *
 * @since API 1.0.0
 */
public final class Waves {

    Waves() {}

    /**
     * Wavelength: speed divided by frequency, in metres. Both must be above 0.
     *
     * @param speed m/s, above 0
     * @param frequency Hz, above 0
     * @return m
     * @throws DomainException if speed or frequency is not finite or is 0 or less, or the result is not finite
     */
    public double wavelength(double speed, double frequency) {
        Guard.aboveZero(speed, "speed");
        Guard.aboveZero(frequency, "frequency");
        return Guard.finite(speed / frequency, "wavelength");
    }

    /**
     * Doppler shift for light in a straight line: the received frequency in hertz is the source frequency times
     * the square root of (light speed plus closing speed) divided by (light speed minus closing speed). A closing
     * speed above 0 means the source and observer come closer; below 0 means they move apart. The magnitude must
     * stay below light speed.
     *
     * @param frequency Hz, above 0
     * @param closingSpeed m/s, above 0 means coming closer, below 0 means moving apart, magnitude below light speed
     * @return received frequency in Hz
     * @throws DomainException if frequency is not finite or is 0 or less, if closing speed is not finite or its
     *     magnitude is at or beyond light speed, or the result is not finite
     */
    public double lightDoppler(double frequency, double closingSpeed) {
        Guard.aboveZero(frequency, "frequency");
        Guard.finite(closingSpeed, "closing speed");
        if (!(Math.abs(closingSpeed) < Constants.LIGHT_SPEED)) {
            throw new DomainException("closing speed must be below light speed, coming or going, not " + closingSpeed);
        }
        return Guard.finite(
                frequency * Math.sqrt((Constants.LIGHT_SPEED + closingSpeed) / (Constants.LIGHT_SPEED - closingSpeed)),
                "received frequency");
    }

    /**
     * Doppler shift for sound from a moving source to a listener standing still, on a straight line: frequency times
     * the speed of sound, divided by (speed of sound minus source speed). Only for a source slower than sound, in air
     * that is not moving. It does not cover a moving listener.
     * Source: NASA Glenn Research Center, "Doppler Effect". The page prints one formula for a source coming closer and
     * one for a source moving away; the sign of the source speed joins them here.
     *
     * @param frequency Hz at the source, above 0
     * @param soundSpeed m/s, above 0
     * @param sourceSpeed m/s, above 0 means coming closer, below 0 means moving away, magnitude below soundSpeed
     * @return received frequency in Hz
     * @throws DomainException if an input is not finite, frequency or soundSpeed is 0 or less, the source is as fast as
     *     sound or faster, or the result does not fit a number
     */
    public double soundDoppler(double frequency, double soundSpeed, double sourceSpeed) {
        Guard.aboveZero(frequency, "frequency");
        Guard.aboveZero(soundSpeed, "speed of sound");
        if (Math.abs(Guard.finite(sourceSpeed, "source speed")) >= soundSpeed) {
            throw new DomainException(
                    "source speed must be below the speed of sound, coming or going, not " + sourceSpeed);
        }
        return Guard.aboveZero(frequency * (soundSpeed / (soundSpeed - sourceSpeed)), "received frequency");
    }
}
