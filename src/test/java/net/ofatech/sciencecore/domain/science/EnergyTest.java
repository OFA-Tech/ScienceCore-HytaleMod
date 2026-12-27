package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EnergyTest {

    private final Energy energy = Calculations.get().energy();

    @Test
    void kineticEnergyIsZeroAtRestAndGrowsWithSpeedSquared() {
        assertThat(energy.kinetic(3, 8)).isEqualTo(96);
        assertThat(energy.kinetic(3, 0)).isZero();
    }

    @Test
    void heightEnergyUsesSteadyGravity() {
        assertThat(energy.height(3, 4, 7)).isEqualTo(84);
    }

    @Test
    void workIsAlongTheForce() {
        assertThat(energy.work(13, 8)).isEqualTo(104);
    }

    @Test
    void powerIsAverageOverTheElapsedTime() {
        assertThat(energy.power(104, 8)).isEqualTo(13);
    }

    @Test
    void kineticEnergyRefusesLightSpeedAndAbove() {
        assertThatThrownBy(() -> energy.kinetic(2, Constants.LIGHT_SPEED))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("speed ")
                .hasMessageContaining("far below light speed");
        refuses("speed", () -> energy.kinetic(2, Constants.LIGHT_SPEED + 1));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
    void nonPositiveOrNonFiniteDivisorsAndMassAreNamed(double bad) {
        refuses("mass", () -> energy.kinetic(bad, 5));
        refuses("mass", () -> energy.height(bad, 5, 3));
        refuses("time", () -> energy.power(9, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY})
    void invalidSizesAreNamed(double bad) {
        refuses("speed", () -> energy.kinetic(2, bad));
        refuses("gravity", () -> energy.height(2, bad, 3));
        refuses("height", () -> energy.height(2, 5, bad));
        refuses("force", () -> energy.work(bad, 5));
        refuses("distance", () -> energy.work(2, bad));
        refuses("work", () -> energy.power(bad, 5));
    }

    @Test
    void overflowNamesTheResult() {
        double huge = Double.MAX_VALUE;
        refuses("kinetic energy", () -> energy.kinetic(huge, 4));
        refuses("height energy", () -> energy.height(huge, 2, 3));
        refuses("work", () -> energy.work(huge, 2));
        refuses("power", () -> energy.power(huge, 0.25));
    }

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " ");
    }
}
