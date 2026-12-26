package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Assertions.withinPercentage;

import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OrbitsAndLightTest {

    private static final double SUN = 1_988_400e24;
    private static final double EARTH = 5.9722e24;

    private final Orbits orbits = Calculations.get().orbits();
    private final Light light = Calculations.get().light();

    /**
     * NASA fact sheets: semimajor axis and sidereal period of the Earth, Mars and the Moon. The sheets' own numbers fit
     * each other to 0.01% for Mars. The Sun pulls on the Moon too, which two bodies alone leave out: 0.14%.
     */
    @ParameterizedTest
    @CsvSource({
        "149.598e9, 1988400e24, 365.256, 0.02",
        "227.956e9, 1988400e24, 686.980, 0.02",
        "0.3844e9, 6.04566e24, 27.3217, 0.2"
    })
    void turnsInThePublishedTime(double distance, double mass, double days, double percent) {
        assertThat(Unit.DAY.fromSi(orbits.period(distance, mass))).isCloseTo(days, withinPercentage(percent));
    }

    /** NASA Glenn, "Flight To Orbit": 17,478 mph at 100 miles, with 32.2 ft/s2 and a radius of 3963 miles. */
    @Test
    void circlesAsFastAsInNasasExample() {
        double radius = Unit.MILE.toSi(3963);
        double mass = Unit.FOOT.toSi(32.2) * radius * radius / Constants.GRAVITATION;
        double speed = orbits.circularSpeed(mass, Unit.MILE.toSi(4063));
        assertThat(speed * 3600 / Unit.MILE.toSi(1)).isCloseTo(17_478, within(2.0));
    }

    /** Worked by hand from the NASA Earth fact sheet: sqrt(6.6743e-11 x 5.9722e24 / 6,771,000) = 7673 m/s, 400 km up. */
    @Test
    void circlesTheEarthAt400KilometresAsWorkedByHand() {
        assertThat(orbits.circularSpeed(EARTH, 6371e3 + 400e3)).isCloseTo(7673, within(1.0));
    }

    @Test
    void theSpeedFitsThePeriodAndTheEscapeSpeed() {
        double distance = 42_164e3;
        double speed = orbits.circularSpeed(EARTH, distance);
        assertThat(speed * orbits.period(distance, EARTH)).isCloseTo(2 * Math.PI * distance, withinPercentage(1e-9));
        assertThat(Calculations.get().gravity().escapeSpeed(EARTH, distance) / speed)
                .isCloseTo(Math.sqrt(2), within(1e-12));
    }

    /**
     * NASA Earthdata, "Orbits": 35,786 km. Mass, radius at the equator and 23.9345 hours for one turn: NASA Earth fact
     * sheet.
     */
    @Test
    void staysAboveTheSameSpotAsHighAsPublished() {
        double turn = Unit.HOUR.toSi(23.9345);
        assertThat(orbits.synchronousAltitude(EARTH, turn, 6378.137e3).orElseThrow())
                .isCloseTo(35_786e3, within(1e3));
    }

    @Test
    void aBodyThatTurnsBackwardHasItsSynchronousOrbitAtTheSameHeight() {
        assertThat(orbits.synchronousAltitude(EARTH, -86_164, 6378.137e3))
                .isEqualTo(orbits.synchronousAltitude(EARTH, 86_164, 6378.137e3))
                .hasValueSatisfying(height -> assertThat(height).isPositive());
    }

    /** At the surface one turn takes as long as the period there, about 84 minutes for the Earth. */
    @Test
    void aBodyThatTurnsTooFastHasNoSynchronousOrbit() {
        double radius = 6378.137e3;
        double fastest = orbits.period(radius, EARTH);
        assertThat(orbits.synchronousAltitude(EARTH, fastest * 0.999, radius)).isEmpty();
        assertThat(orbits.synchronousAltitude(EARTH, -60, radius)).isEmpty();
        assertThat(orbits.synchronousAltitude(EARTH, fastest * 1.001, radius))
                .hasValueSatisfying(height -> assertThat(height).isBetween(1e3, 10e3));
    }

    @Test
    void refusesOrbitsThatCannotBe() {
        for (double bad : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            refuses("mass", () -> orbits.circularSpeed(bad, 7e6));
            refuses("distance", () -> orbits.circularSpeed(EARTH, bad));
            refuses("mass", () -> orbits.synchronousAltitude(bad, 86_164, 6.4e6));
            refuses("radius", () -> orbits.synchronousAltitude(EARTH, 86_164, bad));
        }
        for (double bad : new double[] {0, Double.NaN, Double.NEGATIVE_INFINITY}) {
            refuses("rotation period", () -> orbits.synchronousAltitude(EARTH, bad, 6.4e6));
        }
    }

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name);
    }

    /** NASA fact sheets: the Sun's luminosity, and sunlight at the Earth and at Mars. */
    @ParameterizedTest
    @CsvSource({"149.598e9, 1361.0", "227.956e9, 586.2"})
    void sunlightIsAsPublished(double distance, double expected) {
        assertThat(light.sunlight(382.8e24, distance)).isCloseTo(expected, within(0.3));
    }

    /** NASA Sun fact sheet: 1919 seconds of arc across, seen from 1 au. Its printed radius gives 1918.5. */
    @Test
    void theSunLooksAsWideAsPublished() {
        double across = 2 * light.apparentRadius(695_700e3, Unit.ASTRONOMICAL_UNIT.toSi(1));
        assertThat(Math.toDegrees(across) * 3600).isCloseTo(1919, within(0.6));
    }

    /** NASA Moon fact sheet: 1896 seconds of arc across from 378,000 km, with a mean radius of 1737.4 km. */
    @Test
    void theMoonLooksAsWideAsPublished() {
        double across = 2 * light.apparentRadius(1737.4, 378_000);
        assertThat(Math.toDegrees(across) * 3600).isCloseTo(1896, within(0.5));
    }

    /** Far away asin, atan and r / d agree. Close by only asin is right: half of a 60 degree view at twice the radius. */
    @Test
    void aBallCloseByIsSeenAtItsEdge() {
        assertThat(Math.toDegrees(light.apparentRadius(1, 2))).isCloseTo(30, within(1e-12));
        assertThat(Math.toDegrees(light.apparentRadius(1, 1))).isCloseTo(90, within(1e-12));
    }

    /** Two equal discs, each with its edge on the other's middle, share 2/3 - sqrt(3) / (2 pi) of their area. */
    @Test
    void equalDiscsHalfwayShareTheKnownArea() {
        assertThat(light.covered(1, 1, 1)).isCloseTo(2.0 / 3 - Math.sqrt(3) / (2 * Math.PI), within(1e-12));
    }

    /** Equal discs sqrt(2) radii apart: each segment is a quarter disc without its triangle, pi / 4 - 1 / 2. */
    @Test
    void equalDiscsThatCrossAtARightAngleShareTheKnownArea() {
        assertThat(light.covered(1, 1, Math.sqrt(2))).isCloseTo(0.5 - 1 / Math.PI, within(1e-12));
    }

    @Test
    void coversNothingAllOrAMiddlePart() {
        assertThat(light.covered(1, 1, 2)).isZero();
        assertThat(light.covered(1, 1.1, 0.05)).isEqualTo(1);
        assertThat(light.covered(1, 0.5, 0)).isEqualTo(0.25);
    }

    @Test
    void neverLeavesZeroToOneNearTheEdges() {
        for (double moon : new double[] {0.9, 1, 1.05}) {
            for (double apart :
                    new double[] {Math.nextUp(Math.abs(1 - moon)), Math.nextDown(1 + moon), Double.MIN_VALUE, 1e-9}) {
                assertThat(light.covered(1, moon, apart)).as(moon + " " + apart).isBetween(0.0, 1.0);
            }
        }
    }

    @Test
    void refusesWhatCannotBe() {
        assertThatThrownBy(() -> orbits.period(1, 0))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("mass");
        assertThatThrownBy(() -> orbits.period(0, SUN)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> light.sunlight(1, 0)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> light.sunlight(-1, 1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> light.apparentRadius(2, 1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> light.covered(0, 1, 1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> light.covered(1, 1, -1)).isInstanceOf(DomainException.class);
    }
}
