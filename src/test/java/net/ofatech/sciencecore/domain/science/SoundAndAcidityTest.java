package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.offset;
import static org.assertj.core.api.Assertions.within;

import java.util.Arrays;
import java.util.function.DoubleSupplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

class SoundAndAcidityTest {

    private final Sound sound = new Sound();
    private final Acidity acidity = new Acidity();

    @Test
    void soundLevelAndPressure() {
        assertThat(sound.pressure(0)).isEqualTo(20e-6);
        assertThat(sound.pressure(100)).isCloseTo(2, within(1e-12));
        assertThat(sound.pressure(94)).isCloseTo(1.0024, within(0.0001));
        assertThat(sound.pressure(20)).isCloseTo(sound.pressure(0) * 10, within(1e-12));
        assertThat(sound.pressure(-20)).isCloseTo(2e-6, within(1e-15));
        assertThat(sound.level(20e-6)).isEqualTo(0);
        assertThat(sound.level(2)).isCloseTo(100, within(1e-9));
        assertThat(sound.level(sound.pressure(94))).isCloseTo(94, within(1e-6));
    }

    @Test
    void soundRefused() {
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> sound.pressure(bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("level ");
            assertThatThrownBy(() -> sound.level(bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("pressure ");
        }
        assertThatThrownBy(() -> sound.level(0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("pressure ");
        assertThatThrownBy(() -> sound.level(-1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("pressure ");
        assertThatThrownBy(() -> sound.level(Double.MAX_VALUE)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> sound.pressure(1e6)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> sound.pressure(-1e6)).isInstanceOf(DomainException.class);
    }

    @Test
    void sumOfTwoEqualLevels() {
        double add = 10 * Math.log10(2);
        assertThat(sound.sum(10, 10)).isCloseTo(10 + add, within(1e-9));
        assertThat(sound.sum(100, 100)).isCloseTo(100 + add, within(1e-9));
        assertThat(sound.sum(-10, -10)).isCloseTo(-10 + add, within(1e-9));
    }

    @Test
    void sumOfTenEqualLevels() {
        double[] levels = new double[10];
        Arrays.fill(levels, 50);
        assertThat(sound.sum(levels)).isCloseTo(60, within(1e-9));
    }

    @Test
    void speedInGasIsSqrtHeatRatioTimesGasConstantTimesTemperatureOverMolarMass() {
        // gamma = 1, R = GAS, T = GAS, M = 1 kg/mol gives sqrt(GAS * GAS) = GAS
        assertThat(sound.speedInGas(1, 1, Constants.GAS)).isCloseTo(Constants.GAS, offset(1e-12));
        // gamma = 1, R = GAS, T = 1, M = 1 gives sqrt(GAS)
        assertThat(sound.speedInGas(1, 1, 1)).isCloseTo(Math.sqrt(Constants.GAS), offset(1e-12));
    }

    @Test
    void speedInGasFollowsHeatRatioMolarMassAndTemperature() {
        assertThat(sound.speedInGas(1.4, 0.029, 300)).isCloseTo(347.010598051, within(1e-6));
        assertThat(sound.speedInGas(1.4, 0.116, 300)).isCloseTo(173.505299025, within(1e-6));
        assertThat(sound.speedInGas(1.4, 0.029, 1200)).isCloseTo(694.021196101, within(1e-6));
        assertThat(sound.speedInGas(5.6, 0.029, 300)).isCloseTo(694.021196101, within(1e-6));
    }

    @Test
    void speedInGasDoesNotOverflowOnTheWay() {
        assertThatCode(() -> {
                    assertThat(sound.speedInGas(1, 1e308, 1e308)).isCloseTo(Math.sqrt(Constants.GAS), within(1e-12));
                    assertThat(sound.speedInGas(1e308, 1e308, 1)).isCloseTo(Math.sqrt(Constants.GAS), within(1e-12));
                })
                .doesNotThrowAnyException();
    }

    @Test
    void speedInGasRefusesAnInfiniteResult() {
        refuses("speed of sound", () -> sound.speedInGas(Double.MAX_VALUE, 1, Double.MAX_VALUE));
    }

    @Test
    void speedInGasRefusesBadInputs() {
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> sound.speedInGas(bad, 1, 1))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("heat ratio ");
            assertThatThrownBy(() -> sound.speedInGas(1, bad, 1))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("molar mass ");
            assertThatThrownBy(() -> sound.speedInGas(1, 1, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("temperature ");
        }
        assertThatThrownBy(() -> sound.speedInGas(0.5, 1, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("heat ratio ");
        assertThatThrownBy(() -> sound.speedInGas(1, 0, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("molar mass ");
        assertThatThrownBy(() -> sound.speedInGas(1, 1, 0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("temperature ");
    }

    @Test
    void sumOfOneSoundReturnsItsOwnLevel() {
        assertThat(sound.sum(42)).isEqualTo(42);
    }

    @Test
    void sumRefusesNoSounds() {
        assertThatThrownBy(() -> sound.sum())
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("levels ");
        assertThatThrownBy(() -> sound.sum(new double[0]))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("levels ");
    }

    @Test
    void sumRefusesNullArray() {
        assertThatThrownBy(() -> sound.sum((double[]) null))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("levels ");
    }

    @Test
    void sumRefusesBadLevels() {
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> sound.sum(10, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("level ");
            assertThatThrownBy(() -> sound.sum(bad, 10))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("level ");
        }
    }

    @Test
    void sumOfVeryDifferentLevels() {
        double sum70and40 = sound.sum(70, 40);
        double expected70and40 = 10 * Math.log10(Math.pow(10, 7) + Math.pow(10, 4));
        assertThat(sum70and40).isCloseTo(expected70and40, within(1e-9));
        assertThat(sum70and40).isCloseTo(70, within(0.01));

        assertThat(sound.sum(100, -200)).isCloseTo(100, within(1e-9));
    }

    @Test
    void sumOrderDoesNotMatter() {
        double[] a = {10, 20, 30, 40, 50};
        double[] b = {50, 40, 30, 20, 10};
        assertThat(sound.sum(a)).isCloseTo(sound.sum(b), within(1e-12));
    }

    @Test
    void sumDoesNotChangeCallersArray() {
        double[] levels = {10, 20, 30};
        double[] before = levels.clone();
        sound.sum(levels);
        assertThat(levels).containsExactly(before);
    }

    @Test
    void sumAddsPowersNotDecibelsOrPressures() {
        double a = 70;
        double b = 40;
        double sum = sound.sum(a, b);
        double pa = sound.pressure(a);
        double pb = sound.pressure(b);
        double psum = sound.pressure(sum);
        double lhs = psum * psum;
        double rhs = pa * pa + pb * pb;
        double relativeDiff = Math.abs(lhs - rhs) / rhs;
        assertThat(relativeDiff).isLessThan(1e-9);
    }

    @Test
    void sumOfExtremeLevels() {
        double add = 10 * Math.log10(2);
        assertThat(sound.sum(4000, 4000)).isCloseTo(4000 + add, within(1e-9));
        assertThat(sound.sum(-4000, -4000)).isCloseTo(-4000 + add, within(1e-9));
    }

    @Test
    void sumOfMaxValuesStaysFinite() {
        assertThat(sound.sum(Double.MAX_VALUE, Double.MAX_VALUE)).isEqualTo(Double.MAX_VALUE);
    }

    @Test
    void atDistanceTwiceAsFar() {
        assertThat(sound.atDistance(64, 3, 6)).isCloseTo(64 - 20 * Math.log10(2), within(1e-9));
        assertThat(sound.atDistance(50, 10, 20)).isCloseTo(50 - 20 * Math.log10(2), within(1e-9));
    }

    @Test
    void atDistanceHalfAsFar() {
        assertThat(sound.atDistance(64, 6, 3)).isCloseTo(64 + 20 * Math.log10(2), within(1e-9));
    }

    @Test
    void atDistanceSameDistance() {
        assertThat(sound.atDistance(42, 7, 7)).isEqualTo(42);
    }

    @Test
    void atDistanceBelowZeroLevelAllowed() {
        assertThat(sound.atDistance(10, 1, 100)).isCloseTo(-30, within(1e-9));
        assertThat(sound.atDistance(-10, 1, 10)).isCloseTo(-30, within(1e-9));
    }

    @Test
    void atDistanceThereAndBack() {
        double level = 75;
        double there = sound.atDistance(level, 1, 3);
        double back = sound.atDistance(there, 3, 1);
        assertThat(back).isCloseTo(level, within(1e-12));
    }

    @Test
    void atDistanceMyOwnExample() {
        assertThat(sound.atDistance(80, 3, 30)).isCloseTo(60, within(1e-9));
    }

    @Test
    void atDistanceRefusesBadDistance() {
        assertThatThrownBy(() -> sound.atDistance(50, 1, 0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("distance");
        assertThatThrownBy(() -> sound.atDistance(50, 1, -1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("distance");
        assertThatThrownBy(() -> sound.atDistance(50, 1, Double.NaN))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("distance");
        assertThatThrownBy(() -> sound.atDistance(50, 1, Double.POSITIVE_INFINITY))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("distance");
        assertThatThrownBy(() -> sound.atDistance(50, 1, Double.NEGATIVE_INFINITY))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("distance");
    }

    @Test
    void atDistanceRefusesBadMeasuredAt() {
        assertThatThrownBy(() -> sound.atDistance(50, 0, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("measuredAt");
        assertThatThrownBy(() -> sound.atDistance(50, -1, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("measuredAt");
        assertThatThrownBy(() -> sound.atDistance(50, Double.NaN, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("measuredAt");
        assertThatThrownBy(() -> sound.atDistance(50, Double.POSITIVE_INFINITY, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("measuredAt");
        assertThatThrownBy(() -> sound.atDistance(50, Double.NEGATIVE_INFINITY, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("measuredAt");
    }

    @Test
    void atDistanceRefusesBadLevel() {
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> sound.atDistance(bad, 1, 1))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("level ");
        }
    }

    @Test
    void atDistanceExtremeDistances() {
        double a = sound.atDistance(50, 1e300, 1e-300);
        assertThat(a).isCloseTo(12050, within(1e-9));

        double b = sound.atDistance(50, 1e-300, 1e300);
        assertThat(b).isCloseTo(-11950, within(1e-9));
    }

    @Test
    void atDistanceResultStaysFinite() {
        assertThat(sound.atDistance(Double.MAX_VALUE, 1e300, 1e-300)).isEqualTo(Double.MAX_VALUE);
    }

    @Test
    void acidityPhAndConcentration() {
        assertThat(acidity.concentration(7)).isCloseTo(1e-4, within(1e-12));
        assertThat(acidity.concentration(3)).isCloseTo(acidity.concentration(4) * 10, within(1e-9));
        assertThat(acidity.concentration(0)).isCloseTo(1000, within(1e-9));
        assertThat(acidity.concentration(-1)).isCloseTo(10000, within(1e-9));
        assertThat(acidity.ph(1000)).isEqualTo(0);
        assertThat(String.valueOf(acidity.ph(1000))).as("no -0").isEqualTo("0.0");
        assertThat(acidity.ph(acidity.concentration(7))).isCloseTo(7, within(1e-9));
    }

    @Test
    void acidityRefused() {
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> acidity.concentration(bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("ph ");
            assertThatThrownBy(() -> acidity.ph(bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("concentration ");
        }
        assertThatThrownBy(() -> acidity.ph(0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("concentration ");
        assertThatThrownBy(() -> acidity.ph(-1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("concentration ");
        assertThatThrownBy(() -> acidity.ph(Double.MIN_VALUE)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> acidity.concentration(1e6)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> acidity.concentration(-1e6)).isInstanceOf(DomainException.class);
    }

    @Test
    void machNumberIsSpeedDividedBySpeedOfSound() {
        near(0.020396270396270396, () -> sound.machNumber(7, 343.2));
        near(2, () -> sound.machNumber(686.4, 343.2));
        plainZero(() -> sound.machNumber(0, 343.2));
        plainZero(() -> sound.machNumber(-0.0, 343.2));
        refuses("speed must", () -> sound.machNumber(-7, 343.2));
        refuses("mach number must", () -> sound.machNumber(1e200, 1e-200));
        for (double bad : new double[] {0, -343.2, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            refuses("speed of sound must", () -> sound.machNumber(7, bad));
        }
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            refuses("speed must", () -> sound.machNumber(bad, 343.2));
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
