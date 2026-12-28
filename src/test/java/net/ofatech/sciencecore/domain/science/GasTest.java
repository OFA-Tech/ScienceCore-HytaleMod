package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.Map;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.junit.jupiter.api.Test;

class GasTest {

    private final Gas gas = Calculations.get().gas();

    /** One mole at 273.15 K and 101,325 Pa fills 22.41396954 litres, the published molar volume. */
    @Test
    void oneMoleHasThePublishedVolume() {
        double volume = 0.02241396954;
        assertThat(gas.volume(1, 101_325, 273.15)).isCloseTo(volume, within(1e-11));
        assertThat(gas.pressure(1, volume, 273.15)).isCloseTo(101_325, within(1e-3));
        assertThat(gas.temperature(1, 101_325, volume)).isCloseTo(273.15, within(1e-6));
        assertThat(gas.moles(101_325, volume, 273.15)).isCloseTo(1, within(1e-8));
    }

    /** Pressure, temperature, molecular weight and density at the ground: NASA Earth fact sheet. */
    @Test
    void airWeighsAboutWhatItDoesOnEarth() {
        assertThat(gas.moles(101_400, 1, 288) * 0.02897).isCloseTo(1.217, within(0.012));
    }

    /** 92 bar, about 65 kg/m3, 43.45 g/mol and 737 K at the ground: NASA Venus fact sheet. The density is rounded. */
    @Test
    void venusIsAsHotAsItsAirSays() {
        assertThat(gas.temperature(65 / 0.04345, Unit.BAR.toSi(92), 1)).isCloseTo(737, within(5.0));
    }

    /** 20.95% oxygen at 1014 mb: NASA Earth fact sheet. */
    @Test
    void aListedGasHasOneShare() {
        GasShare oxygen = gas.share(Map.of("N2", 0.7808, "O2", 0.2095), "O2");
        assertThat(oxygen).isEqualTo(new GasShare(0.2095, 0.2095));
        assertThat(oxygen.isKnown()).isTrue();
        assertThat(gas.partialPressure(101_400, oxygen.least())).isCloseTo(21_243, within(1.0));
    }

    /** 78.08% nitrogen, 20.95% oxygen, 9340 ppm argon and 420 ppm carbon dioxide in dry air: NASA Earth fact sheet. */
    @Test
    void theEarthsAirIsThePublishedOneAndFillsItsMix() {
        assertThat(Gas.EARTH_AIR)
                .containsExactlyInAnyOrderEntriesOf(Map.of("N2", 0.7808, "O2", 0.2095, "Ar", 0.00934, "CO2", 0.00042));
        assertThat(gas.share(Gas.EARTH_AIR, "O2")).isEqualTo(new GasShare(0.2095, 0.2095));
        assertThat(gas.share(Gas.EARTH_AIR, "CH4")).isEqualTo(new GasShare(0, 0));
    }

    @Test
    void aGasThatIsNotListedIsUnknownAndNotZero() {
        GasShare oxygen = gas.share(Map.of("N2", 0.7), "O2");
        assertThat(oxygen.isKnown()).isFalse();
        assertThat(oxygen.least()).isZero();
        assertThat(oxygen.most()).isCloseTo(0.3, within(1e-12));
        assertThat(gas.share(Map.of(), "O2")).isEqualTo(new GasShare(0, 1));
    }

    @Test
    void aFullListLeavesNoRoomForOthers() {
        assertThat(gas.share(Map.of("CO2", 1.0), "O2")).isEqualTo(new GasShare(0, 0));
        assertThat(gas.share(Map.of("CO2", 0.6, "N2", 0.4005), "O2")).isEqualTo(new GasShare(0, 0));
    }

    @Test
    void refusesWhatCannotBe() {
        assertThatThrownBy(() -> gas.volume(1, 0, 273.15))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("pressure");
        assertThatThrownBy(() -> gas.pressure(1, 1, -5)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gas.temperature(0, 1, 1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gas.moles(1, 0, 1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gas.share(Map.of("N2", 0.9, "O2", 0.2), "O2")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gas.share(Map.of("N2", -0.1), "O2")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gas.partialPressure(1, 1.1)).isInstanceOf(DomainException.class);
    }
}
