package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import net.ofatech.sciencecore.domain.guard.DomainException;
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
}
