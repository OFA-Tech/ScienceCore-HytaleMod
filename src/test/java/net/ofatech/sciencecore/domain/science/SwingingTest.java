package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.offset;

import java.util.Optional;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Expected numbers were worked out with 50 digits outside this code. */
class SwingingTest {

    private static final double EARTH = 9.80665;
    private static final double HYTALE = 32;
    private static final double SIXTY = Math.toRadians(60);

    private final Swinging swinging = Calculations.get().swinging();

    /** Millikan's book counts half a swing, so half of each number here is the trap. */
    @Test
    void everyPeriodIsAWholeSwing() {
        gives(2.0064092925890405, () -> swinging.period(1, EARTH));
        gives(1.1107207345395916, () -> swinging.period(1, HYTALE));
        gives(1.6382263273405690, () -> swinging.bodyPeriod(1.0 / 3, 1, EARTH, 0.5));
        gives(0.62831853071795865, () -> Optional.of(swinging.springPeriod(1, 100)));
        gives(0.36275987284684357, () -> Optional.of(swinging.turningSpringPeriod(1.0 / 3, 100)));
    }

    @Test
    void everyInputCounts() {
        gives(2.8212334869654602, () -> swinging.period(2.5, 12.4));
        gives(4.2999697125971727, () -> swinging.lengthForPeriod(3.7, 12.4));
        gives(2.9076337625037774, () -> swinging.largeSwingPeriod(2.5, 12.4, 0.7));
        gives(1.6938539265908408, () -> swinging.bodyPeriod(4.2, 7.1, EARTH, 0.83));
        gives(0.76438248314864596, () -> Optional.of(swinging.springPeriod(3.7, 250)));
        gives(0.81439389471754078, () -> Optional.of(swinging.turningSpringPeriod(4.2, 250)));
    }

    @Test
    void lengthAndPeriodGoThereAndBack() {
        gives(0.99362138556613171, () -> swinging.lengthForPeriod(2, EARTH));
        gives(2.5, () -> swinging.lengthForPeriod(swinging.period(2.5, 12.4).orElseThrow(), 12.4));
    }

    @Test
    void largeSwingHoldsUpToSixtyDegreesExactly() {
        gives(2.0837626753410849, () -> swinging.largeSwingPeriod(1, EARTH, Math.toRadians(45)));
        for (double angle : new double[] {SIXTY, Math.PI / 3, Unit.DEGREE.toSi(60), Math.nextDown(SIXTY)}) {
            gives(2.1439264174815640, () -> swinging.largeSwingPeriod(1, EARTH, angle));
        }
        gives(swinging.period(1.7, EARTH).orElseThrow(), () -> swinging.largeSwingPeriod(1.7, EARTH, 0));
    }

    @Test
    void largeSwingBeyondSixtyDegreesIsRefusedWithItsReason() {
        for (double angle : new double[] {Math.nextUp(SIXTY), Math.toRadians(90), Math.nextDown(Math.PI)}) {
            assertThatThrownBy(() -> swinging.largeSwingPeriod(1, EARTH, angle))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("angle must be at most 60 degrees");
        }
        for (double angle : new double[] {Math.toRadians(180), Math.toRadians(200)}) {
            assertThatThrownBy(() -> swinging.largeSwingPeriod(1, EARTH, angle))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("angle must be below 180 degrees")
                    .hasMessageContaining("balance on top");
        }
    }

    @Test
    void nothingSwingsWithoutGravity() {
        isEmpty(() -> swinging.period(2, 0));
        isEmpty(() -> swinging.lengthForPeriod(2, 0));
        isEmpty(() -> swinging.largeSwingPeriod(2, 0, 0.5));
        isEmpty(() -> swinging.bodyPeriod(2, 3, 0, 0.5));
    }

    @Test
    void badInputIsRefusedEvenWithoutGravity() {
        refuses("length", () -> swinging.period(-1, 0));
        refuses("period", () -> swinging.lengthForPeriod(-1, 0));
        refuses("length", () -> swinging.largeSwingPeriod(-1, 0, 0.5));
        refuses("angle", () -> swinging.largeSwingPeriod(2, 0, 2));
        refuses("inertia", () -> swinging.bodyPeriod(-1, 3, 0, 0.5));
        refuses("mass", () -> swinging.bodyPeriod(2, -1, 0, 0.5));
        refuses("distance", () -> swinging.bodyPeriod(2, 3, 0, -1));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void sizesOfZeroOrLessAreNamed(double bad) {
        refuses("length", () -> swinging.period(bad, EARTH));
        refuses("period", () -> swinging.lengthForPeriod(bad, EARTH));
        refuses("length", () -> swinging.largeSwingPeriod(bad, EARTH, 0.5));
        refuses("inertia", () -> swinging.bodyPeriod(bad, 3, EARTH, 0.5));
        refuses("mass", () -> swinging.bodyPeriod(2, bad, EARTH, 0.5));
        refuses("distance", () -> swinging.bodyPeriod(2, 3, EARTH, bad));
        refuses("mass", () -> swinging.springPeriod(bad, 100));
        refuses("stiffness", () -> swinging.springPeriod(2, bad));
        refuses("inertia", () -> swinging.turningSpringPeriod(bad, 100));
        refuses("turning stiffness", () -> swinging.turningSpringPeriod(2, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void badGravityAndAngleAreNamed(double bad) {
        refuses("gravity", () -> swinging.period(2, bad));
        refuses("gravity", () -> swinging.lengthForPeriod(2, bad));
        refuses("gravity", () -> swinging.largeSwingPeriod(2, bad, 0.5));
        refuses("gravity", () -> swinging.bodyPeriod(2, 3, bad, 0.5));
        refuses("angle", () -> swinging.largeSwingPeriod(2, EARTH, bad));
    }

    @Test
    void tooLargeAnAnswerIsNamed() {
        refuses("period", () -> swinging.period(1e308, Double.MIN_VALUE * 1e10));
        refuses("length for period", () -> swinging.lengthForPeriod(1e200, 1e200));
        refuses("large swing period", () -> swinging.largeSwingPeriod(1e308, Double.MIN_VALUE, 0.5));
        refuses("body period", () -> swinging.bodyPeriod(1e308, 1e-308, 1e-308, 1e-308));
        refuses("spring period", () -> swinging.springPeriod(1e308, Double.MIN_VALUE));
        refuses("turning spring period", () -> swinging.turningSpringPeriod(1e308, Double.MIN_VALUE));
    }

    @Test
    void extremeInputsWithAnOrdinaryAnswerWork() {
        double turn = 2 * Math.PI;
        for (double huge : new double[] {1e300, 1e-300}) {
            gives(turn, () -> swinging.period(huge, huge));
            gives(turn, () -> swinging.largeSwingPeriod(huge, huge, 0));
            gives(turn, () -> Optional.of(swinging.springPeriod(huge, huge)));
            gives(turn, () -> Optional.of(swinging.turningSpringPeriod(huge, huge)));
            gives(turn, () -> swinging.bodyPeriod(huge, huge, huge, 1 / huge));
            gives(turn, () -> swinging.bodyPeriod(huge, huge, 1 / huge, huge));
            gives(turn, () -> swinging.bodyPeriod(huge, 1 / huge, huge, huge));
        }
        gives(turn * 1e300, () -> swinging.bodyPeriod(1e300, 1e-300, 1e-300, 1e300));
        gives(turn * 1e-300, () -> swinging.bodyPeriod(1e-300, 1e300, 1e300, 1e-300));
        gives(2.2797266319525999e307, () -> swinging.lengthForPeriod(3, 1e308));
        gives(1 / (turn * turn), () -> swinging.lengthForPeriod(1e-150, 1e300));
        gives(1 / (turn * turn), () -> swinging.lengthForPeriod(1e150, 1e-300));
        gives(2.5330295910584443e-42, () -> swinging.lengthForPeriod(1e-170, 1e300));
        gives(2.5330295910584443e18, () -> swinging.lengthForPeriod(1e160, 1e-300));
    }

    /** The real motion, with sin(angle), moved forward in small steps. */
    @Test
    void formulasAgreeWithSteppedSwings() {
        double small = swinging.period(2.5, 12.4).orElseThrow();
        assertThat(shortBy(small, 1e-4)).isCloseTo(0, offset(1e-8));
        assertThat(shortBy(small, Math.toRadians(23))).isCloseTo(0.0100631, offset(1e-6));
        assertThat(shortBy(small, SIXTY)).isCloseTo(0.0681916, offset(1e-6));
        assertThat(shortBy(largeSwing(Math.toRadians(45)), Math.toRadians(45))).isCloseTo(0.0013656, offset(1e-6));
        assertThat(shortBy(largeSwing(SIXTY), SIXTY)).isCloseTo(0.0043265, offset(1e-6));
    }

    @Test
    void springAgreesWithSteppedMotion() {
        double stepped = steppedPeriod(0.5, stretch -> -(250 / 3.7) * stretch);
        assertThat(swinging.springPeriod(3.7, 250)).isCloseTo(stepped, offset(1e-8));
        assertThat(swinging.turningSpringPeriod(3.7, 250)).isCloseTo(stepped, offset(1e-8));
    }

    private double largeSwing(double angle) {
        return answer(() -> swinging.largeSwingPeriod(2.5, 12.4, angle));
    }

    private static double shortBy(double period, double start) {
        return 1 - period / steppedPeriod(start, angle -> -(12.4 / 2.5) * Math.sin(angle));
    }

    /** Runge-Kutta steps from rest at start; the time between two crossings of the middle in the same direction. */
    private static double steppedPeriod(double start, DoubleUnaryOperator pull) {
        double step = 1e-4;
        double place = start;
        double speed = 0;
        double first = Double.NaN;
        for (int i = 0; i < 1_000_000; i++) {
            double before = place;
            double a1 = pull.applyAsDouble(place);
            double v2 = speed + step / 2 * a1;
            double a2 = pull.applyAsDouble(place + step / 2 * speed);
            double v3 = speed + step / 2 * a2;
            double a3 = pull.applyAsDouble(place + step / 2 * v2);
            double v4 = speed + step * a3;
            double a4 = pull.applyAsDouble(place + step * v3);
            place += step / 6 * (speed + 2 * v2 + 2 * v3 + v4);
            speed += step / 6 * (a1 + 2 * a2 + 2 * a3 + a4);
            if (before > 0 && place <= 0) {
                double crossed = step * (i + before / (before - place));
                if (!Double.isNaN(first)) {
                    return crossed - first;
                }
                first = crossed;
            }
        }
        throw new AssertionError("no whole swing within the step limit");
    }

    private static double answer(Supplier<Optional<Double>> call) {
        double[] found = {Double.NaN};
        assertThatCode(() -> found[0] = call.get().orElseThrow()).doesNotThrowAnyException();
        return found[0];
    }

    private static void gives(double expected, Supplier<Optional<Double>> call) {
        assertThat(answer(call)).isCloseTo(expected, offset(expected * 2e-15));
    }

    private static void isEmpty(Supplier<Optional<Double>> call) {
        assertThatCode(() -> assertThat(call.get()).isEmpty()).doesNotThrowAnyException();
    }

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " must ");
    }
}
