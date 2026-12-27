package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MotionTest {

    private final Motion motion = Calculations.get().motion();

    @Test
    void steadyAccelerationGivesSignedDisplacement() {
        assertThat(motion.distance(-8, 3, 4)).isEqualTo(-6);
    }

    @Test
    void steadySlowingGivesStoppingDistance() {
        assertThat(motion.stoppingDistance(18, 3)).contains(54.0);
    }

    @Test
    void withoutSlowingItNeverStops() {
        assertThatNoException()
                .isThrownBy(() -> assertThat(motion.stoppingDistance(5, 0)).isEmpty());
    }

    @Test
    void atRestThereIsNoStoppingDistanceEvenWithoutSlowing() {
        assertThat(motion.stoppingDistance(0, 0)).contains(0.0);
    }

    @Test
    void stoppingDistanceValidatesBothInputsBeforeEarlyAnswers() {
        refuses("slowing", () -> motion.stoppingDistance(0, Double.NaN));
        refuses("speed", () -> motion.stoppingDistance(-1, 0));
    }

    @Test
    void throwPositionUsesTheHorizontalComponent() {
        assertThat(motion.throwPosition(10, Math.PI / 3, 3)).isCloseTo(15, within(1e-12));
        assertThat(motion.throwPosition(10, Math.PI / 2, 3)).isZero();
        assertThat(motion.throwPosition(10, 0, 3)).isEqualTo(30);
    }

    @Test
    void afterTheReturnToLaunchHeightTheThrowIsBelowIt() {
        assertThat(motion.throwHeight(12, Math.PI / 6, 4, 5)).isCloseTo(-16, within(1e-12));
    }

    @Test
    void withoutGravityHeightGrowsAtTheInitialVerticalSpeed() {
        assertThat(motion.throwHeight(12, Math.PI / 6, 4, 0)).isCloseTo(24, within(1e-12));
    }

    @Test
    void flightTimeEndsBackAtTheLaunchHeight() {
        assertThat(motion.flightTime(12, Math.PI / 6, 4))
                .hasValueSatisfying(value -> assertThat(value).isCloseTo(3, within(1e-12)));
    }

    @Test
    void greatestHeightUsesTheVerticalComponent() {
        assertThat(motion.greatestHeight(12, Math.PI / 6, 4))
                .hasValueSatisfying(value -> assertThat(value).isCloseTo(4.5, within(1e-12)));
    }

    @Test
    void flatGroundRangeUsesBothComponents() {
        assertThat(motion.range(10, Math.PI / 6, 2.5))
                .hasValueSatisfying(value -> assertThat(value).isCloseTo(34.6410161513775, within(1e-12)));
        assertThat(motion.range(10, Math.PI / 2, 2.5)).contains(0.0);
        assertThatNoException()
                .isThrownBy(() -> assertThat(motion.range(Double.MAX_VALUE, Math.PI / 2, 0.5))
                        .contains(0.0));
    }

    @Test
    void aLevelThrowIsAtLaunchHeightOnlyAtTheStart() {
        assertThat(motion.flightTime(10, 0, 4)).contains(0.0);
        assertThat(motion.range(10, 0, 4)).contains(0.0);
        assertThat(motion.greatestHeight(10, 0, 4)).contains(0.0);
        assertThat(motion.throwPosition(10, 0, 2)).isEqualTo(20);
        assertThat(motion.throwHeight(10, 0, 2, 4)).isEqualTo(-8);
    }

    @Test
    void withoutGravityThereIsNoReturnOrGreatestHeight() {
        assertThatNoException()
                .isThrownBy(
                        () -> assertThat(motion.flightTime(12, Math.PI / 6, 0)).isEmpty());
        assertThatNoException()
                .isThrownBy(() ->
                        assertThat(motion.greatestHeight(12, Math.PI / 6, 0)).isEmpty());
        assertThatNoException()
                .isThrownBy(() -> assertThat(motion.range(12, Math.PI / 6, 0)).isEmpty());
    }

    @Test
    void zeroLaunchSpeedIsAllowed() {
        assertThat(motion.flightTime(0, 1, 3)).contains(0.0);
        assertThat(motion.greatestHeight(0, 1, 3)).contains(0.0);
        assertThat(motion.range(0, 1, 3)).contains(0.0);
    }

    @Test
    void collinearSpeedsCanHaveEitherSign() {
        assertThat(motion.addSpeeds(-7, 3)).isEqualTo(-4);
        assertThat(motion.addSpeeds(0, -2)).isEqualTo(-2);
    }

    @Test
    void classicalSpeedAdditionRefusesLightSpeedAtEitherSign() {
        double light = Constants.LIGHT_SPEED;
        refusesLightSpeed("first speed", () -> motion.addSpeeds(-light, 1));
        refusesLightSpeed("second speed", () -> motion.addSpeeds(-1, light));
        refusesLightSpeed("second speed", () -> motion.addSpeeds(-1, light + 1));
        refusesLightSpeed("combined speed", () -> motion.addSpeeds(-light / 2, -light / 2));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY})
    void nonFiniteInputsAreNamed(double bad) {
        refuses("start speed", () -> motion.distance(bad, 2, 3));
        refuses("first speed", () -> motion.addSpeeds(bad, 1));
        refuses("second speed", () -> motion.addSpeeds(1, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY})
    void invalidSizesAreNamed(double bad) {
        refuses("time", () -> motion.distance(1, bad, 3));
        refuses("acceleration", () -> motion.distance(1, 2, bad));
        refuses("speed", () -> motion.stoppingDistance(bad, 3));
        refuses("slowing", () -> motion.stoppingDistance(1, bad));
        refuses("speed", () -> motion.throwPosition(bad, 1, 1));
        refuses("speed", () -> motion.throwHeight(bad, 1, 1, 1));
        refuses("speed", () -> motion.flightTime(bad, 1, 0));
        refuses("speed", () -> motion.greatestHeight(bad, 1, 0));
        refuses("speed", () -> motion.range(bad, 1, 0));
        refuses("time", () -> motion.throwPosition(1, 1, bad));
        refuses("time", () -> motion.throwHeight(1, 1, bad, 1));
        refuses("gravity", () -> motion.throwHeight(1, 1, 1, bad));
        refuses("gravity", () -> motion.flightTime(1, 1, bad));
        refuses("gravity", () -> motion.greatestHeight(1, 1, bad));
        refuses("gravity", () -> motion.range(1, 1, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, 1.58, Double.NaN, Double.POSITIVE_INFINITY})
    void throwAnglesOutsideTheClosedQuarterTurnAreRefused(double bad) {
        refuses("angle", () -> motion.throwPosition(1, bad, 1));
        refuses("angle", () -> motion.throwHeight(1, bad, 1, 1));
        refuses("angle", () -> motion.flightTime(1, bad, 0));
        refuses("angle", () -> motion.greatestHeight(1, bad, 0));
        refuses("angle", () -> motion.range(1, bad, 0));
    }

    @Test
    void overflowNamesTheResult() {
        double huge = Double.MAX_VALUE;
        refuses("distance", () -> motion.distance(huge, 2, 3));
        refuses("stopping distance", () -> motion.stoppingDistance(huge, 1));
        refuses("throw position", () -> motion.throwPosition(huge, 0, 2));
        refuses("throw height", () -> motion.throwHeight(huge, Math.PI / 2, 2, 1));
        refuses("flight time", () -> motion.flightTime(huge, Math.PI / 2, 1));
        refuses("greatest height", () -> motion.greatestHeight(huge, Math.PI / 2, 1));
        refuses("range", () -> motion.range(huge, Math.PI / 4, 1));
    }

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " ");
    }

    private static void refusesLightSpeed(String name, ThrowingCallable call) {
        assertThatThrownBy(call)
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith(name + " ")
                .hasMessageContaining("far below light speed");
    }
}
