package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import net.ofatech.sciencecore.domain.guard.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RadiationTest {

    private final Radiation radiation = Calculations.get().radiation();

    /** U.S. Nuclear Regulatory Commission courses: H-117, external dose rates, slides 5 and 9; H-201, shielding, slide 65. */
    @ParameterizedTest
    @CsvSource({"100, 3, 6, 25", "32, 2, 4, 8", "100, 1, 4.5, 4.94"})
    void fallsWithTheSquareOfTheDistanceAsPublished(double rate, double measuredAt, double distance, double expected) {
        assertThat(radiation.atDistance(rate, measuredAt, distance)).isCloseTo(expected, within(0.005));
    }

    /**
     * Carbon-14: half after 5,730 years (USGS), a quarter after 11,460 (NOAA). Fluorine-18, and the half-lives until 10%,
     * 1% and 0.1% are left: U.S. Nuclear Regulatory Commission courses H-201 and H-122.
     */
    @ParameterizedTest
    @CsvSource({
        "1, 5730, 0, 1",
        "1, 5730, 5730, 0.5",
        "1, 5730, 11460, 0.25",
        "1e6, 110, 220, 2.5e5",
        "100, 1, 3.32, 10",
        "100, 1, 6.65, 1",
        "100, 1, 9.97, 0.1"
    })
    void decaysAsPublished(double amount, double halfLife, double time, double expected) {
        assertThat(radiation.left(amount, halfLife, time)).isCloseTo(expected, within(expected * 0.005));
    }

    /** U.S. Nuclear Regulatory Commission course H-201, shielding, slide 27: 0.54 cm of lead halves the rays of Cs-137. */
    @Test
    void aShieldHalvesTheRaysAtThePublishedThickness() {
        assertThat(radiation.behindShield(100, 0.114, 11.35, 0.54)).isCloseTo(50, within(0.5));
    }

    /**
     * Worked out by hand: 1 cm of lead at 1 MeV, 0.0684 cm2/g in National Bureau of Standards Circular 583, lets through
     * e^-0.77634 = 0.46009. The same in SI units.
     */
    @Test
    void aShieldGivesTheSameInCentimetresAndInMetres() {
        assertThat(radiation.behindShield(1, 0.0684, 11.35, 1)).isCloseTo(0.46009, within(1e-5));
        assertThat(radiation.behindShield(1, 0.00684, 11_350, 0.01)).isCloseTo(0.46009, within(1e-5));
        assertThat(radiation.behindShield(7, 0.0684, 11.35, 0)).isEqualTo(7);
    }

    @Test
    void refusesWhatCannotBe() {
        refused(() -> radiation.atDistance(-1, 1, 1), "rate");
        refused(() -> radiation.atDistance(1, 0, 1), "measuredAt");
        refused(() -> radiation.atDistance(1, 1, 0), "distance");
        refused(() -> radiation.left(-1, 1, 1), "amount");
        refused(() -> radiation.left(1, 0, 1), "half-life");
        refused(() -> radiation.left(1, 1, -1), "time");
        refused(() -> radiation.behindShield(-1, 1, 1, 1), "rate");
        refused(() -> radiation.behindShield(1, 0, 1, 1), "coefficient");
        refused(() -> radiation.behindShield(1, 1, 0, 1), "density");
        refused(() -> radiation.behindShield(1, 1, 1, -1), "thickness");
        refused(() -> radiation.behindShield(1, 1, 1, Double.NaN), "thickness");
    }

    private static void refused(Runnable calculation, String name) {
        assertThatThrownBy(calculation::run).isInstanceOf(DomainException.class).hasMessageContaining(name);
    }
}
