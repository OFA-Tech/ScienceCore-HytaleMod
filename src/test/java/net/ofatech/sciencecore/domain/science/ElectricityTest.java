package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.offset;

import java.util.function.DoubleSupplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Hand-worked expected values, never recomputed with the same formula. */
class ElectricityTest {

    private final Electricity electricity = Calculations.get().electricity();

    @Test
    void voltageIsCurrentTimesResistance() {
        assertThat(electricity.voltage(3.0, 7.0)).isEqualTo(21.0);
        assertThat(electricity.voltage(-3.0, 7.0)).isEqualTo(-21.0);
        assertThat(electricity.voltage(0, 7.0)).isZero();
        assertThatCode(() -> assertThat(electricity.voltage(3.0, 0)).isZero()).doesNotThrowAnyException();
    }

    @Test
    void currentIsVoltageOverResistance() {
        assertThat(electricity.current(21.0, 7.0)).isEqualTo(3.0);
        assertThat(electricity.current(-21.0, 7.0)).isEqualTo(-3.0);
        assertThat(electricity.current(0, 7.0)).isZero();
    }

    @Test
    void resistanceIsVoltageOverCurrent() {
        assertThat(electricity.resistance(21.0, 3.0)).isEqualTo(7.0);
        assertThat(electricity.resistance(-21.0, -3.0)).isEqualTo(7.0);
        assertThat(electricity.resistance(0, 3.0)).isEqualTo(0);
        assertThat(electricity.resistance(0, -3.0)).isEqualTo(0);
    }

    @Test
    void powerIsVoltageTimesCurrent() {
        assertThat(electricity.power(11.0, 7.0)).isEqualTo(77.0);
        assertThat(electricity.power(-11.0, 7.0)).isEqualTo(-77.0);
        assertThat(electricity.power(11.0, -7.0)).isEqualTo(-77.0);
    }

    @Test
    void wireHeatIsCurrentSquaredTimesResistance() {
        assertThat(electricity.wireHeat(3.0, 4.0)).isEqualTo(36.0);
        assertThat(electricity.wireHeat(-3.0, 4.0)).isEqualTo(36.0);
        assertThat(electricity.wireHeat(0, 4.0)).isZero();
    }

    @Test
    void wireResistanceIsResistivityTimesLengthOverArea() {
        near(1.7, () -> electricity.wireResistance(1.7e-8, 100.0, 1e-6));
    }

    @Test
    void warmResistanceIsResistanceTimesOnePlusCoefficientTimesWarming() {
        assertThat(electricity.warmResistance(100.0, 0.004, 50.0)).isEqualTo(120.0);
        assertThat(electricity.warmResistance(100.0, -0.004, 50.0)).isEqualTo(80.0);
        assertThat(electricity.warmResistance(100.0, 0.004, -50.0)).isEqualTo(80.0);
        assertThatCode(() ->
                        assertThat(electricity.warmResistance(0, 0.004, 50.0)).isZero())
                .doesNotThrowAnyException();
    }

    @Test
    void inRowIsTheSum() {
        assertThat(electricity.inRow(10.0, 20.0, 30.0)).isEqualTo(60.0);
        assertThat(electricity.inRow(5.0)).isEqualTo(5.0);
        assertThatCode(() -> assertThat(electricity.inRow(0, 10.0)).isEqualTo(10.0))
                .doesNotThrowAnyException();
    }

    @Test
    void sideBySideIsOneOverTheSumOfInverses() {
        assertThat(electricity.sideBySide(60.0, 120.0)).isEqualTo(40.0);
        assertThat(electricity.sideBySide(30.0)).isEqualTo(30.0);
        assertThat(electricity.sideBySide(0.0, 100.0)).isZero();
    }

    @Test
    void chargeIsCapacitanceTimesVoltage() {
        assertThat(electricity.charge(1e-6, 12.0)).isEqualTo(1.2e-5);
        assertThat(electricity.charge(1e-6, -12.0)).isEqualTo(-1.2e-5);
        assertThatCode(() -> assertThat(electricity.charge(0, 12.0)).isZero()).doesNotThrowAnyException();
    }

    @Test
    void chargeForceIsKTimesProductOverDistanceSquared() {
        assertThat(electricity.chargeForce(1e-6, 2e-6, 0.1)).isCloseTo(1.7975103572341597, offset(1e-12));
        assertThat(electricity.chargeForce(1e-6, -2e-6, 0.1)).isCloseTo(-1.7975103572341597, offset(1e-12));
    }

    @Test
    void chargeForcePushesApartForSameSignAndPullsTogetherForOpposite() {
        assertThat(electricity.chargeForce(1e-6, 2e-6, 0.1)).isPositive();
        assertThat(electricity.chargeForce(-1e-6, -2e-6, 0.1)).isPositive();
        assertThat(electricity.chargeForce(1e-6, -2e-6, 0.1)).isNegative();
        assertThat(electricity.chargeForce(-1e-6, 2e-6, 0.1)).isNegative();
    }

    @Test
    void extremesDoNotLosePrecisionInTheMiddle() {
        assertThat(electricity.sideBySide(1e-320, 1e-320)).isEqualTo(5e-321);
        assertThat(electricity.sideBySide(Double.MAX_VALUE, Double.MAX_VALUE)).isEqualTo(Double.MAX_VALUE / 2);
        near(1e198, () -> electricity.wireResistance(1e-8, 1e200, 1e-6));
        assertThat(electricity.wireHeat(1e200, 1e-200)).isEqualTo(1e200);
        assertThat(electricity.chargeForce(1e100, 2e100, 1e200)).isCloseTo(1.7975103572341597e-190, offset(1e-200));
        assertThat(electricity.chargeForce(1e-200, 1e-200, 1e-200)).isCloseTo(8987551786.170799, offset(1e-3));
    }

    @Test
    void answersNeverThrowForValidInput() {
        answers(21.0, () -> electricity.voltage(3.0, 7.0));
        answers(3.0, () -> electricity.current(21.0, 7.0));
        answers(7.0, () -> electricity.resistance(21.0, 3.0));
        answers(77.0, () -> electricity.power(11.0, 7.0));
        answers(36.0, () -> electricity.wireHeat(3.0, 4.0));
        answers(120.0, () -> electricity.warmResistance(100.0, 0.004, 50.0));
        answers(60.0, () -> electricity.inRow(10.0, 20.0, 30.0));
        answers(40.0, () -> electricity.sideBySide(60.0, 120.0));
        answers(1.2e-5, () -> electricity.charge(1e-6, 12.0));
        assertThat(electricity.chargeForce(1e-6, 2e-6, 0.1)).isCloseTo(1.7975103572341597, offset(1e-12));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void currentAndVoltageMustBeFinite(double bad) {
        refuses("current", () -> electricity.voltage(bad, 3.0));
        refuses("voltage", () -> electricity.current(bad, 3.0));
        refuses("voltage", () -> electricity.resistance(bad, 3.0));
        refuses("voltage", () -> electricity.power(bad, 3.0));
        refuses("current", () -> electricity.wireHeat(bad, 3.0));
        refuses("voltage", () -> electricity.charge(3.0, bad));
        refuses("first charge", () -> electricity.chargeForce(bad, 2e-6, 0.1));
        refuses("second charge", () -> electricity.chargeForce(1e-6, bad, 0.1));
    }

    @Test
    void negativeCurrentAndVoltageAreAllowed() {
        assertThat(electricity.voltage(-3.0, 7.0)).isEqualTo(-21.0);
        assertThat(electricity.current(-21.0, 7.0)).isEqualTo(-3.0);
        assertThat(electricity.resistance(-21.0, -3.0)).isEqualTo(7.0);
        assertThat(electricity.power(-11.0, 7.0)).isEqualTo(-77.0);
        assertThat(electricity.wireHeat(-3.0, 4.0)).isEqualTo(36.0);
        assertThat(electricity.charge(1e-6, -12.0)).isEqualTo(-1.2e-5);
        assertThat(electricity.chargeForce(-1e-6, 2e-6, 0.1)).isCloseTo(-1.7975103572341597, offset(1e-12));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void sizesMustBeZeroOrMore(double bad) {
        refuses("resistance", () -> electricity.voltage(3.0, bad));
        refuses("resistance", () -> electricity.current(3.0, bad));
        refuses("resistance", () -> electricity.wireHeat(3.0, bad));
        refuses("resistivity", () -> electricity.wireResistance(bad, 3.0, 1e-6));
        refuses("length", () -> electricity.wireResistance(1.7e-8, bad, 1e-6));
        refuses("resistance", () -> electricity.warmResistance(bad, 0.004, 50.0));
        refuses("capacitance", () -> electricity.charge(bad, 3.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.0})
    void areaAndDistanceMustBeAboveZero(double bad) {
        refuses("area", () -> electricity.wireResistance(1.7e-8, 3.0, bad));
        refuses("distance", () -> electricity.chargeForce(1e-6, 2e-6, bad));
    }

    @Test
    void currentRefusesZeroResistance() {
        assertThatThrownBy(() -> electricity.current(3.0, 0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
    }

    @Test
    void resistanceRefusesZeroCurrent() {
        assertThatThrownBy(() -> electricity.resistance(3.0, 0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("current ");
    }

    @Test
    void resistanceRefusesOppositeSigns() {
        assertThatThrownBy(() -> electricity.resistance(3.0, -1.0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
        assertThatThrownBy(() -> electricity.resistance(-3.0, 1.0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
    }

    @Test
    void resistanceZeroVoltageGivesPlainZero() {
        assertThat(electricity.resistance(0, 3.0)).isEqualTo(0);
        assertThat(electricity.resistance(0, -3.0)).isEqualTo(0);
    }

    @Test
    void warmResistanceRefusesNegativeResult() {
        assertThatThrownBy(() -> electricity.warmResistance(100.0, -0.03, 50.0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("warm resistance ");
    }

    @Test
    void inRowAndSideBySideRefuseNullOrEmpty() {
        assertThatThrownBy(() -> electricity.inRow((double[]) null))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
        assertThatThrownBy(() -> electricity.inRow())
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
        assertThatThrownBy(() -> electricity.sideBySide((double[]) null))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
        assertThatThrownBy(() -> electricity.sideBySide())
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void everyResistanceValueIsChecked(double bad) {
        refuses("resistance", () -> electricity.inRow(10.0, bad));
        refuses("resistance", () -> electricity.inRow(bad, 10.0));
        refuses("resistance", () -> electricity.sideBySide(10.0, bad));
        refuses("resistance", () -> electricity.sideBySide(bad, 10.0));
    }

    @Test
    void sideBySideWithZeroChecksAllValuesStill() {
        assertThatThrownBy(() -> electricity.sideBySide(0.0, -1.0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
        assertThatThrownBy(() -> electricity.sideBySide(-1.0, 0.0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
        assertThatThrownBy(() -> electricity.sideBySide(0.0, Double.NaN))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
        assertThatThrownBy(() -> electricity.sideBySide(Double.NaN, 0.0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("resistance ");
        assertThatCode(() -> assertThat(electricity.sideBySide(0.0, 100.0)).isZero())
                .doesNotThrowAnyException();
        assertThatCode(() -> assertThat(electricity.sideBySide(100.0, 0.0)).isZero())
                .doesNotThrowAnyException();
    }

    @Test
    void overflowingResultIsRefused() {
        double huge = Double.MAX_VALUE;
        refuses("voltage", () -> electricity.voltage(huge, 2.0));
        refuses("current", () -> electricity.current(huge, 1e-200));
        refuses("power", () -> electricity.power(huge, 2.0));
        refuses("resistance", () -> electricity.resistance(huge, 1e-200));
        refuses("wire heat", () -> electricity.wireHeat(huge, 2.0));
        refuses("wire resistance", () -> electricity.wireResistance(1e200, 1e200, 1e-6));
        refuses("warm resistance", () -> electricity.warmResistance(huge, 2.0, 2.0));
        refuses("in row", () -> electricity.inRow(huge, huge));
        refuses("charge", () -> electricity.charge(1e200, 1e200));
        refuses("charge force", () -> electricity.chargeForce(1e200, 1e200, 1e-100));
    }

    @Test
    void theChargeConstantAgreesWithNistsSecondNumber() {
        // NIST CODATA 2022 also prints 4 pi times the vacuum permittivity, as the atomic unit of permittivity.
        double expected = 1 / 1.11265005620e-10;
        assertThat(electricity.chargeForce(1, 1, 1)).isCloseTo(expected, offset(expected * 1e-9));
    }

    @Test
    void theChargesAreMultipliedNotSubtracted() {
        near(-3.37033191981405, () -> electricity.chargeForce(3e-6, -5e-6, 0.2));
        near(3.37033191981405, () -> electricity.chargeForce(-3e-6, -5e-6, 0.2));
    }

    @Test
    void anAnswerThatFitsIsNotLostOnTheWay() {
        near(8.98755178617080e209, () -> electricity.chargeForce(1e-300, 1e200, 1e-150));
        near(8.98755178617080e209, () -> electricity.chargeForce(1e200, 1e-300, 1e-150));
        near(8.98755178617080e-91, () -> electricity.chargeForce(1e-300, 1e300, 1e50));
        near(8.98755178617080e-91, () -> electricity.chargeForce(1e300, 1e-300, 1e50));
        near(1e200, () -> electricity.wireResistance(1e-200, 1e200, 1e-200));
        near(1e-200, () -> electricity.wireResistance(1e200, 1e-200, 1e200));
        near(1e200, () -> electricity.wireResistance(1e200, 1e200, 1e200));
        near(1e100, () -> electricity.warmResistance(1e-300, 1e200, 1e200));
        near(1e-40, () -> electricity.wireHeat(1e-170, 1e300));
    }

    @Test
    void valuesBelowZeroAreNotRefused() {
        answers(-3.0, () -> electricity.current(-21.0, 7.0));
        answers(-77.0, () -> electricity.power(-11.0, 7.0));
        near(80.0, () -> electricity.warmResistance(100.0, 0.004, -50.0));
    }

    @Test
    void sideBySideWorksForMoreThanTwo() {
        near(5.454545454545454, () -> electricity.sideBySide(10, 20, 30));
        near(5.454545454545454, () -> electricity.sideBySide(30, 10, 20));
    }

    @Test
    void zeroIsNeverMinusZero() {
        plainZero(() -> electricity.voltage(-3, 0));
        plainZero(() -> electricity.current(-0.0, 7));
        plainZero(() -> electricity.resistance(0, 3));
        plainZero(() -> electricity.resistance(0, -3));
        plainZero(() -> electricity.power(0, -3));
        plainZero(() -> electricity.wireHeat(-3, 0));
        plainZero(() -> electricity.wireHeat(3, -0.0));
        plainZero(() -> electricity.wireResistance(-0.0, 3, 2));
        plainZero(() -> electricity.wireResistance(2, 0, 3));
        plainZero(() -> electricity.warmResistance(100, -0.02, 50));
        plainZero(() -> electricity.warmResistance(0, -0.03, 50));
        plainZero(() -> electricity.warmResistance(0, 1e200, 1e200));
        plainZero(() -> electricity.inRow(-0.0));
        plainZero(() -> electricity.sideBySide(-0.0, 5));
        plainZero(() -> electricity.charge(0, -12));
        plainZero(() -> electricity.chargeForce(0, -2e-6, 0.1));
        plainZero(() -> electricity.chargeForce(-2e-6, 0, 0.1));
    }

    @Test
    void aResistanceBelowZeroIsRefusedEvenWhenItRoundsToZero() {
        refuses("resistance must be 0 or", () -> electricity.resistance(1e-300, -1e300));
        refuses("resistance must be 0 or", () -> electricity.resistance(-1e-300, 1e300));
        refuses("warm resistance must be 0 or", () -> electricity.warmResistance(Double.MIN_VALUE, -0.022, 50));
        refuses("warm resistance must be 0 or", () -> electricity.warmResistance(5, -1e200, 1e200));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void theOtherArgumentsMustBeFiniteToo(double bad) {
        refuses("current", () -> electricity.resistance(3, bad));
        refuses("current", () -> electricity.power(3, bad));
        refuses("coefficient", () -> electricity.warmResistance(5, bad, 50));
        refuses("warming", () -> electricity.warmResistance(5, 0.004, bad));
    }

    private static void near(double expected, DoubleSupplier call) {
        assertThatCode(() -> assertThat(call.getAsDouble()).isCloseTo(expected, offset(Math.abs(expected) * 1e-12)))
                .doesNotThrowAnyException();
    }

    private static void plainZero(DoubleSupplier call) {
        assertThatCode(() -> assertThat(Double.doubleToRawLongBits(call.getAsDouble()))
                        .isZero())
                .doesNotThrowAnyException();
    }

    private static void answers(double expected, DoubleSupplier call) {
        assertThatCode(() -> assertThat(call.getAsDouble()).isEqualTo(expected)).doesNotThrowAnyException();
    }

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " ");
    }
}
