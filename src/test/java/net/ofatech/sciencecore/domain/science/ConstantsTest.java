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

    /** NASA fact sheets of the Sun (382.8e24 J/s, 1,988,400e24 kg), Mars (Earth: 365.256 days) and the Moon (0.3844e6 km). */
    @Test
    void theSkyConstantsAreThePublishedOnesAndFitEachOther() {
        assertThat(Constants.SUN_POWER).isEqualTo(3.828e26);
        assertThat(Constants.SUN_MASS).isEqualTo(1.9884e30);
        assertThat(Unit.DAY.fromSi(Constants.EARTH_ORBIT_TIME)).isCloseTo(365.256, within(1e-9));
        assertThat(Constants.MOON_DISTANCE).isEqualTo(384_400_000);
        double au = Unit.ASTRONOMICAL_UNIT.toSi(1);
        assertThat(Calculations.get().light().sunlight(Constants.SUN_POWER, au))
                .isCloseTo(Constants.SUNLIGHT_AT_EARTH, within(0.3));
        assertThat(Calculations.get().orbits().period(au, Constants.SUN_MASS))
                .isCloseTo(Constants.EARTH_ORBIT_TIME, within(Constants.EARTH_ORBIT_TIME * 2e-4));
    }

    /** NASA, Moon Fact Sheet: volumetric mean radius 1737.4 km. */
    @Test
    void theMoonsRadiusIsThePublishedOne() {
        assertThat(Constants.MOON_RADIUS).isEqualTo(1_737_400);
    }

    /** NASA, Moon Fact Sheet: synodic period 29.53 days, and 27.3217 days for one turn against the stars. */
    @Test
    void theMoonsMonthIsThePublishedOneAndFitsTheTwoOrbits() {
        assertThat(Unit.DAY.fromSi(Constants.MOON_MONTH)).isCloseTo(29.53, within(1e-9));
        double turn = Unit.DAY.toSi(27.3217);
        assertThat(1 / (1 / turn - 1 / Constants.EARTH_ORBIT_TIME))
                .isCloseTo(Constants.MOON_MONTH, within(Constants.MOON_MONTH * 1e-4));
    }

    /** NASA, ebullism form of 2023: 47 mmHg on pages 1 and 7, and 0.91 psi on page 7. */
    @Test
    void bodyWaterBoilsBelowThePublishedPressure() {
        assertThat(Unit.MILLIMETRE_OF_MERCURY.fromSi(Constants.BODY_WATER_BOILING_PRESSURE))
                .isCloseTo(47, within(1e-9));
        assertThat(Unit.PSI.fromSi(Constants.BODY_WATER_BOILING_PRESSURE)).isCloseTo(0.91, within(0.005));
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

    @Test
    void theNewMassConstantsAreThePublishedOnes() {
        assertThat(Constants.PROTON_MASS).isEqualTo(1.67262192595e-27);
        assertThat(Constants.NEUTRON_MASS).isEqualTo(1.67492750056e-27);
        assertThat(Constants.ELECTRON_MASS).isEqualTo(9.1093837139e-31);
    }

    @Test
    void theMassConstantsMatchTheirPublishedEnergyEquivalents() {
        // NIST prints each mass's energy equivalent: mass * c^2
        assertThat(Constants.PROTON_MASS * Constants.LIGHT_SPEED * Constants.LIGHT_SPEED)
                .isCloseTo(1.50327761802e-10, within(1.50327761802e-10 * 1e-10));
        assertThat(Constants.NEUTRON_MASS * Constants.LIGHT_SPEED * Constants.LIGHT_SPEED)
                .isCloseTo(1.50534976514e-10, within(1.50534976514e-10 * 1e-10));
        assertThat(Constants.ELECTRON_MASS * Constants.LIGHT_SPEED * Constants.LIGHT_SPEED)
                .isCloseTo(8.1871057880e-14, within(8.1871057880e-14 * 1e-10));
    }
}
