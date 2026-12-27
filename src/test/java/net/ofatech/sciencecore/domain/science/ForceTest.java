package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.offset;
import static org.assertj.core.api.Assertions.within;

import java.util.function.DoubleSupplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ForceTest {

    private final Force force = Calculations.get().force();
    private final Energy energy = Calculations.get().energy();

    @Test
    void massTimesAccelerationGivesForce() {
        assertThat(force.fromAcceleration(3, 7)).isEqualTo(21);
    }

    @Test
    void momentumRetainsTheDirectionOfSpeed() {
        assertThat(force.momentum(3, -7)).isEqualTo(-21);
        assertThat(force.momentum(3, 0)).isZero();
    }

    @Test
    void impulseUsesAverageForceOverTheElapsedTime() {
        assertThat(force.impulse(17, 3)).isEqualTo(51);
    }

    @Test
    void steadySlowingGivesTheSameAverageForceByDistanceAndTime() {
        // 12 m/s down to rest over 3 s covers 18 m; the 7 kg body slows at 4 m/s2.
        assertThat(force.stoppingForceByDistance(7, 12, 18)).isEqualTo(28);
        assertThat(force.stoppingForceByTime(7, 12, 3)).isEqualTo(28);
    }

    @Test
    void zeroSpeedNeedsNoStoppingForce() {
        assertThat(force.stoppingForceByDistance(3, 0, 4)).isZero();
        assertThat(force.stoppingForceByTime(3, 0, 4)).isZero();
    }

    @Test
    void stickingConservesMomentumWithOpposingSpeeds() {
        double speed = force.stickingCollision(2, 8, 6, -4);
        assertThat(speed).isCloseTo(-1, within(1e-12));
        assertThat(force.momentum(8, speed)).isCloseTo(-8, within(1e-12));
        assertThat(force.momentum(2, 8) + force.momentum(6, -4)).isEqualTo(-8);
    }

    @Test
    void elasticCollisionConservesMomentumAndEnergy() {
        Force.CollisionSpeeds speeds = force.elasticCollision(2, 8, 6, -4);
        assertThat(speeds.first()).isCloseTo(-10, within(1e-12));
        assertThat(speeds.second()).isCloseTo(2, within(1e-12));
        assertThat(force.momentum(2, speeds.first()) + force.momentum(6, speeds.second()))
                .isCloseTo(-8, within(1e-12));
        assertThat(force.momentum(2, 8) + force.momentum(6, -4)).isEqualTo(-8);
        assertThat(energy.kinetic(2, Math.abs(speeds.first())) + energy.kinetic(6, Math.abs(speeds.second())))
                .isCloseTo(112, within(1e-12));
        assertThat(energy.kinetic(2, 8) + energy.kinetic(6, 4)).isEqualTo(112);
    }

    @Test
    void equalMassesSwapSpeedsInAnElasticCollision() {
        assertThat(force.elasticCollision(3, -9, 3, 0)).isEqualTo(new Force.CollisionSpeeds(0, -9));
    }

    @Test
    void staticFrictionIsTheLimitAndKineticFrictionIsTheSlidingForce() {
        assertThat(force.maximumStaticFriction(0.7, 50)).isEqualTo(35);
        assertThat(force.kineticFriction(0.3, 50)).isEqualTo(15);
    }

    @Test
    void slopeSplitsWeightIntoNormalAndDownhillComponents() {
        assertThat(force.slopeNormal(3, 8, Math.PI / 3)).isCloseTo(12, within(1e-12));
        assertThat(force.slopePull(3, 8, Math.PI / 6)).isCloseTo(12, within(1e-12));
        assertThat(force.slopeNormal(3, 8, 0)).isEqualTo(24);
        assertThat(force.slopePull(3, 8, 0)).isZero();
    }

    @Test
    void angledRopeUsesOnlyItsVerticalComponentToHoldWeight() {
        assertThat(force.ropeTension(17, Math.PI / 6)).isCloseTo(34, within(1e-12));
        assertThat(force.ropeTension(17, Math.PI / 2)).isEqualTo(17);
    }

    @Test
    void thrustIncludesTheSignedPressureDifference() {
        assertThat(force.rocketThrust(3, 8, 2, 20, 15)).isEqualTo(34);
        assertThat(force.rocketThrust(3, 8, 2, 15, 35)).isEqualTo(-16);
        assertThat(force.rocketThrust(3, 8, 2, 15, 15)).isEqualTo(24);
    }

    @Test
    void liftUsesTheCallerSuppliedCoefficientAndArea() {
        assertThat(force.lift(0.8, 1.25, 12, 5)).isEqualTo(360);
    }

    @Test
    void aLeverBalancesMomentsAndPulleySharesTheLoad() {
        assertThat(force.lever(55, 4, 2.5)).isEqualTo(88);
        assertThat(force.pulley(165, 3)).isEqualTo(55);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
    void invalidMassesAndStoppingDivisorsAreNamed(double bad) {
        refuses("mass", () -> force.fromAcceleration(bad, 2));
        refuses("mass", () -> force.momentum(bad, 2));
        refuses("mass", () -> force.stoppingForceByDistance(bad, 2, 3));
        refuses("mass", () -> force.stoppingForceByTime(bad, 2, 3));
        refuses("mass", () -> force.slopeNormal(bad, 2, 1));
        refuses("mass", () -> force.slopePull(bad, 2, 1));
        refuses("first mass", () -> force.stickingCollision(bad, 2, 3, 4));
        refuses("second mass", () -> force.stickingCollision(1, 2, bad, 4));
        refuses("first mass", () -> force.elasticCollision(bad, 2, 3, 4));
        refuses("second mass", () -> force.elasticCollision(1, 2, bad, 4));
        refuses("distance", () -> force.stoppingForceByDistance(2, 0, bad));
        refuses("time", () -> force.stoppingForceByTime(2, 0, bad));
        refuses("effort arm", () -> force.lever(2, bad, 3));
        refuses("load arm", () -> force.lever(2, 3, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY})
    void nonFiniteSignedSpeedsAreNamed(double bad) {
        refuses("speed", () -> force.momentum(2, bad));
        refuses("first speed", () -> force.stickingCollision(1, bad, 3, 4));
        refuses("second speed", () -> force.stickingCollision(1, 2, 3, bad));
        refuses("first speed", () -> force.elasticCollision(1, bad, 3, 4));
        refuses("second speed", () -> force.elasticCollision(1, 2, 3, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY})
    void invalidSizesAreNamed(double bad) {
        refuses("acceleration", () -> force.fromAcceleration(1, bad));
        refuses("force", () -> force.impulse(bad, 1));
        refuses("time", () -> force.impulse(1, bad));
        refuses("speed", () -> force.stoppingForceByDistance(1, bad, 1));
        refuses("speed", () -> force.stoppingForceByTime(1, bad, 1));
        refuses("coefficient", () -> force.maximumStaticFriction(bad, 1));
        refuses("normal force", () -> force.maximumStaticFriction(1, bad));
        refuses("coefficient", () -> force.kineticFriction(bad, 1));
        refuses("normal force", () -> force.kineticFriction(1, bad));
        refuses("gravity", () -> force.slopeNormal(1, bad, 1));
        refuses("gravity", () -> force.slopePull(1, bad, 1));
        refuses("weight", () -> force.ropeTension(bad, 1));
        refuses("flow", () -> force.rocketThrust(bad, 1, 1, 1, 1));
        refuses("exhaust speed", () -> force.rocketThrust(1, bad, 1, 1, 1));
        refuses("exit area", () -> force.rocketThrust(1, 1, bad, 1, 1));
        refuses("exit pressure", () -> force.rocketThrust(1, 1, 1, bad, 1));
        refuses("outside pressure", () -> force.rocketThrust(1, 1, 1, 1, bad));
        refuses("lift number", () -> force.lift(bad, 1, 1, 1));
        refuses("density", () -> force.lift(1, bad, 1, 1));
        refuses("speed", () -> force.lift(1, 1, bad, 1));
        refuses("area", () -> force.lift(1, 1, 1, bad));
        refuses("effort", () -> force.lever(bad, 1, 1));
        refuses("load", () -> force.pulley(bad, 1));
    }

    @Test
    void aPulleyNeedsAtLeastOneSupportingRope() {
        refuses("supporting ropes", () -> force.pulley(1, 0));
        refuses("supporting ropes", () -> force.pulley(1, -1));
    }

    @Test
    void slopeAndRopeHaveDifferentAngleBounds() {
        refuses("angle", () -> force.slopeNormal(1, 2, Math.PI / 2));
        refuses("angle", () -> force.slopePull(1, 2, Math.PI / 2));
        refuses("angle", () -> force.ropeTension(1, 0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, 2, Double.NaN, Double.POSITIVE_INFINITY})
    void invalidAnglesAreNamed(double bad) {
        refuses("angle", () -> force.slopeNormal(1, 2, bad));
        refuses("angle", () -> force.slopePull(1, 2, bad));
        refuses("angle", () -> force.ropeTension(1, bad));
    }

    @Test
    void overflowNamesTheResult() {
        double huge = Double.MAX_VALUE;
        refuses("force", () -> force.fromAcceleration(huge, 3));
        refuses("momentum", () -> force.momentum(huge, -3));
        refuses("impulse", () -> force.impulse(huge, 3));
        refuses("stopping force", () -> force.stoppingForceByDistance(huge, 4, 1));
        refuses("stopping force", () -> force.stoppingForceByTime(huge, 4, 1));
        refuses("combined mass", () -> force.stickingCollision(huge, 0, huge, 0));
        refuses("combined mass", () -> force.elasticCollision(huge, 0, huge, 0));
        refuses("sticking collision speed", () -> force.stickingCollision(huge, 2, 1, 3));
        refuses("first collision speed", () -> force.elasticCollision(1, huge, 3, -huge));
        refuses("second collision speed", () -> force.elasticCollision(3, huge, 1, -huge));
        refuses("maximum static friction", () -> force.maximumStaticFriction(3, huge));
        refuses("kinetic friction", () -> force.kineticFriction(3, huge));
        refuses("slope normal", () -> force.slopeNormal(huge, 3, 0));
        refuses("slope pull", () -> force.slopePull(huge, 3, 1));
        refuses("rope tension", () -> force.ropeTension(huge, 0.1));
        refuses("rocket thrust", () -> force.rocketThrust(huge, 2, 3, 4, 5));
        refuses("lift", () -> force.lift(1, 1, huge, 1));
        refuses("lever load", () -> force.lever(huge, 3, 1));
    }

    @Test
    void springForceIsStiffnessTimesStretch() {
        assertThat(force.spring(250, 0.12)).isCloseTo(30, within(1e-13));
        assertThatCode(() -> assertThat(force.spring(250, 0)).isZero()).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void badSpringInputIsNamed(double bad) {
        refuses("stiffness must", () -> force.spring(bad, 0.12));
        refuses("stretch must", () -> force.spring(250, bad));
    }

    @Test
    void springNeedsStiffnessAndAnAnswerThatFits() {
        refuses("stiffness must", () -> force.spring(0, 0.12));
        refuses("spring force must", () -> force.spring(1e200, 1e200));
    }

    @Test
    void pressureSpreadsForceOverTheArea() {
        assertThatCode(() -> assertThat(force.pressure(135, 0.75)).isEqualTo(180))
                .doesNotThrowAnyException();
    }

    @Test
    void zeroForceGivesPlainZeroPressure() {
        for (double zero : new double[] {0.0, -0.0}) {
            assertThatCode(() -> assertThat(Double.doubleToRawLongBits(force.pressure(zero, 0.75)))
                            .isZero())
                    .doesNotThrowAnyException();
        }
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void pressureNamesEachInvalidInput(double bad) {
        refuses("force", () -> force.pressure(bad, 0.75));
        refuses("area", () -> force.pressure(135, bad));
    }

    @Test
    void pressureNeedsPositiveAreaAndAnAnswerThatFits() {
        refuses("area", () -> force.pressure(0, 0));
        refuses("area", () -> force.pressure(135, -0.0));
        refuses("pressure", () -> force.pressure(Double.MAX_VALUE, 0.5));
    }

    @Test
    void rollingFrictionIsCoefficientTimesNormalForce() {
        near(13.34, () -> force.rollingFriction(0.02, 667));
        plainZero(() -> force.rollingFriction(0, 667));
        plainZero(() -> force.rollingFriction(-0.0, 667));
        plainZero(() -> force.rollingFriction(0.02, -0.0));
        refuses("coefficient must", () -> force.rollingFriction(-0.02, 667));
        refuses("normal force must", () -> force.rollingFriction(0.02, -667));
        refuses("rolling friction must", () -> force.rollingFriction(1e200, 1e200));
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            refuses("coefficient must", () -> force.rollingFriction(bad, 667));
            refuses("normal force must", () -> force.rollingFriction(0.02, bad));
        }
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

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " ");
    }
}
