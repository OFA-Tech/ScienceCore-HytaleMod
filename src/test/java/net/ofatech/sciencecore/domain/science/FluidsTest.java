package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Assertions.withinPercentage;

import java.util.function.DoubleSupplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class FluidsTest {

    private final Fluids fluids = Calculations.get().fluids();

    @Test
    void dragMatchesTheHandWorkedForce() {
        // Half the density times the drag number and area is 0.129390625; 49 of those gives 6.340140625 N.
        assertThat(fluids.drag(1.225, 7, 0.5, 0.4225)).isCloseTo(6.340140625, within(1e-12));
    }

    @Test
    void doublingSpeedQuadruplesDrag() {
        assertThat(fluids.drag(1.225, 14, 0.5, 0.4225)).isCloseTo(25.3605625, within(1e-12));
    }

    @ParameterizedTest
    @CsvSource({"0, 7, 0.5, 0.4225", "1.225, 0, 0.5, 0.4225", "1.225, 7, 0, 0.4225", "1.225, 7, 0.5, 0"})
    void aZeroFactorMakesDragZero(double density, double speed, double dragNumber, double area) {
        assertThat(fluids.drag(density, speed, dragNumber, area)).isZero();
    }

    @Test
    void zeroAreaMakesDragZeroEvenAtExtremeSpeed() {
        assertThat(fluids.drag(1.225, Double.MAX_VALUE, 0.5, 0)).isZero();
    }

    @ParameterizedTest
    @CsvSource({"9.80665, 71.7899066834", "32, 129.6815044542"})
    void terminalSpeedMatchesTheHandWorkedSpeed(double gravity, double expected) {
        // The denominator is 0.25878125 and twice the weights are 1333.7044 N and 4352 N.
        assertThat(fluids.terminalSpeed(68, gravity, 1.225, 0.4225, 0.5))
                .hasValueSatisfying(speed -> assertThat(speed).isCloseTo(expected, within(1e-9)));
    }

    @ParameterizedTest
    @CsvSource({"9.80665, 666.8522", "32, 2176"})
    void dragBalancesWeightAtTerminalSpeed(double gravity, double weight) {
        assertThat(fluids.terminalSpeed(68, gravity, 1.225, 0.4225, 0.5))
                .hasValueSatisfying(speed ->
                        assertThat(fluids.drag(1.225, speed, 0.5, 0.4225)).isCloseTo(weight, within(1e-9)));
    }

    @Test
    void hytaleGravityRaisesTerminalSpeedByTheExpectedRatio() {
        double real = fluids.terminalSpeed(68, 9.80665, 1.225, 0.4225, 0.5).orElseThrow();
        double game = fluids.terminalSpeed(68, 32, 1.225, 0.4225, 0.5).orElseThrow();
        assertThat(game / real).isCloseTo(1.806403023, within(1e-9));
    }

    @ParameterizedTest
    @CsvSource({"1.225, 0.4225, 0.5", "0, 0.4225, 0.5", "1.225, 0, 0.5", "1.225, 0.4225, 0"})
    void withoutGravityTheSpeedIsZero(double density, double area, double dragNumber) {
        assertThat(fluids.terminalSpeed(68, 0, density, area, dragNumber)).contains(0.0);
    }

    @ParameterizedTest
    @CsvSource({"0, 0.4225, 0.5", "1.225, 0, 0.5", "1.225, 0.4225, 0"})
    void withGravityAndNoDragThereIsNoLimit(double density, double area, double dragNumber) {
        assertThat(fluids.terminalSpeed(68, 9.80665, density, area, dragNumber)).isEmpty();
    }

    @Test
    void zeroMassIsRefused() {
        refuses("mass", () -> fluids.terminalSpeed(0, 9.80665, 1.225, 0.4225, 0.5));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void dragNamesEachBadInput(double bad) {
        refuses("density", () -> fluids.drag(bad, 1, 1, 1));
        refuses("speed", () -> fluids.drag(1, bad, 1, 1));
        refuses("drag number", () -> fluids.drag(1, 1, bad, 1));
        refuses("area", () -> fluids.drag(1, 1, 1, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void terminalSpeedNamesEachBadInput(double bad) {
        refuses("mass", () -> fluids.terminalSpeed(bad, 1, 1, 1, 1));
        refuses("gravity", () -> fluids.terminalSpeed(1, bad, 1, 1, 1));
        refuses("density", () -> fluids.terminalSpeed(1, 1, bad, 1, 1));
        refuses("area", () -> fluids.terminalSpeed(1, 1, 1, bad, 1));
        refuses("drag number", () -> fluids.terminalSpeed(1, 1, 1, 1, bad));
    }

    @Test
    void terminalSpeedValidatesBeforeReturningZero() {
        refuses("drag number", () -> fluids.terminalSpeed(1, 0, 1, 1, Double.NaN));
    }

    @Test
    void terminalSpeedValidatesBeforeReturningEmpty() {
        refuses("area", () -> fluids.terminalSpeed(1, 1, 0, -1, 1));
    }

    @Test
    void dragOverflowNamesTheResult() {
        refuses("drag", () -> fluids.drag(1, Double.MAX_VALUE, 1, 1));
    }

    @Test
    void terminalSpeedOverflowNamesTheResult() {
        refuses("terminal speed", () -> fluids.terminalSpeed(1e300, 1e300, 1e-300, 1e-300, 1));
    }

    @Test
    void aTinyAirProductStillHasAFiniteLimit() {
        // The air product is about 1e-400; 4e-200 divided by it gives about 4e200.
        assertThat(fluids.terminalSpeed(2e-200, 1, 1e-200, 1e-200, 1))
                .hasValueSatisfying(speed -> assertThat(speed).isCloseTo(2e100, withinPercentage(1e-9)));
    }

    /** Each group of inputs has an ordinary answer, but a plain product on the way would overflow or underflow. */
    @Test
    void extremeInputsStillGiveTheRightAnswer() {
        assertThat(fluids.drag(1e-200, 1e-100, 1e200, 1e200)).isCloseTo(0.5, within(1e-12));
        assertThat(fluids.drag(1e200, 1e100, 1e-200, 1e-200)).isCloseTo(0.5, within(1e-12));
        assertThat(fluids.terminalSpeed(2e200, 1e200, 1e200, 1e200, 1).orElseThrow())
                .isCloseTo(2, within(1e-12));
        assertThat(fluids.terminalSpeed(2e-200, 1e-200, 1e-200, 1e-200, 1).orElseThrow())
                .isCloseTo(2, within(1e-12));
    }

    @Test
    void theEdgesOfOrdinaryNumbersAreCalculated() {
        assertThat(fluids.drag(1e60, 1e60, 1e60, 1e60)).isCloseTo(5e299, withinPercentage(1e-9));
        assertThat(fluids.drag(1e-60, 1e-60, 1e-60, 1e-60)).isCloseTo(5e-301, withinPercentage(1e-9));
        assertThat(fluids.terminalSpeed(2e60, 1e60, 1e-60, 1e-60, 1e-60).orElseThrow())
                .isCloseTo(2e150, withinPercentage(1e-9));
    }

    @Test
    void liquidPressureUsesDepthAndDoublesWithGravity() {
        answers(26265, () -> fluids.pressureAtDepth(1030, 8.5, 3));
        answers(52530, () -> fluids.pressureAtDepth(1030, 17, 3));
    }

    @Test
    void buoyancyIsTheWeightOfDisplacedLiquid() {
        answers(2142, () -> fluids.buoyancy(1020, 0.25, 8.4));
    }

    @Test
    void volumeFlowUsesAreaAndAverageSpeed() {
        answers(1.75, () -> fluids.volumeFlow(0.625, 2.8));
    }

    @Test
    void massFlowAlsoUsesDensity() {
        answers(1825, () -> fluids.massFlow(1000, 0.125, 14.6));
    }

    @Test
    void speedChangesToKeepVolumeFlowTheSame() {
        answers(5.25, () -> fluids.speedAfterNarrowing(3.5, 0.75, 0.5));
        answers(2.4, () -> fluids.speedAfterNarrowing(3.6, 0.5, 0.75));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.0})
    void zeroFluidFactorsGivePlainZero(double zero) {
        plainZero(() -> fluids.pressureAtDepth(zero, 9, 2));
        plainZero(() -> fluids.pressureAtDepth(1000, zero, 2));
        plainZero(() -> fluids.pressureAtDepth(1000, 9, zero));
        plainZero(() -> fluids.buoyancy(zero, 2, 9));
        plainZero(() -> fluids.buoyancy(1000, zero, 9));
        plainZero(() -> fluids.buoyancy(1000, 2, zero));
        plainZero(() -> fluids.volumeFlow(zero, 2));
        plainZero(() -> fluids.volumeFlow(0.5, zero));
        plainZero(() -> fluids.massFlow(zero, 0.5, 2));
        plainZero(() -> fluids.massFlow(1000, zero, 2));
        plainZero(() -> fluids.massFlow(1000, 0.5, zero));
        plainZero(() -> fluids.speedAfterNarrowing(zero, 0.5, 0.25));
        plainZero(() -> fluids.speedAfterNarrowing(2, zero, 0.25));
    }

    @ParameterizedTest
    @CsvSource({
        "1e200, 1e200, 1e-200, 1e200", "1e200, 1e-200, 1e200, 1e200", "1e-200, 1e200, 1e200, 1e200",
        "1e-200, 1e-200, 1e200, 1e-200", "1e-200, 1e200, 1e-200, 1e-200", "1e200, 1e-200, 1e-200, 1e-200"
    })
    void threeFluidFactorsKeepFiniteAnswersInEveryOrder(double first, double second, double third, double expected) {
        answers(expected, () -> fluids.pressureAtDepth(first, second, third));
        answers(expected, () -> fluids.buoyancy(first, second, third));
        answers(expected, () -> fluids.massFlow(first, second, third));
    }

    @Test
    void narrowingKeepsFiniteAnswersAcrossExtremeAreas() {
        answers(1e200, () -> fluids.speedAfterNarrowing(1e200, 1e200, 1e200));
        answers(1e-200, () -> fluids.speedAfterNarrowing(1e-200, 1e-200, 1e-200));
        answers(1e200, () -> fluids.speedAfterNarrowing(1e-200, 1e200, 1e-200));
        answers(1e200, () -> fluids.speedAfterNarrowing(1e200, 1e-200, 1e-200));
        answers(1e-200, () -> fluids.speedAfterNarrowing(1e200, 1e-200, 1e200));
        answers(1e-200, () -> fluids.speedAfterNarrowing(1e-200, 1e200, 1e200));
    }

    @Test
    void fasterFlowLowersPressureAndSlowerFlowRaisesIt() {
        answers(90510, () -> fluids.pressureAfterSpeedChange(101000, 1049, 4, 6));
        answers(111490, () -> fluids.pressureAfterSpeedChange(101000, 1049, 6, 4));
    }

    @Test
    void nearlyEqualSpeedsKeepThePressureChangeAccurate() {
        // 40-digit arithmetic using the exact double inputs gives 15.000000002024757294646406077386500 Pa.
        answers(15.000000002024757, () -> fluids.pressureAfterSpeedChange(16, 1000, 1000, 1000.000001));
    }

    @Test
    void equalSpeedsAndZeroDensityReturnTheOriginalPressureExactly() {
        assertThatCode(() -> {
                    assertThat(fluids.pressureAfterSpeedChange(101325.125, Double.MAX_VALUE, 1e308, 1e308))
                            .isEqualTo(101325.125);
                    assertThat(fluids.pressureAfterSpeedChange(Double.MIN_VALUE, 0, 1e308, 0))
                            .isEqualTo(Double.MIN_VALUE);
                })
                .doesNotThrowAnyException();
        plainZero(() -> fluids.pressureAfterSpeedChange(-0.0, 1000, 2, 2));
        plainZero(() -> fluids.pressureAfterSpeedChange(-0.0, -0.0, 3, 7));
        plainZero(() -> fluids.pressureAfterSpeedChange(-0.0, -0.0, 7, 3));
    }

    @Test
    void absolutePressureMayReachZeroButNotGoBelowIt() {
        plainZero(() -> fluids.pressureAfterSpeedChange(18, 4, 0, 3));
        refuses("pressure after speed change", () -> fluids.pressureAfterSpeedChange(17.999999999999996, 4, 0, 3));
        refuses("pressure after speed change", () -> fluids.pressureAfterSpeedChange(-0.0, 1, 0, 1e-200));
        refuses(
                "pressure after speed change",
                () -> fluids.pressureAfterSpeedChange(0, Double.MIN_VALUE, 0, Double.MIN_VALUE));
        answers(18, () -> fluids.pressureAfterSpeedChange(0, 4, 3, -0.0));
    }

    @Test
    void nearlyCancelledPressureKeepsItsSignAndMagnitude() {
        // The exact binary inputs give -4.4408920985006301e-18 and +1.0658141036401502e-16 Pa.
        refuses("pressure after speed change", () -> fluids.pressureAfterSpeedChange(0.6050000000000001, 1, 0, 1.1));
        answers(1.0658141036401502e-16, () -> fluids.pressureAfterSpeedChange(0.6050000000000002, 1, 0, 1.1));
        answers(12.5, () -> fluids.pressureAfterSpeedChange(0x1p127, 1, 5, 0x1p64));
        assertThatCode(() -> assertThat(fluids.pressureAfterSpeedChange(24.332000000000004, 0.8, 0.1, 7.8))
                        .isEqualTo(4.049871549227646e-15))
                .doesNotThrowAnyException();
    }

    @Test
    void nearlyCancelledPressureRoundsSubnormalAnswersToNearestEven() {
        assertThatCode(() -> {
                    assertThat(fluids.pressureAfterSpeedChange(2, 1, 1e-160, 2)).isEqualTo(5e-321);
                    assertThat(fluids.pressureAfterSpeedChange(2, 1, 3e-162, 2)).isEqualTo(Double.MIN_VALUE);
                    assertThat(fluids.pressureAfterSpeedChange(6, 3, 0x1p-537, 2))
                            .isEqualTo(1e-323);
                })
                .doesNotThrowAnyException();
        plainZero(() -> fluids.pressureAfterSpeedChange(2, 1, 0x1p-537, 2));
    }

    @Test
    void pressureChangeKeepsFiniteAnswersWithoutSquaringExtremeSpeeds() {
        answers(5e199, () -> fluids.pressureAfterSpeedChange(0, 1e-200, 1e200, 0));
        answers(5e199, () -> fluids.pressureAfterSpeedChange(Double.MIN_VALUE, 1e-200, 1e200, 0));
        answers(5e-101, () -> fluids.pressureAfterSpeedChange(0, 1e300, 1e-200, 0));
        answers(17, () -> fluids.pressureAfterSpeedChange(17, Double.MIN_VALUE, 0, 1e-200));
        answers(17, () -> fluids.pressureAfterSpeedChange(17, Double.MIN_VALUE, 1e-200, 0));
        answers(
                3.193344495255551e292,
                () -> fluids.pressureAfterSpeedChange(0, 1e-308, 1.6e308, 1.5999999999999997e308));
        answers(4.75e307, () -> fluids.pressureAfterSpeedChange(1.6e308, 1, 0, 1.5e154));
        answers(1e307, () -> fluids.pressureAfterSpeedChange(1.6e308, 3, 0, 1e154));
        answers(2.4703282292062327e-16, () -> fluids.pressureAfterSpeedChange(0, Double.MIN_VALUE, 1e154, 0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void theNewFluidFormulasNameEveryBadInput(double bad) {
        refuses("density", () -> fluids.pressureAtDepth(bad, 9, 2));
        refuses("gravity", () -> fluids.pressureAtDepth(1000, bad, 2));
        refuses("depth", () -> fluids.pressureAtDepth(1000, 9, bad));
        refuses("density", () -> fluids.buoyancy(bad, 2, 9));
        refuses("volume", () -> fluids.buoyancy(1000, bad, 9));
        refuses("gravity", () -> fluids.buoyancy(1000, 2, bad));
        refuses("area", () -> fluids.volumeFlow(bad, 2));
        refuses("speed", () -> fluids.volumeFlow(0.5, bad));
        refuses("density", () -> fluids.massFlow(bad, 0.5, 2));
        refuses("area", () -> fluids.massFlow(1000, bad, 2));
        refuses("speed", () -> fluids.massFlow(1000, 0.5, bad));
        refuses("speed", () -> fluids.speedAfterNarrowing(bad, 0.5, 0.25));
        refuses("area", () -> fluids.speedAfterNarrowing(2, bad, 0.25));
        refuses("new area", () -> fluids.speedAfterNarrowing(2, 0.5, bad));
        refuses("pressure must", () -> fluids.pressureAfterSpeedChange(bad, 1000, 3, 2));
        refuses("density", () -> fluids.pressureAfterSpeedChange(101000, bad, 2, 2));
        refuses("speed", () -> fluids.pressureAfterSpeedChange(101000, 0, bad, 3));
        refuses("new speed", () -> fluids.pressureAfterSpeedChange(101000, 0, 2, bad));
    }

    @Test
    void narrowingNeedsPositiveNewAreaEvenWithoutFlow() {
        refuses("new area", () -> fluids.speedAfterNarrowing(0, 0.5, 0));
        refuses("new area", () -> fluids.speedAfterNarrowing(2, 0, -0.0));
    }

    @Test
    void theNewFluidFormulasNameAnOverflowingResult() {
        double huge = Double.MAX_VALUE;
        refuses("pressure at depth", () -> fluids.pressureAtDepth(huge, 2, 3));
        refuses("buoyancy", () -> fluids.buoyancy(huge, 2, 3));
        refuses("volume flow", () -> fluids.volumeFlow(huge, 2));
        refuses("mass flow", () -> fluids.massFlow(huge, 2, 3));
        refuses("speed after narrowing", () -> fluids.speedAfterNarrowing(huge, 2, 0.5));
        refuses("pressure after speed change", () -> fluids.pressureAfterSpeedChange(huge, 1000, huge, 0));
        refuses("pressure after speed change", () -> fluids.pressureAfterSpeedChange(1.5e308, 4, 1e154, 0));
        refuses("pressure after speed change", () -> fluids.pressureAfterSpeedChange(101000, 1e300, 1e10, 0));
        refuses("pressure after speed change", () -> fluids.pressureAfterSpeedChange(101000, 1000, 1e200, 0));
    }

    private static void answers(double expected, DoubleSupplier call) {
        assertThatCode(() -> assertThat(call.getAsDouble()).isCloseTo(expected, within(expected * 1e-12)))
                .doesNotThrowAnyException();
    }

    private static void plainZero(DoubleSupplier call) {
        assertThatCode(() -> assertThat(Double.doubleToRawLongBits(call.getAsDouble()))
                        .isZero())
                .doesNotThrowAnyException();
    }

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " ");
    }
}
