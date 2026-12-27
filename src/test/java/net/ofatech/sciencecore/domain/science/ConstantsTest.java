package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

/** Against the table NIST prints: CODATA 2022, physics.nist.gov/cuu/Constants/Table/allascii.txt. */
class ConstantsTest {

    @Test
    void theConstantsAreThePublishedOnes() {
        assertThat(Constants.STANDARD_GRAVITY).isEqualTo(9.80665);
        assertThat(Constants.GRAVITATION).isEqualTo(6.67430e-11);
        assertThat(Constants.LIGHT_SPEED).isEqualTo(299_792_458);
        assertThat(Constants.BOLTZMANN).isEqualTo(1.380649e-23);
        assertThat(Constants.AVOGADRO).isEqualTo(6.02214076e23);
        assertThat(Constants.PLANCK).isEqualTo(6.62607015e-34);
    }

    @Test
    void theWorkedOutConstantsMatchThePublishedOnes() {
        assertThat(Constants.GAS).isCloseTo(8.314462618, within(1e-9));
        assertThat(Constants.STEFAN_BOLTZMANN).isCloseTo(5.670374419e-8, within(1e-17));
    }

    @Test
    void vacuumPermeabilityTimesPermittivityTimesLightSquaredIsOne() {
        // NIST CODATA 2022: mu0 * epsilon0 * c^2 = 1, relative standard uncertainty 1.6e-10.
        double product = Constants.VACUUM_PERMEABILITY
                * Constants.VACUUM_PERMITTIVITY
                * Constants.LIGHT_SPEED
                * Constants.LIGHT_SPEED;
        assertThat(product).isCloseTo(1.0, within(1.6e-10));
    }
}
