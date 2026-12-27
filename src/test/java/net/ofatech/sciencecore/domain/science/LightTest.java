package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.offset;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Optional;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Expected numbers were worked out by hand, never recomputed with the formula. */
class LightTest {

    private final Light light = Calculations.get().light();

    @Test
    void speedInIsLightSpeedDividedByIndex() {
        answers(299792458.0, () -> light.speedIn(1));
        answers(225407863.15789473, () -> light.speedIn(1.33));
        answers(2.99792458e-292, () -> light.speedIn(1e300));
    }

    @Test
    void indexBelowOneIsRefusedEvenNextDown() {
        refuses("index", () -> light.speedIn(Math.nextDown(1)));
        refuses("index", () -> light.speedIn(0.0));
        refuses("index", () -> light.speedIn(-0.0));
        refuses("index", () -> light.speedIn(-1));
        assertThatThrownBy(() -> light.speedIn(-1)).hasMessageStartingWith("index must be 1 or more");
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void indexMustBeFinite(double bad) {
        refuses("index", () -> light.speedIn(bad));
    }

    @Test
    void imageDistanceIsFocalTimesObjectOverObjectMinusFocal() {
        gives(0.15, () -> light.imageDistance(0.1, 0.3));
        gives(0.75, () -> light.imageDistance(0.3, 0.5));
        gives(0.50000000025, () -> light.imageDistance(0.5, 1e9));
        gives(0.10000000001, () -> light.imageDistance(0.1, 1e9));
    }

    @Test
    void objectAtFocalLengthGivesNoImage() {
        isEmpty(() -> light.imageDistance(0.3, 0.3));
        isEmpty(() -> light.imageDistance(1e200, 1e200));
        isEmpty(() -> light.imageDistance(1e-200, 1e-200));
    }

    @Test
    void oneDoubleAboveAndBelowFocalLengthGivesVeryLargeAnswers() {
        double focal = 1e200;
        gives(highPrecision(focal, Math.nextUp(focal)), () -> light.imageDistance(focal, Math.nextUp(focal)));
        gives(highPrecision(focal, Math.nextDown(focal)), () -> light.imageDistance(focal, Math.nextDown(focal)));
    }

    @Test
    void swappedFocalAndObjectGiveADifferentResult() {
        gives(0.15, () -> light.imageDistance(0.1, 0.3));
        gives(-0.15, () -> light.imageDistance(0.3, 0.1));
    }

    @Test
    void objectInsideFocalLengthGivesANegativeImageDistance() {
        gives(-0.6, () -> light.imageDistance(0.3, 0.2));
        gives(-1e200, () -> light.imageDistance(1e200, 5e199));
    }

    @Test
    void imageDistanceTooLargeIsRefusedWithItsName() {
        refuses("image distance", () -> light.imageDistance(1e300, Math.nextUp(1e300)));
        refuses("image distance", () -> light.imageDistance(1e300, Math.nextDown(1e300)));
    }

    @Test
    void noMiddleStepOverflowsOrIsLost() {
        gives(2e200, () -> light.imageDistance(1e200, 2e200)); // multiplying first overflows
        gives(-2e200, () -> light.imageDistance(2e200, 1e200)); // same, negative answer
        gives(1e-200, () -> light.imageDistance(1e-200, 1e200)); // dividing first underflows to 0
        gives(-1e-200, () -> light.imageDistance(1e200, 1e-200)); // the other division first
        gives(2e-200, () -> light.imageDistance(1e-200, 2e-200));
        gives(-2e-200, () -> light.imageDistance(2e-200, 1e-200));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, 0.0, -0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void focalLengthMustBeAboveZero(double bad) {
        refuses("focal length", () -> light.imageDistance(bad, 0.3));
        refuses("focal length", () -> light.imageDistance(bad, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, 0.0, -0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void objectDistanceMustBeAboveZero(double bad) {
        refuses("object distance", () -> light.imageDistance(0.3, bad));
    }

    @Test
    void imageSizeIsObjectSizeTimesImageDistanceOverObjectDistance() {
        answers(0.5, () -> light.imageSize(1.0, 0.3, 0.15));
        answers(1.0, () -> light.imageSize(2.0, 0.3, 0.15));
        answers(0.0225, () -> light.imageSize(0.3, 2.0, 0.15));
    }

    @Test
    void negativeAndPositiveImageDistanceGiveTheSameSize() {
        assertThat(light.imageSize(1.0, 0.3, 0.15)).isCloseTo(light.imageSize(1.0, 0.3, -0.15), within(0.0));
    }

    @Test
    void zeroSizeOrDistanceGivesPlainZeroNeverMinusZero() {
        plainZero(() -> light.imageSize(0.0, 0.3, 0.5));
        plainZero(() -> light.imageSize(-0.0, 0.3, 0.5));
        plainZero(() -> light.imageSize(1.0, 0.3, 0.0));
        plainZero(() -> light.imageSize(1.0, 0.3, -0.0));
    }

    @Test
    void swappedArgumentsGiveADifferentResult() {
        assertThat(light.imageSize(2.0, 0.3, 0.15)).isCloseTo(1.0, within(0.0));
        assertThat(light.imageSize(0.3, 2.0, 0.15)).isCloseTo(0.0225, within(0.0));
    }

    @Test
    void noMiddleStepOverflowsOrIsLostInImageSize() {
        answers(1e200, () -> light.imageSize(1e200, 1e200, 1e200)); // multiplying first overflows
        answers(1e200, () -> light.imageSize(1e200, 1e200, -1e200)); // same, negative image distance
        answers(1e-200, () -> light.imageSize(1e-200, 1e-200, 1e-200)); // multiplying first underflows to 0
        answers(1e300, () -> light.imageSize(1e-100, 1e-200, 1e200)); // dividing first overflows
        answers(1e-200, () -> light.imageSize(1e200, 1e200, 1e-200)); // dividing first underflows to 0
        answers(1e200, () -> light.imageSize(1e200, 1e-200, 1e-200)); // size over distance overflows
        answers(1e-200, () -> light.imageSize(1e-200, 1e200, 1e200)); // size over distance underflows to 0
    }

    @Test
    void imageSizeResultTooLargeIsRefusedWithItsName() {
        refuses("image size", () -> light.imageSize(1e300, 1e-150, 1e300));
        refuses("image size", () -> light.imageSize(1e300, 1e-150, -1e300));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void objectSizeIsZeroOrMore(double bad) {
        refuses("object size", () -> light.imageSize(bad, 0.3, 0.15));
        refuses("object size", () -> light.imageSize(bad, 0.3, 0.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, 0.0, -0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void objectDistanceMustBeAboveZeroForImageSize(double bad) {
        refuses("object distance", () -> light.imageSize(0.0, bad, 0.5));
        refuses("object distance", () -> light.imageSize(0.0, bad, 0.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void imageDistanceForImageSizeMustBeFinite(double bad) {
        refuses("image distance", () -> light.imageSize(1.0, 0.3, bad));
    }

    @Test
    void mirrorFocalLengthIsHalfTheRadius() {
        answers(0.2, () -> light.mirrorFocalLength(0.4));
        answers(1e300, () -> light.mirrorFocalLength(2e300));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, 0.0, -0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void radiusMustBeAboveZero(double bad) {
        refuses("radius", () -> light.mirrorFocalLength(bad));
    }

    /** 45 degrees from empty space into index 1.33, and back out. */
    @Test
    void bendFollowsTheSines() {
        answers(0.5605584137424606, () -> answer(() -> light.bend(Math.PI / 4, 1, 1.33)));
        answers(Math.PI / 4, () -> answer(() -> light.bend(0.5605584137424606, 1.33, 1)));
        for (double zero : new double[] {0, -0.0}) {
            plainZero(() -> answer(() -> light.bend(zero, 1, 1.33)));
            plainZero(() -> answer(() -> light.bend(zero, 1.5, 1.5)));
        }
    }

    @Test
    void bendWithEqualIndexesGivesTheAngleBackUnchanged() {
        for (double angle : new double[] {0.1, 0.7, 1.3, Math.nextDown(Math.PI / 2)}) {
            assertThat(answer(() -> light.bend(angle, 1.33, 1.33))).isEqualTo(angle);
        }
    }

    @Test
    void bendIsEmptyWhenTheLightCannotLeave() {
        double limit = Math.asin(1 / 1.33);
        assertThat(light.bend(Math.PI / 3, 1.33, 1)).isEmpty();
        assertThat(light.bend(limit + 1e-12, 1.33, 1)).isEmpty();
        assertThat(answer(() -> light.bend(limit - 1e-12, 1.33, 1))).isLessThan(Math.PI / 2 - 1e-7);
        assertThat(light.bend(0.5, 1e200, 1)).isEmpty();
    }

    /** Rounding lands on either side of 1 here, and neither side may show. */
    @Test
    void bendAtTheLimitingAngleIsNinetyDegrees() {
        for (int from = 101; from <= 400; from++) {
            for (int to = 100; to < from; to += 7) {
                double index = from / 100.0;
                double newIndex = to / 100.0;
                assertThat(light.bend(Math.asin(newIndex / index), index, newIndex))
                        .as("%s into %s", index, newIndex)
                        .contains(Math.PI / 2);
            }
        }
    }

    @Test
    void bendRefusesBadInputs() {
        for (double bad :
                new double[] {-0.1, Math.PI / 2, 2, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            refuses("angle", () -> light.bend(bad, 1.33, 1));
            refuses("angle", () -> light.bend(bad, 1.33, 1.33));
        }
        for (double bad : new double[] {
            Math.nextDown(1.0), 0, -1.33, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY
        }) {
            refuses("index", () -> light.bend(0.5, bad, 1.33));
            refuses("new index", () -> light.bend(0.5, 1.33, bad));
        }
    }

    private static double highPrecision(double focalLength, double objectDistance) {
        return new BigDecimal(focalLength)
                .multiply(new BigDecimal(objectDistance))
                .divide(new BigDecimal(objectDistance).subtract(new BigDecimal(focalLength)), MathContext.DECIMAL128)
                .doubleValue();
    }

    private static void answers(double expected, DoubleSupplier call) {
        assertThatCode(() -> assertThat(call.getAsDouble()).isCloseTo(expected, within(Math.abs(expected) * 1e-12)))
                .doesNotThrowAnyException();
    }

    private static void plainZero(DoubleSupplier call) {
        assertThatCode(() -> assertThat(Double.doubleToRawLongBits(call.getAsDouble()))
                        .isZero())
                .doesNotThrowAnyException();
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
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " must");
    }
}
