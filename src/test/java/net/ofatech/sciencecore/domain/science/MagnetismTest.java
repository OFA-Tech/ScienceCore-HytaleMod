package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.function.DoubleSupplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Hand-worked expected values, never recomputed with the same formula. */
class MagnetismTest {

    private final Magnetism magnetism = Calculations.get().magnetism();

    @Test
    void fieldFromFluxIsFluxOverArea() {
        answers(0.2, () -> magnetism.fieldFromFlux(0.002, 0.01));
        answers(-0.2, () -> magnetism.fieldFromFlux(-0.002, 0.01));
        answers(0.25, () -> magnetism.fieldFromFlux(0.005, 0.02));
        plainZero(() -> magnetism.fieldFromFlux(0, 0.01));
        plainZero(() -> magnetism.fieldFromFlux(-0.0, 0.01));
    }

    @Test
    void reversedFluxReversesTheFieldSameSize() {
        assertThat(magnetism.fieldFromFlux(0.002, 0.01)).isEqualTo(0.2);
        assertThat(magnetism.fieldFromFlux(-0.002, 0.01)).isEqualTo(-0.2);
    }

    @Test
    void swappedFluxAndAreaGiveADifferentResult() {
        assertThat(magnetism.fieldFromFlux(0.005, 0.02)).isEqualTo(0.25);
        assertThat(magnetism.fieldFromFlux(0.02, 0.005)).isEqualTo(4.0);
    }

    @Test
    void coilStrengthIsTurnsTimesCurrentOverLength() {
        answers(2000, () -> magnetism.coilStrength(500, 2, 0.5));
        answers(-2000, () -> magnetism.coilStrength(500, -2, 0.5));
        plainZero(() -> magnetism.coilStrength(500, 0, 0.5));
        plainZero(() -> magnetism.coilStrength(500, -0.0, 0.5));
    }

    @Test
    void reversedCurrentReversesTheFieldStrengthSameSize() {
        assertThat(magnetism.coilStrength(500, 2, 0.5)).isEqualTo(2000.0);
        assertThat(magnetism.coilStrength(500, -2, 0.5)).isEqualTo(-2000.0);
    }

    @Test
    void swappedTurnsAndLengthGiveADifferentResult() {
        assertThat(magnetism.coilStrength(500, 2, 0.5)).isEqualTo(2000.0);
        assertThat(magnetism.coilStrength(0.5, 2, 500)).isEqualTo(0.002);
    }

    @Test
    void coilFieldIsPermeabilityTimesTheEmptyCoilStrength() {
        answers(0.00251327412254, () -> magnetism.coilField(Constants.VACUUM_PERMEABILITY, 500, 2, 0.5));
        answers(-0.00251327412254, () -> magnetism.coilField(Constants.VACUUM_PERMEABILITY, 500, -2, 0.5));
        plainZero(() -> magnetism.coilField(Constants.VACUUM_PERMEABILITY, 500, 0, 0.5));
        plainZero(() -> magnetism.coilField(Constants.VACUUM_PERMEABILITY, 500, -0.0, 0.5));
    }

    @Test
    void reversedCurrentReversesTheCoilFieldSameSize() {
        assertThat(magnetism.coilField(Constants.VACUUM_PERMEABILITY, 500, 2, 0.5))
                .isEqualTo(0.00251327412254);
        assertThat(magnetism.coilField(Constants.VACUUM_PERMEABILITY, 500, -2, 0.5))
                .isEqualTo(-0.00251327412254);
    }

    @Test
    void voltageFromFluxIsMinusTurnsTimesChangeOverTime() {
        answers(-10, () -> magnetism.voltageFromFlux(50, 0.06, 0.3));
        answers(10, () -> magnetism.voltageFromFlux(50, -0.06, 0.3));
        plainZero(() -> magnetism.voltageFromFlux(50, 0, 0.3));
        plainZero(() -> magnetism.voltageFromFlux(50, -0.0, 0.3));
    }

    @Test
    void positiveFluxChangeGivesNegativeVoltage() {
        assertThat(magnetism.voltageFromFlux(50, 0.06, 0.3)).isEqualTo(-10.0);
        assertThat(magnetism.voltageFromFlux(50, -0.06, 0.3)).isEqualTo(10.0);
    }

    @Test
    void voltageFromCurrentIsMinusInductanceTimesChangeOverTime() {
        answers(-0.4, () -> magnetism.voltageFromCurrent(0.1, 2, 0.5));
        answers(0.4, () -> magnetism.voltageFromCurrent(0.1, -2, 0.5));
        plainZero(() -> magnetism.voltageFromCurrent(0, 2, 0.5));
        plainZero(() -> magnetism.voltageFromCurrent(0.1, 0, 0.5));
        plainZero(() -> magnetism.voltageFromCurrent(-0.0, 2, 0.5));
    }

    @Test
    void positiveCurrentChangeGivesNegativeVoltage() {
        assertThat(magnetism.voltageFromCurrent(0.1, 2, 0.5)).isEqualTo(-0.4);
        assertThat(magnetism.voltageFromCurrent(0.1, -2, 0.5)).isEqualTo(0.4);
    }

    @Test
    void extremeFactorsWhoseAnswerFitsGiveTheAnswer() {
        answers(1e200, () -> magnetism.coilField(1e200, 1e200, 1, 1e200));
        answers(1e-200, () -> magnetism.coilField(1e-200, 1e-200, 1, 1e-200));
        answers(1, () -> magnetism.fieldFromFlux(1e200, 1e200));
        answers(1, () -> magnetism.fieldFromFlux(1e-200, 1e-200));
    }

    @ParameterizedTest
    @ValueSource(doubles = {1e200, 1e-200})
    void noMiddleStepOverflowsOrIsLost(double x) {
        answers(x, () -> magnetism.coilStrength(x, x, x));
        answers(-x, () -> magnetism.coilStrength(x, -x, x));
        answers(-x, () -> magnetism.voltageFromFlux(x, x, x));
        answers(x, () -> magnetism.voltageFromFlux(x, -x, x));
        answers(-x, () -> magnetism.voltageFromCurrent(x, x, x));
        answers(x, () -> magnetism.voltageFromCurrent(x, -x, x));
        answers(x, () -> magnetism.coilStrength(x, 1 / x, 1 / x));
        answers(x, () -> magnetism.coilStrength(1 / x, x, 1 / x));
        answers(-x, () -> magnetism.voltageFromFlux(x, 1 / x, 1 / x));
        answers(-x, () -> magnetism.voltageFromFlux(1 / x, x, 1 / x));
        answers(-x, () -> magnetism.voltageFromCurrent(x, 1 / x, 1 / x));
        answers(-x, () -> magnetism.voltageFromCurrent(1 / x, x, 1 / x));
        answers(1, () -> magnetism.coilField(x, x, 1 / x, x));
        answers(1, () -> magnetism.coilField(x, 1 / x, x, x));
        answers(1, () -> magnetism.coilField(1 / x, x, x, x));
        answers(-1, () -> magnetism.coilField(1 / x, x, -x, x));
    }

    @Test
    void resultTooLargeIsRefusedWithTheResultName() {
        refuses("field", () -> magnetism.fieldFromFlux(1e200, 1e-200));
        refuses("field", () -> magnetism.fieldFromFlux(-1e200, 1e-200));
        refuses("field strength", () -> magnetism.coilStrength(1e200, 1e200, 1e-200));
        refuses("field", () -> magnetism.coilField(1e200, 1e200, 1e200, 1));
        refuses("voltage", () -> magnetism.voltageFromFlux(1e200, 1e200, 1));
        refuses("voltage", () -> magnetism.voltageFromCurrent(1e200, 1e200, 1));
        refuses("field strength", () -> magnetism.coilStrength(1e200, -1e200, 1));
        refuses("field", () -> magnetism.coilField(1e200, 1e200, -1e200, 1));
        refuses("voltage", () -> magnetism.voltageFromFlux(1e200, -1e200, 1));
        refuses("voltage", () -> magnetism.voltageFromCurrent(1e200, -1e200, 1));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void fluxMayBeNegativeButMustBeFinite(double bad) {
        refuses("flux", () -> magnetism.fieldFromFlux(bad, 0.01));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, 0.0, -0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void areaMustBeAboveZero(double bad) {
        refuses("area", () -> magnetism.fieldFromFlux(0.002, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, 0.0, -0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void turnsMustBeAboveZero(double bad) {
        refuses("turns", () -> magnetism.coilStrength(bad, 2, 0.5));
        refuses("turns", () -> magnetism.coilField(Constants.VACUUM_PERMEABILITY, bad, 2, 0.5));
        refuses("turns", () -> magnetism.voltageFromFlux(bad, 0.06, 0.3));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void currentMayBeNegativeButMustBeFinite(double bad) {
        refuses("current", () -> magnetism.coilStrength(500, bad, 0.5));
        refuses("current", () -> magnetism.coilField(Constants.VACUUM_PERMEABILITY, 500, bad, 0.5));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, 0.0, -0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void lengthAndTimeMustBeAboveZero(double bad) {
        refuses("length", () -> magnetism.coilStrength(500, 2, bad));
        refuses("length", () -> magnetism.coilField(Constants.VACUUM_PERMEABILITY, 500, 2, bad));
        refuses("time", () -> magnetism.voltageFromFlux(50, 0.06, bad));
        refuses("time", () -> magnetism.voltageFromCurrent(0.1, 2, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, 0.0, -0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void permeabilityMustBeAboveZero(double bad) {
        refuses("permeability", () -> magnetism.coilField(bad, 500, 2, 0.5));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void fluxChangeMayBeNegativeButMustBeFinite(double bad) {
        refuses("flux change", () -> magnetism.voltageFromFlux(50, bad, 0.3));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void inductanceIsZeroOrMore(double bad) {
        refuses("inductance", () -> magnetism.voltageFromCurrent(bad, 2, 0.5));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void currentChangeMayBeNegativeButMustBeFinite(double bad) {
        refuses("current change", () -> magnetism.voltageFromCurrent(0.1, bad, 0.5));
    }

    @Test
    void aZeroCurrentOrChangeStillRefusesTheSizesByName() {
        refuses("turns", () -> magnetism.coilStrength(-0.0, 0, 0.5));
        refuses("length", () -> magnetism.coilStrength(500, 0, -0.0));
        refuses("turns", () -> magnetism.coilField(Constants.VACUUM_PERMEABILITY, -0.0, 0, 0.5));
        refuses("permeability", () -> magnetism.coilField(-0.0, 500, 0, 0.5));
        refuses("length", () -> magnetism.coilField(Constants.VACUUM_PERMEABILITY, 500, 0, -0.0));
        refuses("turns", () -> magnetism.voltageFromFlux(-0.0, 0, 0.3));
        refuses("time", () -> magnetism.voltageFromFlux(50, 0, -0.0));
        plainZero(() -> magnetism.voltageFromCurrent(-0.0, 0, 0.5));
        refuses("time", () -> magnetism.voltageFromCurrent(0, 0, -0.0));
    }

    /** 10 A at 0.1 m in empty space is 0.00002 T; the constant differs from 4 pi 1e-7 only in the tenth digit. */
    @Test
    void wireFieldIsPermeabilityTimesCurrentOverTwoPiDistance() {
        assertThat(magnetism.wireField(Constants.VACUUM_PERMEABILITY, 10, 0.1)).isCloseTo(2e-5, within(1e-13));
        answers(-6 / (2 * Math.PI * 4), () -> magnetism.wireField(2, -3, 4));
        plainZero(() -> magnetism.wireField(2, 0, 4));
        plainZero(() -> magnetism.wireField(2, -0.0, 4));
        double part = 1 / (2 * Math.PI);
        answers(2e100 * part, () -> magnetism.wireField(1e200, 2e200, 1e300));
        answers(2e100 * part, () -> magnetism.wireField(1e200, 2e-300, 1e-200));
        answers(2e100 * part, () -> magnetism.wireField(1e-300, 2e200, 1e-200));
        answers(2e-100 * part, () -> magnetism.wireField(1e-200, 2e-200, 1e-300));
        answers(2 * part, () -> magnetism.wireField(1e-300, 2e307, 1e7));
        answers(1e-308 * part, () -> magnetism.wireField(1, 1, 1e308));
        refuses("field", () -> magnetism.wireField(1e200, 1e200, 2));
        for (double bad : new double[] {0, -2, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            refuses("permeability", () -> magnetism.wireField(bad, 3, 4));
            refuses("distance", () -> magnetism.wireField(2, 3, bad));
        }
    }

    @Test
    void wireForceIsFieldTimesCurrentTimesLength() {
        answers(15, () -> magnetism.wireForce(0.5, 10, 3));
        answers(-15, () -> magnetism.wireForce(-0.5, 10, 3));
        answers(-15, () -> magnetism.wireForce(0.5, -10, 3));
        answers(15, () -> magnetism.wireForce(-0.5, -10, 3));
        plainZero(() -> magnetism.wireForce(-0.5, 10, 0));
        plainZero(() -> magnetism.wireForce(-0.5, 0, 3));
        plainZero(() -> magnetism.wireForce(-0.0, 10, 3));
        refuses("length", () -> magnetism.wireForce(0.5, 10, -3));
        answers(2e100, () -> magnetism.wireForce(1e200, 2e200, 1e-300));
        answers(2e100, () -> magnetism.wireForce(1e-300, 2e200, 1e200));
        answers(2e-100, () -> magnetism.wireForce(1e-200, 2e-200, 1e300));
        answers(2e100, () -> magnetism.wireForce(1e200, 2e-300, 1e200));
        refuses("wire force", () -> magnetism.wireForce(1e200, 1e200, 2));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void wireInputsMustBeFinite(double bad) {
        refuses("current", () -> magnetism.wireField(2, bad, 4));
        refuses("field", () -> magnetism.wireForce(bad, 10, 3));
        refuses("current", () -> magnetism.wireForce(0.5, bad, 3));
        refuses("length", () -> magnetism.wireForce(0.5, 10, bad));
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

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " must");
    }
}
