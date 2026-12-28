package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Assertions.withinPercentage;

import java.util.Random;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class OvalOrbitsTest {

    private static final double[] NOT_FINITE = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};

    private final Orbits orbits = Calculations.get().orbits();

    /** Half-length, ovalness, perihelion and aphelion in 10^6 km: NASA fact sheets of Mercury, Mars and the Earth. */
    @ParameterizedTest
    @CsvSource({
        "57.909, 0.2056, 46.000, 69.818",
        "227.956, 0.0935, 206.650, 249.261",
        "149.598, 0.0167, 147.095, 152.100"
    })
    void planetsComeAsNearAndGoAsFarAsPublished(double half, double ovalness, double nearest, double farthest) {
        assertThat(orbits.nearest(half, ovalness)).isCloseTo(nearest, within(0.012));
        assertThat(orbits.farthest(half, ovalness)).isCloseTo(farthest, within(0.012));
    }

    /**
     * Worked out with 60 digits from Kepler's equation, starting at the angle E it is solved for: 1, 2, 0.3, 3, 1e-5, 1e-9
     * and 2.5. The last three are as oval as a double can say, or nearly.
     */
    @ParameterizedTest
    @CsvSource({
        "1e-12, 0.9999999999991586, 1.0000000000008415, 0.9999999999994597",
        "0.2056, 1.81304844904464, 2.18064456320204, 1.0855597895940925",
        "0.967, 0.014231960158484639, 1.7244859609298322, 0.076189615015539",
        "0.999, 2.8590211119481928, 3.138420454850911, 1.989002504103845",
        "0.9999999999990905, 1.7576161368341107e-16, 2.8734707149019725, 5.0909494701310795e-11",
        "0.9999999999999999, 1.1118896912918233e-25, 0.13401678306987352, 1.1152230246251566e-16",
        "0.9999999999999999, 1.9015278558960436, 3.1415926486385333, 1.8011436155469336"
    })
    void thePlaceSolvesKeplersEquationAtEveryOvalness(double ovalness, double mean, double angle, double distance) {
        Orbits.Place place = orbits.placeAt(1, ovalness, mean);
        assertThat(place.angle()).isCloseTo(angle, withinPercentage(1e-11));
        assertThat(place.distance()).isCloseTo(distance, withinPercentage(1e-11));
        Orbits.Place before = orbits.placeAt(1, ovalness, -mean);
        assertThat(before.angle()).isEqualTo(-place.angle());
        assertThat(before.distance()).isEqualTo(place.distance());
        assertThat(orbits.meanAngle(ovalness, angle)).isCloseTo(mean, within(mean * 1e-11 + rounding(ovalness, angle)));
        assertThat(orbits.meanAngle(ovalness, -angle)).isEqualTo(-orbits.meanAngle(ovalness, angle));
    }

    @Test
    void aCircleIsLeftAsItIs() {
        for (double mean = -3; mean <= 3; mean += 0.25) {
            assertThat(orbits.placeAt(7, 0, mean).angle()).isCloseTo(mean, within(1e-15));
            assertThat(orbits.placeAt(7, 0, mean).distance()).isEqualTo(7);
            assertThat(orbits.meanAngle(0, mean)).isCloseTo(mean, within(1e-15));
        }
        assertThat(orbits.nearest(7, 0)).isEqualTo(7);
        assertThat(orbits.farthest(7, 0)).isEqualTo(7);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, 1e-300, 1e-9, 0.0167, 0.2056, 0.5, 0.9, 0.99, 0.999999, 0.9999999999999999})
    void theEndsOfTheOvalAreTheNearestAndTheFarthestPlace(double ovalness) {
        Orbits.Place near = orbits.placeAt(5e9, ovalness, 0);
        assertThat(near.angle()).isZero();
        assertThat(near.distance()).isEqualTo(orbits.nearest(5e9, ovalness)).isPositive();
        Orbits.Place far = orbits.placeAt(5e9, ovalness, Math.PI);
        assertThat(far.angle()).isCloseTo(Math.PI, within(1e-15));
        assertThat(far.distance()).isCloseTo(orbits.farthest(5e9, ovalness), withinPercentage(1e-13));
        assertThat(orbits.meanAngle(ovalness, 0)).isZero();
        assertThat(orbits.meanAngle(ovalness, Math.PI)).isCloseTo(Math.PI, within(1e-15 + rounding(ovalness, Math.PI)));
    }

    /** r = a (1 - e^2) / (1 + e cos angle), the other way to the distance, all around and in order. */
    @ParameterizedTest
    @ValueSource(doubles = {0.0167, 0.2056, 0.5, 0.9, 0.99})
    void theAngleAndTheDistanceFitTheShapeAllTheWayRound(double ovalness) {
        double last = -4;
        for (double mean = -3.14; mean <= 3.14; mean += 0.01) {
            Orbits.Place place = orbits.placeAt(2, ovalness, mean);
            double shape = 2 * (1 - ovalness * ovalness) / (1 + ovalness * Math.cos(place.angle()));
            assertThat(place.distance()).isCloseTo(shape, withinPercentage(1e-9));
            assertThat(place.angle()).isGreaterThan(last);
            assertThat(orbits.meanAngle(ovalness, place.angle())).isCloseTo(mean, within(1e-13));
            last = place.angle();
        }
    }

    /** Close to the closest point the angle is the mean angle times sqrt(1 + e) / (1 - e)^1.5, and keeps all its digits. */
    @ParameterizedTest
    @CsvSource({
        "5.492556866132372e-6, 3.848471700953483e-20",
        "4.120090382975042e-6, 7.296186860241172e-12",
        "0.2056, 1e-18"
    })
    void aPlaceVeryCloseToTheClosestPointKeepsItsDigits(double ovalness, double mean) {
        double angle = mean * Math.sqrt(1 + ovalness) / Math.pow(1 - ovalness, 1.5);
        assertThat(orbits.placeAt(1, ovalness, mean).angle()).isCloseTo(angle, withinPercentage(1e-11));
    }

    @Test
    void randomPlacesGoThereAndBackAndStayOnTheOval() {
        Random random = new Random(20261227);
        for (int run = 0; run < 20_000; run++) {
            double ovalness = randomOvalness(random, run);
            double half = Math.pow(10, -10 + 30 * random.nextDouble());
            double mean = Math.PI * (run % 2 == 0 ? random.nextDouble() : Math.pow(10, -20 * random.nextDouble()));
            String input = "run " + run + ": half-length " + half + ", ovalness " + ovalness + ", mean angle " + mean;

            Orbits.Place place = orbits.placeAt(half, ovalness, mean);
            assertThat(orbits.meanAngle(ovalness, place.angle()))
                    .as(input)
                    .isCloseTo(mean, within(mean * 1e-11 + rounding(ovalness, place.angle())));
            assertThat(place.distance())
                    .as(input)
                    .isBetween(
                            orbits.nearest(half, ovalness) * (1 - 1e-15),
                            orbits.farthest(half, ovalness) * (1 + 1e-15));
            assertThat(orbits.placeAt(half, ovalness, -mean))
                    .as(input)
                    .isEqualTo(new Orbits.Place(-place.angle(), place.distance()));
            double later = mean + (Math.PI - mean) * random.nextDouble();
            assertThat(orbits.placeAt(half, ovalness, later).distance())
                    .as(input + ", later " + later)
                    .isGreaterThanOrEqualTo(place.distance() * (1 - 1e-13));

            double angle = Math.PI * (2 * random.nextDouble() - 1);
            assertThat(orbits.placeAt(1, ovalness, orbits.meanAngle(ovalness, angle))
                            .angle())
                    .as("run " + run + ": ovalness " + ovalness + ", angle " + angle)
                    .isCloseTo(angle, within(Math.abs(angle) * 1e-11 + 1e-15));
        }
    }

    /** In turn any ovalness, one close to 1 and one close to 0. */
    private static double randomOvalness(Random random, int run) {
        return switch (run % 3) {
            case 0 -> random.nextDouble();
            case 1 -> Math.min(1 - Math.pow(10, -15.9 * random.nextDouble()), Math.nextDown(1.0));
            default -> 0.999 * Math.pow(10, -18 * random.nextDouble());
        };
    }

    @Test
    void laterTurnsGiveTheSamePlace() {
        Orbits.Place place = orbits.placeAt(1, 0.2056, 1);
        for (int turns : new int[] {-3, 1, 100}) {
            Orbits.Place later = orbits.placeAt(1, 0.2056, 1 + turns * 2 * Math.PI);
            assertThat(later.angle()).isCloseTo(place.angle(), within(1e-12));
            assertThat(later.distance()).isCloseTo(place.distance(), within(1e-12));
            assertThat(orbits.meanAngle(0.2056, place.angle() + turns * 2 * Math.PI))
                    .isCloseTo(1, within(1e-12));
        }
    }

    @Test
    void refusesWhatIsNoOval() {
        for (double bad : new double[] {-0.1, -Double.MIN_VALUE, 1, 1.5}) {
            refusesOvalness(bad);
        }
        for (double bad : NOT_FINITE) {
            refusesOvalness(bad);
            refuses("mean angle must", () -> orbits.placeAt(1, 0.5, bad));
            refuses("angle must", () -> orbits.meanAngle(0.5, bad));
            refusesHalfLength(bad);
        }
        refusesHalfLength(0);
        refusesHalfLength(-1);
        refuses("farthest distance must", () -> orbits.farthest(Double.MAX_VALUE, 0.5));
        refuses("distance must", () -> orbits.placeAt(Double.MAX_VALUE, 0.5, 3));
    }

    /** How far the last digit of the angle alone can move the mean angle: a lot at the far end of a very oval orbit. */
    private static double rounding(double ovalness, double angle) {
        return 2 * Math.ulp(angle) * Math.sqrt((1 + ovalness) / (1 - ovalness));
    }

    private void refusesOvalness(double bad) {
        refuses("ovalness must", () -> orbits.nearest(1, bad));
        refuses("ovalness must", () -> orbits.farthest(1, bad));
        refuses("ovalness must", () -> orbits.placeAt(1, bad, 1));
        refuses("ovalness must", () -> orbits.meanAngle(bad, 1));
    }

    private void refusesHalfLength(double bad) {
        refuses("half-length must", () -> orbits.nearest(bad, 0.5));
        refuses("half-length must", () -> orbits.farthest(bad, 0.5));
        refuses("half-length must", () -> orbits.placeAt(bad, 0.5, 1));
    }

    private static void refuses(String start, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(start);
    }
}
