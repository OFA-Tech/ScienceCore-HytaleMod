package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.offset;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Random;
import java.util.function.DoubleSupplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RelativityTest {

    private final Relativity relativity = Calculations.get().relativity();

    private static final double LIGHT_SPEED = 299_792_458;
    private static final double LARGEST_BELOW_LIGHT = 299_792_457.99999994;

    @Test
    void lightTimeIsDistanceOverLightSpeed() {
        answers(1, () -> relativity.lightTime(LIGHT_SPEED));
        answers(0, () -> relativity.lightTime(0));
        answers(2, () -> relativity.lightTime(2 * LIGHT_SPEED));
    }

    @Test
    void shareOfLightIsSpeedOverLightSpeed() {
        answers(0, () -> relativity.shareOfLight(0));
        answers(0.5, () -> relativity.shareOfLight(LIGHT_SPEED / 2));
    }

    @Test
    void timeFactorIsOneOverSqrtOneMinusShareSquared() {
        answers(1, () -> relativity.timeFactor(0));
        assertThat(relativity.timeFactor(LIGHT_SPEED / 2)).isCloseTo(1 / Math.sqrt(0.75), offset(1e-12));
        assertThat(relativity.timeFactor(LIGHT_SPEED * 0.9)).isCloseTo(1 / Math.sqrt(0.19), offset(1e-9));
        BigDecimal factor = BigDecimal.ONE.divide(
                BigDecimal.ONE.subtract(BigDecimal.valueOf(0.5).pow(2)).sqrt(MathContext.DECIMAL128),
                MathContext.DECIMAL128);
        assertThat(relativity.timeFactor(LIGHT_SPEED / 2)).isCloseTo(factor.doubleValue(), offset(1e-12));
    }

    @Test
    void gravityTimeShiftIsGravityHeightOverLightSpeedSquared() {
        assertThat(relativity.gravityTimeShift(9.8, 1)).isCloseTo(9.8 / (LIGHT_SPEED * LIGHT_SPEED), offset(1e-30));
        answers(0, () -> relativity.gravityTimeShift(0, 5));
        answers(0, () -> relativity.gravityTimeShift(9.8, 0));
    }

    @Test
    void shorterLengthIsLengthOverTimeFactor() {
        answers(10, () -> relativity.shorterLength(10, 0));
        assertThat(relativity.shorterLength(10, LIGHT_SPEED / 2)).isCloseTo(10 * Math.sqrt(0.75), offset(1e-12));
    }

    @Test
    void kineticEnergyIsFactorMinusOneTimesMassLightSpeedSquared() {
        answers(0, () -> relativity.kineticEnergy(1, 0));
        double classical = Calculations.get().energy().kinetic(1, 7);
        assertThat(relativity.kineticEnergy(1, 7)).isCloseTo(classical, offset(classical * 1e-12));
        double near = relativity.kineticEnergy(1, LIGHT_SPEED * 0.9);
        assertThat(near).isPositive();
        double factor = relativity.timeFactor(LIGHT_SPEED * 0.9);
        assertThat(near).isCloseTo((factor - 1) * LIGHT_SPEED * LIGHT_SPEED, offset(1e-6));
    }

    @Test
    void kineticEnergyMatchesBigDecimalAtHighSpeedAndStaysFiniteAtTheLimit() {
        // well-conditioned comparison with a BigDecimal worked value
        double speed = LIGHT_SPEED * 0.99;
        double factor = relativity.timeFactor(speed);
        BigDecimal share = BigDecimal.valueOf(0.99);
        BigDecimal bigFactor = BigDecimal.ONE.divide(
                BigDecimal.ONE.subtract(share.multiply(share)).sqrt(MathContext.DECIMAL128), MathContext.DECIMAL128);
        BigDecimal bigEnergy = bigFactor
                .subtract(BigDecimal.ONE)
                .multiply(BigDecimal.valueOf(LIGHT_SPEED).pow(2), MathContext.DECIMAL128);
        assertThat(factor).isCloseTo(bigFactor.doubleValue(), offset(1e-12));
        assertThat(relativity.kineticEnergy(1, speed))
                .isCloseTo(bigEnergy.doubleValue(), offset(bigEnergy.doubleValue() * 1e-9));
    }

    @ParameterizedTest
    @ValueSource(doubles = {7, 3e5, 0.6 * LIGHT_SPEED, LIGHT_SPEED - 1, LIGHT_SPEED - 1e-3, LARGEST_BELOW_LIGHT})
    void factorLengthAndEnergyStayExactUpToTheLargestSpeed(double speed) {
        BigDecimal factor = exactFactor(speed);
        BigDecimal energy = factor.subtract(BigDecimal.ONE).multiply(new BigDecimal(LIGHT_SPEED).pow(2));

        close(factor.doubleValue(), () -> relativity.timeFactor(speed));
        close(10 / factor.doubleValue(), () -> relativity.shorterLength(10, speed));
        close(energy.doubleValue(), () -> relativity.kineticEnergy(1, speed));
        close(3 * energy.doubleValue(), () -> relativity.kineticEnergy(3, speed));
    }

    @Test
    void shareOfTheLargestSpeedIsBelowOne() {
        assertThat(Math.nextUp(LARGEST_BELOW_LIGHT)).isEqualTo(LIGHT_SPEED);
        assertThat(relativity.shareOfLight(LARGEST_BELOW_LIGHT)).isLessThan(1);
    }

    @Test
    void workedNumbers() {
        close(1000.6922855944561, () -> relativity.lightTime(3e11));
        close(0.1, () -> relativity.shareOfLight(29_979_245.8));
        close(1.25, () -> relativity.timeFactor(0.6 * LIGHT_SPEED));
        close(8, () -> relativity.shorterLength(10, 0.6 * LIGHT_SPEED));
        close(2.246887946842044e16, () -> relativity.kineticEnergy(1, 0.6 * LIGHT_SPEED)); // a quarter of m c2
        close(1.1126500560536184e-13, () -> relativity.gravityTimeShift(10, 1000));
        close(0.5 * LIGHT_SPEED, () -> relativity.addSpeeds(0.8 * LIGHT_SPEED, -0.5 * LIGHT_SPEED));
        close(-0.5 * LIGHT_SPEED, () -> relativity.addSpeeds(-0.8 * LIGHT_SPEED, 0.5 * LIGHT_SPEED));
    }

    @Test
    void ordinaryAnswersSurviveHugeAndTinyInputs() {
        close(1e300 / (LIGHT_SPEED * LIGHT_SPEED) * 1e10, () -> relativity.gravityTimeShift(1e155, 1e155));
        close(0.5e-100, () -> relativity.kineticEnergy(1e300, 1e-200));
        close(
                1e283 * relativity.kineticEnergy(1, LARGEST_BELOW_LIGHT),
                () -> relativity.kineticEnergy(1e283, LARGEST_BELOW_LIGHT));
    }

    @Test
    void addSpeedsIsRelativisticSum() {
        answers(0, () -> relativity.addSpeeds(0, 0));
        assertThat(relativity.addSpeeds(LIGHT_SPEED / 2, LIGHT_SPEED / 2)).isCloseTo(LIGHT_SPEED * 0.8, offset(1e-6));
        answers(LIGHT_SPEED, () -> relativity.addSpeeds(LIGHT_SPEED, LIGHT_SPEED));
        assertThat(relativity.addSpeeds(-LIGHT_SPEED / 2, -LIGHT_SPEED / 2))
                .isCloseTo(-LIGHT_SPEED * 0.8, offset(1e-6));
        assertThat(relativity.addSpeeds(0, LIGHT_SPEED / 3)).isCloseTo(LIGHT_SPEED / 3, offset(1e-9));
    }

    @Test
    void addSpeedsNeverRoundsAboveLightSpeed() {
        assertThat(relativity.addSpeeds(LIGHT_SPEED, 1e6)).isLessThanOrEqualTo(LIGHT_SPEED);
        assertThat(relativity.addSpeeds(LIGHT_SPEED, -1e6)).isLessThanOrEqualTo(LIGHT_SPEED);
        assertThat(relativity.addSpeeds(Math.nextUp(-LIGHT_SPEED), Math.nextUp(-LIGHT_SPEED)))
                .isLessThanOrEqualTo(LIGHT_SPEED);
        assertThat(relativity.addSpeeds(LIGHT_SPEED, Math.nextUp(-LIGHT_SPEED))).isLessThanOrEqualTo(LIGHT_SPEED);
    }

    @Test
    void addSpeedsWithLightSpeedIsLightSpeed() {
        for (double other : new double[] {0, 7, -7, 1e6, -1e6, LARGEST_BELOW_LIGHT, -LARGEST_BELOW_LIGHT}) {
            answers(LIGHT_SPEED, () -> relativity.addSpeeds(LIGHT_SPEED, other));
            answers(LIGHT_SPEED, () -> relativity.addSpeeds(other, LIGHT_SPEED));
            answers(-LIGHT_SPEED, () -> relativity.addSpeeds(-LIGHT_SPEED, other));
            answers(-LIGHT_SPEED, () -> relativity.addSpeeds(other, -LIGHT_SPEED));
        }
    }

    @Test
    void oppositeSpeedsBelowLightSpeedAddToZero() {
        answers(0, () -> relativity.addSpeeds(7, -7));
        answers(0, () -> relativity.addSpeeds(-LARGEST_BELOW_LIGHT, LARGEST_BELOW_LIGHT));
    }

    @Test
    void addSpeedsMatchesTheExactAnswerAndNeverPassesLightSpeed() {
        Random random = new Random(107);
        double worst = 0;
        double fastest = 0;
        for (int i = 0; i < 20_000; i++) {
            double first = anySpeed(random);
            double second = anySpeed(random);
            if (first == -second) {
                continue;
            }
            BigDecimal a = new BigDecimal(first);
            BigDecimal b = new BigDecimal(second);
            BigDecimal exact = a.add(b)
                    .divide(
                            BigDecimal.ONE.add(
                                    a.multiply(b).divide(new BigDecimal(LIGHT_SPEED).pow(2), new MathContext(60))),
                            new MathContext(60));
            double answer = relativity.addSpeeds(first, second);
            fastest = Math.max(fastest, Math.abs(answer));
            worst = Math.max(worst, Math.abs(answer / exact.doubleValue() - 1));
        }
        assertThat(fastest).isLessThanOrEqualTo(LIGHT_SPEED);
        assertThat(worst).isLessThan(1e-14);
    }

    /** Most of them close to light speed, where rounding hurts. */
    private static double anySpeed(Random random) {
        double size = Math.max(0, LIGHT_SPEED - Math.pow(10, random.nextDouble() * 15.5 - 7));
        return random.nextBoolean() ? size : -size;
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void negativeOrNonFiniteSpeedsAreNamed(double bad) {
        refuses("speed", () -> relativity.shareOfLight(bad));
        refuses("speed", () -> relativity.timeFactor(bad));
        refuses("speed", () -> relativity.shorterLength(2, bad));
        refuses("speed", () -> relativity.kineticEnergy(2, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void negativeOrNonFiniteSizesAreNamed(double bad) {
        refuses("distance", () -> relativity.lightTime(bad));
        refuses("mass", () -> relativity.kineticEnergy(bad, 2));
        refuses("length", () -> relativity.shorterLength(bad, 2));
        refuses("gravity", () -> relativity.gravityTimeShift(bad, 2));
        refuses("height", () -> relativity.gravityTimeShift(2, bad));
    }

    @Test
    void zeroIsAllowedForDistanceGravityAndHeight() {
        answers(0, () -> relativity.lightTime(0));
        answers(0, () -> relativity.gravityTimeShift(0, 5));
        answers(0, () -> relativity.gravityTimeShift(9.8, 0));
    }

    @Test
    void speedAtOrAboveLightSpeedIsRefusedAndSaysWhy() {
        assertThatThrownBy(() -> relativity.shareOfLight(LIGHT_SPEED))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("speed ")
                .hasMessageContaining("light speed");
        assertThatThrownBy(() -> relativity.timeFactor(LIGHT_SPEED))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("speed ");
        assertThatThrownBy(() -> relativity.shorterLength(2, LIGHT_SPEED))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("speed ");
        assertThatThrownBy(() -> relativity.kineticEnergy(2, LIGHT_SPEED))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("speed ");
        assertThatThrownBy(() -> relativity.timeFactor(Math.nextUp(LIGHT_SPEED)))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("speed ")
                .hasMessageContaining("below light speed");
    }

    @Test
    void addingLightSpeedAndMinusLightSpeedIsRefused() {
        assertThatThrownBy(() -> relativity.addSpeeds(LIGHT_SPEED, -LIGHT_SPEED))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("combined speed ")
                .hasMessageContaining("0 / 0");
        assertThatThrownBy(() -> relativity.addSpeeds(-LIGHT_SPEED, LIGHT_SPEED))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("combined speed ")
                .hasMessageContaining("0 / 0");
    }

    @Test
    void addSpeedsRefusesBeyondLightSpeed() {
        refuses("first speed", () -> relativity.addSpeeds(LIGHT_SPEED + 1, 0));
        refuses("second speed", () -> relativity.addSpeeds(0, -LIGHT_SPEED - 1));
        refuses("first speed", () -> relativity.addSpeeds(Double.NaN, 0));
        refuses("second speed", () -> relativity.addSpeeds(0, Double.POSITIVE_INFINITY));
        refuses("second speed", () -> relativity.addSpeeds(0, Double.NaN));
        refuses("first speed", () -> relativity.addSpeeds(Double.NEGATIVE_INFINITY, 0));
        assertThatThrownBy(() -> relativity.addSpeeds(Math.nextUp(LIGHT_SPEED), 0))
                .hasMessageContaining("beyond light speed");
        assertThatThrownBy(() -> relativity.addSpeeds(0, -Math.nextUp(LIGHT_SPEED)))
                .hasMessageContaining("beyond light speed");
    }

    @Test
    void lengthAndMassOfZeroAreRefused() {
        refuses("length", () -> relativity.shorterLength(0, 2));
        refuses("mass", () -> relativity.kineticEnergy(0, 2));
    }

    @Test
    void tooLargeResultIsRefusedAndNamesTheResult() {
        refuses("kinetic energy", () -> relativity.kineticEnergy(Double.MAX_VALUE, LIGHT_SPEED / 2));
        refuses("gravity time shift", () -> relativity.gravityTimeShift(Double.MAX_VALUE, Double.MAX_VALUE));
    }

    @Test
    void zeroAndTinySpeedsDoNotOverflowMiddleArithmetic() {
        answers(0, () -> relativity.kineticEnergy(1, 0));
        assertThat(relativity.timeFactor(1e-8)).isCloseTo(1, offset(1e-16));
        assertThat(relativity.shorterLength(1e6, 1e-8)).isCloseTo(1e6, offset(1e-6));
    }

    private static BigDecimal exactFactor(double speed) {
        BigDecimal light = new BigDecimal(LIGHT_SPEED);
        BigDecimal v = new BigDecimal(speed);
        MathContext digits = new MathContext(60);
        return light.divide(light.subtract(v).multiply(light.add(v)).sqrt(digits), digits);
    }

    private static void close(double expected, DoubleSupplier call) {
        assertThatCode(() -> assertThat(call.getAsDouble()).isCloseTo(expected, offset(Math.abs(expected) * 1e-14)))
                .doesNotThrowAnyException();
    }

    private static void answers(double expected, DoubleSupplier call) {
        assertThatCode(() -> assertThat(call.getAsDouble()).isEqualTo(expected)).doesNotThrowAnyException();
    }

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " ");
    }
}
