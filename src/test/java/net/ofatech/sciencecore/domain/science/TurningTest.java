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

class TurningTest {

    private final Turning turning = Calculations.get().turning();

    @Test
    void rimSpeedIsTurningSpeedTimesRadius() {
        assertThat(turning.rimSpeed(2 * Math.PI, 2)).isEqualTo(4 * Math.PI);
        assertThat(turning.rimSpeed(0, 2)).isZero();
        assertThat(turning.rimSpeed(2, 3)).isEqualTo(6);
    }

    @Test
    void centripetalAccelerationFromSpeedSquaredOverRadius() {
        assertThat(turning.centripetalAcceleration(6, 3)).isEqualTo(12);
        assertThat(turning.centripetalAcceleration(0, 3)).isZero();
    }

    @Test
    void centripetalAccelerationFromTurningMatchesRimSpeed() {
        double turningSpeed = 0.5;
        double radius = 8;
        double rim = turning.rimSpeed(turningSpeed, radius);
        assertThat(turning.centripetalAccelerationFromTurning(turningSpeed, radius))
                .isEqualTo(turning.centripetalAcceleration(rim, radius))
                .isEqualTo(2);
        assertThat(turning.centripetalAccelerationFromTurning(0, 8)).isZero();
    }

    @Test
    void centripetalForceIsMassTimesAccelerationAndSameFromTurning() {
        double mass = 4;
        double speed = 6;
        double radius = 3;
        double turningSpeed = 2;
        assertThat(turning.centripetalForce(mass, speed, radius)).isEqualTo(48);
        assertThat(turning.centripetalForceFromTurning(mass, turningSpeed, radius))
                .isEqualTo(48);
        assertThat(turning.centripetalForce(mass, 0, radius)).isZero();
        assertThat(turning.centripetalForceFromTurning(mass, 0, radius)).isZero();
    }

    @Test
    void coriolisForceForMovementAtRightAnglesToTheAxis() {
        assertThat(turning.coriolisForce(10, 0.5, 3)).isEqualTo(30);
        assertThat(turning.coriolisForce(10, 0, 3)).isZero();
        assertThat(turning.coriolisForce(10, 0.5, 0)).isZero();
    }

    @Test
    void spinForGravityReturnsWantedGravityAndHandWorkedRates() {
        assertThat(turning.spinForGravity(8, 2)).isEqualTo(2);
        assertThat(turning.spinForGravity(0, 5)).isZero();
        assertThat(turning.spinForGravity(10, 5)).isCloseTo(Math.sqrt(2), offset(1e-12));
        double spin = turning.spinForGravity(9.8, 10);
        assertThat(turning.centripetalAccelerationFromTurning(spin, 10)).isCloseTo(9.8, offset(1e-12));
    }

    @Test
    void torqueIsForceTimesArmAndZeroAtZeroArm() {
        assertThat(turning.torque(10, 2)).isEqualTo(20);
        assertThat(turning.torque(10, 0)).isZero();
    }

    @Test
    void turningEnergyIsHalfInertiaTimesTurningSpeedSquared() {
        assertThat(turning.turningEnergy(2, 10)).isEqualTo(100);
        assertThat(turning.turningEnergy(2, 0)).isZero();
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
    void nonPositiveOrNonFiniteSizesAreNamed(double bad) {
        refuses("radius", () -> turning.rimSpeed(1, bad));
        refuses("radius", () -> turning.centripetalAcceleration(2, bad));
        refuses("radius", () -> turning.centripetalAccelerationFromTurning(2, bad));
        refuses("radius", () -> turning.centripetalForce(2, 3, bad));
        refuses("radius", () -> turning.centripetalForceFromTurning(2, 3, bad));
        refuses("radius", () -> turning.spinForGravity(2, bad));
        refuses("mass", () -> turning.centripetalForce(bad, 2, 3));
        refuses("mass", () -> turning.centripetalForceFromTurning(bad, 2, 3));
        refuses("mass", () -> turning.coriolisForce(bad, 2, 3));
        refuses("inertia", () -> turning.turningEnergy(bad, 2));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY})
    void negativeOrNonFiniteSizesAreNamed(double bad) {
        refuses("turning speed", () -> turning.rimSpeed(bad, 2));
        refuses("speed", () -> turning.centripetalAcceleration(bad, 2));
        refuses("turning speed", () -> turning.centripetalAccelerationFromTurning(bad, 2));
        refuses("speed", () -> turning.centripetalForce(2, bad, 3));
        refuses("turning speed", () -> turning.centripetalForceFromTurning(2, bad, 3));
        refuses("turning speed", () -> turning.coriolisForce(2, bad, 3));
        refuses("speed", () -> turning.coriolisForce(2, 3, bad));
        refuses("gravity", () -> turning.spinForGravity(bad, 2));
        refuses("force", () -> turning.torque(bad, 2));
        refuses("arm", () -> turning.torque(2, bad));
        refuses("turning speed", () -> turning.turningEnergy(2, bad));
    }

    @Test
    void overflowNamesTheResult() {
        double huge = Double.MAX_VALUE;
        refuses("rim speed", () -> turning.rimSpeed(huge, 2));
        refuses("centripetal acceleration", () -> turning.centripetalAcceleration(huge, 0.5));
        refuses("centripetal acceleration", () -> turning.centripetalAccelerationFromTurning(huge, 2));
        refuses("centripetal force", () -> turning.centripetalForce(2, huge, 0.5));
        refuses("centripetal force", () -> turning.centripetalForceFromTurning(2, huge, 2));
        refuses("coriolis force", () -> turning.coriolisForce(huge, 2, 3));
        refuses("spin for gravity", () -> turning.spinForGravity(huge, 1e-300));
        refuses("torque", () -> turning.torque(huge, 2));
        refuses("turning energy", () -> turning.turningEnergy(2, huge));
    }

    @Test
    void zeroIsAllowedWhereNothingMovesOrPulls() {
        answers(0, () -> turning.rimSpeed(0, 2));
        answers(0, () -> turning.centripetalAcceleration(0, 3));
        answers(0, () -> turning.centripetalAccelerationFromTurning(0, 8));
        answers(0, () -> turning.centripetalForce(4, 0, 3));
        answers(0, () -> turning.centripetalForceFromTurning(4, 0, 3));
        answers(0, () -> turning.coriolisForce(10, 0, 3));
        answers(0, () -> turning.coriolisForce(10, 0.5, 0));
        answers(0, () -> turning.spinForGravity(0, 5));
        answers(0, () -> turning.torque(0, 2));
        answers(0, () -> turning.torque(10, 0));
        answers(0, () -> turning.turningEnergy(2, 0));
    }

    @Test
    void ordinaryAnswerDoesNotOverflowMiddleArithmetic() {
        answers(1e200, () -> turning.centripetalAcceleration(1e200, 1e200));
        answers(2e200, () -> turning.centripetalForce(2, 1e200, 1e200));
        answers(1, () -> turning.spinForGravity(1e-200, 1e-200));
    }

    private static void answers(double expected, DoubleSupplier call) {
        assertThatCode(() -> assertThat(call.getAsDouble()).isEqualTo(expected)).doesNotThrowAnyException();
    }

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " ");
    }
}
