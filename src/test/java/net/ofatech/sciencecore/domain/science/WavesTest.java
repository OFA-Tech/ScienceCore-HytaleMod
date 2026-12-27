package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.offset;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.function.DoubleSupplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Expected numbers were worked out with 50 digits outside this code. */
class WavesTest {

    private static final double LIGHT_SPEED = 299_792_458;

    private final Waves waves = Calculations.get().waves();

    @Test
    void wavelengthIsSpeedOverFrequency() {
        gives(0.78, () -> waves.wavelength(343.2, 440));
        gives(0.299792458, () -> waves.wavelength(LIGHT_SPEED, 1e9));
    }

    @Test
    void lightHasAHigherFrequencyComingAndALowerOneGoingAway() {
        gives(486.43830258545865, () -> waves.lightDoppler(440, 0.1 * LIGHT_SPEED));
        gives(397.99497484264798, () -> waves.lightDoppler(440, -0.1 * LIGHT_SPEED));
        gives(440, () -> waves.lightDoppler(440, 0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {7, 3e4, 1.5e8, 2.9e8, 299_792_457.99999994})
    void lightDopplerMatchesTheExactAnswerBothWays(double speed) {
        gives(exactDoppler(440, speed), () -> waves.lightDoppler(440, speed));
        gives(exactDoppler(440, -speed), () -> waves.lightDoppler(440, -speed));
    }

    @ParameterizedTest
    @ValueSource(doubles = {LIGHT_SPEED, -LIGHT_SPEED, 299_792_458.00000006, -299_792_458.00000006, 1e300, -1e300})
    void lightSpeedAndAboveIsRefusedWithItsReason(double speed) {
        assertThatThrownBy(() -> waves.lightDoppler(440, speed))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("closing speed must be below light speed, coming or going");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void sizesOfZeroOrLessAreNamed(double bad) {
        refuses("speed", () -> waves.wavelength(bad, 440));
        refuses("frequency", () -> waves.wavelength(343.2, bad));
        refuses("frequency", () -> waves.lightDoppler(bad, 100));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void closingSpeedMustBeANumber(double bad) {
        refuses("closing speed must be a finite", () -> waves.lightDoppler(440, bad));
    }

    @Test
    void tooLargeAnAnswerIsNamed() {
        refuses("wavelength", () -> waves.wavelength(1e308, 1e-308));
        refuses("received frequency", () -> waves.lightDoppler(1e308, 0.999 * LIGHT_SPEED));
    }

    private static double exactDoppler(double frequency, double speed) {
        BigDecimal light = new BigDecimal(LIGHT_SPEED);
        BigDecimal v = new BigDecimal(speed);
        MathContext digits = new MathContext(60);
        return light.add(v)
                .divide(light.subtract(v), digits)
                .sqrt(digits)
                .multiply(new BigDecimal(frequency))
                .doubleValue();
    }

    private static void gives(double expected, DoubleSupplier call) {
        assertThatCode(() -> assertThat(call.getAsDouble()).isCloseTo(expected, offset(expected * 1e-14)))
                .doesNotThrowAnyException();
    }

    private static void refuses(String message, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(message + " ");
    }
}
