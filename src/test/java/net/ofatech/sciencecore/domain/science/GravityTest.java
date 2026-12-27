package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.offset;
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
    void attractionBetweenTwoMasses() {
        assertThat(gravity.attraction(5.9722e24, 7.346e22, 3.844e8)).isCloseTo(1.9816375944832332e20, offset(1e6));
        assertThat(gravity.attraction(1e24, 1e24, 1e8)).isCloseTo(6.6743e21, offset(1e15));
    }

    @Test
    void attractionExtremeDistancesDoNotOverflow() {
        assertThat(gravity.attraction(1e100, 1e100, 1e200)).isCloseTo(6.6743e-211, offset(1e-220));
        assertThat(gravity.attraction(1e-200, 1e-200, 1e-200)).isCloseTo(6.6743e-11, offset(1e-20));
    }

    @Test
    void attractionKeepsAnAnswerThatFits() {
        pulls(1.853972222222222e-5, 1000, 2500, 3);
        pulls(6.6743e189, 1e-300, 1e200, 1e-150);
        pulls(6.6743e189, 1e200, 1e-300, 1e-150);
        pulls(6.6743e-111, 1e-300, 1e300, 1e50);
        pulls(6.6743e-111, 1e300, 1e-300, 1e50);
    }

    private void pulls(double expected, double firstMass, double secondMass, double distance) {
        assertThatCode(() -> assertThat(gravity.attraction(firstMass, secondMass, distance))
                        .isCloseTo(expected, offset(expected * 1e-12)))
                .doesNotThrowAnyException();
    }

    @Test
    void attractionRefusesWhatIsNotANumber() {
        for (double bad : new double[] {-1, 0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> gravity.attraction(bad, 2, 3))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("first mass ");
            assertThatThrownBy(() -> gravity.attraction(2, bad, 3))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("second mass ");
            assertThatThrownBy(() -> gravity.attraction(2, 3, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith("distance ");
        }
    }

    @Test
    void attractionRefusesInvalidInput() {
        assertThatThrownBy(() -> gravity.attraction(0, 1, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("first mass ");
        assertThatThrownBy(() -> gravity.attraction(1, 0, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("second mass ");
        assertThatThrownBy(() -> gravity.attraction(1, 1, 0))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("distance ");
        assertThatThrownBy(() -> gravity.attraction(-1, 1, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("first mass ");
        assertThatThrownBy(() -> gravity.attraction(1, 1, Double.POSITIVE_INFINITY))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void attractionOverflowingResultIsRefused() {
        double huge = Double.MAX_VALUE;
        assertThatThrownBy(() -> gravity.attraction(huge, huge, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("attraction ");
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
