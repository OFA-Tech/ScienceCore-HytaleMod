package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import net.ofatech.sciencecore.domain.guard.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GravityTest {

    private final Gravity gravity = Calculations.get().gravity();

    /** NASA fact sheets: mass, mean radius, surface gravity and escape velocity. */
    @ParameterizedTest
    @CsvSource({
        "5.9722e24, 6371.0e3, 9.820, 0.001, 11186, 1",
        "0.07346e24, 1737.4e3, 1.62, 0.005, 2380, 5",
        "0.64169e24, 3389.5e3, 3.73, 0.005, 5030, 5"
    })
    void earthMoonAndMarsPullAsPublished(
            double mass, double radius, double pull, double pullOff, double escape, double escapeOff) {
        assertThat(gravity.atSurface(mass, radius)).isCloseTo(pull, within(pullOff));
        assertThat(gravity.escapeSpeed(mass, radius)).isCloseTo(escape, within(escapeOff));
    }

    @Test
    void pullsAQuarterAtTwiceTheDistance() {
        assertThat(gravity.atDistance(9.82, 6371e3, 2 * 6371e3)).isCloseTo(2.455, within(1e-12));
        assertThat(gravity.atDistance(9.82, 6371e3, 6371e3)).isEqualTo(9.82);
    }

    /** NASA, pwg.gsfc.nasa.gov/stargaze/Sgravity.htm: at the Moon, 60 Earth radii away, the pull is 3600 times weaker. */
    @Test
    void pullsAsWeaklyAtTheMoonAsNewtonFound() {
        assertThat(gravity.atDistance(9.81, 1, 60)).isCloseTo(9.81 / 3600, within(1e-15));
    }

    /**
     * NASA Glenn, "What is Microgravity?": about 250 miles up, 88.8% is left. Its miles are rounded, and the mean radius
     * gives 88.5%.
     */
    @Test
    void pullsAlmostAsHardAtTheSpaceStation() {
        double up = Unit.MILE.toSi(250);
        assertThat(gravity.atDistance(100, 6371e3, 6371e3 + up)).isCloseTo(88.8, within(0.4));
    }

    /** NASA Glenn, "Motion of Free Falling Object", its table for 9.8 m/s2. */
    @ParameterizedTest
    @CsvSource({"1, 9.8, 4.9", "3, 29.4, 44.1", "8, 78.4, 313.6"})
    void fallsAsInNasasTable(double seconds, double speed, double height) {
        assertThat(gravity.fallTime(height, 9.8)).isCloseTo(seconds, within(1e-9));
        assertThat(gravity.fallSpeed(height, 9.8)).isCloseTo(speed, within(1e-9));
    }

    /** SP 811: one kilogram-force is 9.80665 N. */
    @Test
    void aKilogramWeighsOneKilogramForce() {
        assertThat(gravity.weight(1, Constants.STANDARD_GRAVITY)).isEqualTo(9.80665);
        assertThat(gravity.weight(80, 0)).isZero();
    }

    @Test
    void refusesWhatCannotBe() {
        assertThatThrownBy(() -> gravity.atSurface(0, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("mass");
        assertThatThrownBy(() -> gravity.atSurface(1, 0)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gravity.atDistance(9.8, 10, 9)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gravity.atDistance(0, 10, 20)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gravity.fallTime(1, 0)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gravity.fallSpeed(-1, 9.8)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gravity.weight(-1, 9.8)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> gravity.escapeSpeed(1, Double.POSITIVE_INFINITY))
                .isInstanceOf(DomainException.class);
    }
}
