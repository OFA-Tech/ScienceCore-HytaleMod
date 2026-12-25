package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import net.ofatech.sciencecore.domain.guard.DomainException;
import org.junit.jupiter.api.Test;

class HeatTest {

    private final Heat heat = Calculations.get().heat();

    /** 4,184 J for a kilogram of water and 385 J for copper: USGS Water Science School. */
    @Test
    void warmsWaterAndCopperAsUsgsSays() {
        assertThat(heat.energyToWarm(1, 4184, 293.15, 294.15)).isCloseTo(4184, within(1e-6));
        assertThat(heat.energyToWarm(2, 385, 300, 310)).isCloseTo(7700, within(1e-6));
        assertThat(heat.energyToWarm(1, 385, 310, 300)).isCloseTo(-3850, within(1e-6));
    }

    /** Radius, temperature and luminosity of the Sun: NASA Sun fact sheet. */
    @Test
    void theSunRadiatesItsLuminosity() {
        double area = 4 * Math.PI * 695_700e3 * 695_700e3;
        assertThat(heat.radiated(area, 1, 5772)).isCloseTo(382.8e24, within(0.1e24));
        assertThat(heat.radiated(area, 0.5, 5772)).isCloseTo(191.4e24, within(0.05e24));
    }

    /** Sunlight, Bond albedo and black-body temperature: NASA Mars and Moon fact sheets. */
    @Test
    void marsAndTheMoonHaveTheirPublishedTemperature() {
        assertThat(heat.sunlitTemperature(586.2, 0.250, 1, Heat.TURNING_BALL)).isCloseTo(209.8, within(0.1));
        assertThat(heat.sunlitTemperature(1361, 0.11, 1, Heat.TURNING_BALL)).isCloseTo(270.4, within(0.1));
    }

    @Test
    void aDarkSurfaceFacingTheSunIsTheSimpleCase() {
        assertThat(heat.sunlitTemperature(1361))
                .isEqualTo(heat.sunlitTemperature(1361, 0, 1, Heat.FACING))
                .isCloseTo(393.6, within(0.1));
        assertThat(heat.radiated(1, 1, heat.sunlitTemperature(1361))).isCloseTo(1361, within(1e-6));
        assertThat(heat.sunlitTemperature(0)).isZero();
    }

    @Test
    void refusesWhatCannotBe() {
        assertThatThrownBy(() -> heat.energyToWarm(0, 4184, 1, 2))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("mass");
        assertThatThrownBy(() -> heat.energyToWarm(1, Double.NaN, 1, 2))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("specific heat");
        assertThatThrownBy(() -> heat.energyToWarm(1, 4184, -1, 2)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> heat.energyToWarm(1, 4184, 1, -2)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> heat.radiated(1, 1.1, 300)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> heat.radiated(1, 1, -300)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> heat.sunlitTemperature(-1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> heat.sunlitTemperature(1361, 0, 0, 1)).isInstanceOf(DomainException.class);
    }
}
