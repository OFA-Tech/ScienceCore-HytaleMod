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

    /** Worked out by hand: 90 (2/6)^2 = 90/9 = 10; 100 (1/2.5)^2 = 100/6.25 = 16; closer by, 50 (3/1)^2 = 450. */
    @ParameterizedTest
    @CsvSource({"90, 2, 6, 10", "100, 1, 2.5, 16", "50, 3, 1, 450"})
    void fallsWithTheSquareOfTheDistance(double rate, double measuredAt, double distance, double expected) {
        assertThat(radiation.atDistance(rate, measuredAt, distance)).isCloseTo(expected, within(1e-9));
    }

    /**
     * Carbon-14: half after 5,730 years (USGS), a quarter after 11,460 (NOAA Global Monitoring
     * Laboratory). Worked out by hand: after 30/10 = 3 half-lives 80/2/2/2 = 10; after half of one 100/sqrt(2) = 70.7107.
     */
    @ParameterizedTest
    @CsvSource({"1, 5730, 0, 1", "1, 5730, 5730, 0.5", "1, 5730, 11460, 0.25", "80, 10, 30, 10", "100, 2, 1, 70.7107"})
    void halvesWithEveryHalfLife(double amount, double halfLife, double time, double expected) {
        assertThat(radiation.left(amount, halfLife, time)).isCloseTo(expected, within(expected * 1e-6));
    }

    /**
     * Worked out by hand for lead at 1 MeV, 0.0684 cm2/g in National Bureau of Standards Circular 583: 0.0684 x 11.35 =
     * 0.77634 per cm, so ln 2 / 0.77634 = 0.89284 cm halves the rays, and twice that leaves a quarter.
     */
    @Test
    void aShieldHalvesTheRaysAtItsHalfValueThickness() {
        assertThat(radiation.behindShield(100, 0.0684, 11.35, 0.89284)).isCloseTo(50, within(1e-3));
        assertThat(radiation.behindShield(100, 0.0684, 11.35, 1.78568)).isCloseTo(25, within(1e-3));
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
