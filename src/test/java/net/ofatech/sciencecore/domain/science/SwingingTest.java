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
        double stepped = steppedPeriod(0.5, 0, stretch -> -(250 / 3.7) * stretch);
        assertThat(swinging.springPeriod(3.7, 250)).isCloseTo(stepped, offset(1e-8));
        assertThat(swinging.turningSpringPeriod(3.7, 250)).isCloseTo(stepped, offset(1e-8));
    }

    @Test
    void exactPeriodHoldsAtEveryAngle() {
        gives(2.3682463462860100, () -> swinging.exactPeriod(1, EARTH, Math.toRadians(90)));
        gives(2.0866121798349587, () -> swinging.exactPeriod(1, EARTH, Math.toRadians(45)));
        gives(6.3068959501903447, () -> swinging.exactPeriod(2.5, 12.4, 2.9));
        gives(6.3068959501903447, () -> swinging.exactPeriod(2.5, 12.4, -2.9));
        gives(47.498927312103727, () -> swinging.exactPeriod(1, EARTH, Math.nextDown(Math.PI)));
        for (int degrees = -179; degrees < 180; degrees++) {
            double angle = Math.toRadians(degrees);
            assertThat(answer(() -> swinging.exactPeriod(1, EARTH, angle))).isBetween(2.0064, 7.8272);
        }
        for (double none : new double[] {0, -0.0}) {
            gives(answer(() -> swinging.period(1.7, EARTH)), () -> swinging.exactPeriod(1.7, EARTH, none));
        }
        for (double angle : new double[] {SIXTY, Math.toRadians(170)}) {
            assertThat(shortBy(answer(() -> swinging.exactPeriod(2.5, 12.4, angle)), angle))
                    .isCloseTo(0, offset(1e-7));
        }
    }

    @Test
    void aSwingThatWouldBalanceOnTopHasNoExactPeriod() {
        for (double angle : new double[] {Math.PI, -Math.PI, 4, -4}) {
            assertThatThrownBy(() -> swinging.exactPeriod(1, EARTH, angle))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("angle must be below 180 degrees")
                    .hasMessageContaining("balance on top");
        }
    }

    @Test
    void angleAndSpeedFollowTheSwing() {
        double ten = Math.toRadians(10);
        gives(0.12372265605886370, () -> swinging.angleAt(ten, 1, EARTH, 0.25));
        gives(-0.38550531949779586, () -> swinging.speedAt(ten, 1, EARTH, 0.25));
        gives(-0.23982240258277934, () -> swinging.angleAt(0.3, 2.5, 12.4, 1.7));
        gives(1.0035146594854121, () -> swinging.speedAt(0.3, 2.5, 12.4, 1.7));
        gives(0.23982240258277934, () -> swinging.angleAt(-0.3, 2.5, 12.4, 1.7));
        gives(-1.0035146594854121, () -> swinging.speedAt(-0.3, 2.5, 12.4, 1.7));
        gives(0.3, () -> swinging.angleAt(0.3, 2.5, 12.4, 0));
        isPlainZero(() -> swinging.speedAt(0.3, 2.5, 12.4, 0));
        for (double none : new double[] {0, -0.0}) {
            isPlainZero(() -> swinging.angleAt(none, 2.5, 12.4, 1.7));
            isPlainZero(() -> swinging.speedAt(none, 2.5, 12.4, 1.7));
        }
        // no limit on the start angle, only a note in the docs
        gives(4, () -> swinging.angleAt(4, 2.5, 12.4, 0));
        gives(-0.3, () -> swinging.angleAt(0.3, 2.5, 12.4, answer(() -> swinging.period(2.5, 12.4)) / 2));
    }

    @Test
    void aDyingSwingShrinksAndSlowsDown() {
        double ten = Math.toRadians(10);
        gives(0.064207074988384536, () -> Optional.of(swinging.dyingSize(ten, 0.1, 10)));
        gives(0.21353109682878290, () -> Optional.of(swinging.dyingSize(0.3, 0.2, 1.7)));
        gives(0.21353109682878290, () -> Optional.of(swinging.dyingSize(-0.3, 0.2, 1.7)));
        gives(0.3, () -> Optional.of(swinging.dyingSize(0.3, 0, 1.7)));
        gives(0.3, () -> Optional.of(swinging.dyingSize(0.3, 0.2, 0)));
        isPlainZero(() -> Optional.of(swinging.dyingSize(-0.0, 0.2, 1.7)));
        isPlainZero(() -> Optional.of(swinging.dyingSize(0.3, 1e200, 1e200)));
        gives(2.0074330596622814, () -> swinging.dyingPeriod(1, EARTH, 0.1));
        gives(3.4746094143618940, () -> swinging.dyingPeriod(2.5, 12.4, 1.3));
        assertThat(answer(() -> swinging.dyingPeriod(2.5, 12.4, 1.3)))
                .isCloseTo(steppedPeriod(0.5, 1.3, angle -> -(12.4 / 2.5) * angle), offset(1e-7));
        for (double none : new double[] {0, -0.0}) {
            gives(answer(() -> swinging.period(2.5, 12.4)), () -> swinging.dyingPeriod(2.5, 12.4, none));
        }
    }

    @Test
    void tooMuchDampingLeavesNoSwing() {
        isEmpty(() -> swinging.dyingPeriod(2.5, 10, 2));
        isEmpty(() -> swinging.dyingPeriod(2.5, 10, Math.nextUp(2.0)));
        isEmpty(() -> swinging.dyingPeriod(2.5, 10, 1e300));
        assertThat(answer(() -> swinging.dyingPeriod(2.5, 10, Math.nextDown(2.0))))
                .isGreaterThan(1e8);
    }

    @Test
    void theNewSwingCallsAreEmptyWithoutGravityButStillCheckInput() {
        isEmpty(() -> swinging.exactPeriod(2, 0, 0.5));
        isEmpty(() -> swinging.angleAt(0.5, 2, 0, 1));
        isEmpty(() -> swinging.speedAt(0.5, 2, 0, 1));
        isEmpty(() -> swinging.dyingPeriod(2, 0, 0.1));
        isEmpty(() -> swinging.dyingPeriod(2, 0, 0));
        refuses("angle", () -> swinging.exactPeriod(2, 0, 4));
        refuses("time", () -> swinging.angleAt(0.5, 2, 0, -1));
        refuses("time", () -> swinging.speedAt(0.5, 2, 0, -1));
        refuses("damping", () -> swinging.dyingPeriod(2, 0, -1));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void theNewSwingCallsNameABadLength(double bad) {
        refuses("length", () -> swinging.exactPeriod(bad, EARTH, 0.5));
        refuses("length", () -> swinging.angleAt(0.5, bad, EARTH, 1));
        refuses("length", () -> swinging.speedAt(0.5, bad, EARTH, 1));
        refuses("length", () -> swinging.dyingPeriod(bad, EARTH, 0.1));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void theNewSwingCallsNameBadGravityTimeAndDamping(double bad) {
        refuses("gravity", () -> swinging.exactPeriod(2, bad, 0.5));
        refuses("gravity", () -> swinging.angleAt(0.5, 2, bad, 1));
        refuses("gravity", () -> swinging.speedAt(0.5, 2, bad, 1));
        refuses("gravity", () -> swinging.dyingPeriod(2, bad, 0.1));
        refuses("time", () -> swinging.angleAt(0.5, 2, EARTH, bad));
        refuses("time", () -> swinging.speedAt(0.5, 2, EARTH, bad));
        refuses("time", () -> swinging.dyingSize(0.5, 0.1, bad));
        refuses("damping", () -> swinging.dyingSize(0.5, bad, 1));
        refuses("damping", () -> swinging.dyingPeriod(2, EARTH, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void theNewSwingCallsNameABadAngle(double bad) {
        refuses("angle must be a finite number", () -> swinging.exactPeriod(2, EARTH, bad));
        refuses("start angle", () -> swinging.angleAt(bad, 2, EARTH, 1));
        refuses("start angle", () -> swinging.speedAt(bad, 2, EARTH, 1));
        refuses("start angle", () -> swinging.dyingSize(bad, 0.1, 1));
    }

    @Test
    void theNewSwingCallsWorkAtTheEdgesOfADouble() {
        double turn = 2 * Math.PI;
        for (double huge : new double[] {1e300, 1e-300}) {
            gives(turn, () -> swinging.exactPeriod(huge, huge, 0));
            gives(Math.cos(1), () -> swinging.angleAt(1, huge, huge, 1));
            gives(turn, () -> swinging.dyingPeriod(huge, huge, 1e-20));
        }
        gives(turn * 1e200, () -> swinging.exactPeriod(1e200, 1e-200, 0));
        gives(turn * 1e200, () -> swinging.dyingPeriod(1e200, 1e-200, 0));
        gives(-1e-100, () -> swinging.speedAt(1e-200, 1e300, 1e300, 1e-200));
        gives(3.6678745841776874e-48, () -> Optional.of(swinging.dyingSize(1e300, 800, 1)));
        refuses("exact period", () -> swinging.exactPeriod(1e308, Double.MIN_VALUE, 0.5));
        refuses("dying period", () -> swinging.dyingPeriod(1e308, Double.MIN_VALUE, 0));
        refuses("speed at a time", () -> swinging.speedAt(1e300, 1e300, 1e300, 1));
        refuses("time in the swing", () -> swinging.angleAt(1, 1e-300, 1e300, 1e300));
        refuses("time in the swing", () -> swinging.speedAt(1, 1e-300, 1e300, 1e300));
    }

    private static void isPlainZero(Supplier<Optional<Double>> call) {
        assertThat(Double.doubleToRawLongBits(answer(call))).isZero();
    }

    private double largeSwing(double angle) {
        return answer(() -> swinging.largeSwingPeriod(2.5, 12.4, angle));
    }

    private static double shortBy(double period, double start) {
        return 1 - period / steppedPeriod(start, 0, angle -> -(12.4 / 2.5) * Math.sin(angle));
    }

    /** Runge-Kutta steps from rest at start; the time between two crossings of the middle in the same direction. */
    private static double steppedPeriod(double start, double damping, DoubleUnaryOperator pull) {
        double step = 1e-4;
        double place = start;
        double speed = 0;
        double first = Double.NaN;
        for (int i = 0; i < 1_000_000; i++) {
            double before = place;
            double a1 = pull.applyAsDouble(place) - 2 * damping * speed;
            double v2 = speed + step / 2 * a1;
            double a2 = pull.applyAsDouble(place + step / 2 * speed) - 2 * damping * v2;
            double v3 = speed + step / 2 * a2;
            double a3 = pull.applyAsDouble(place + step / 2 * v2) - 2 * damping * v3;
            double v4 = speed + step * a3;
            double a4 = pull.applyAsDouble(place + step * v3) - 2 * damping * v4;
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
        assertThat(answer(call)).isCloseTo(expected, offset(Math.abs(expected) * 2e-15));
    }

    private static void isEmpty(Supplier<Optional<Double>> call) {
        assertThatCode(() -> assertThat(call.get()).isEmpty()).doesNotThrowAnyException();
    }

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call)
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith(name.contains(" must ") ? name : name + " must ");
    }
}
