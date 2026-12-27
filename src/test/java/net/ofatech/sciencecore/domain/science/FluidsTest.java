package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Assertions.withinPercentage;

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

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " ");
    }
}
