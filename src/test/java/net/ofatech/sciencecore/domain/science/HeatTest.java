package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Assertions.withinPercentage;

import java.util.Random;
import java.util.function.DoubleSupplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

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

    /**
     * From 0 to 100 degrees Celsius and to steam: 2675.33 international joules a gram, 1.00019 J each, in National Bureau of
     * Standards Research Paper 1229, table 1. One specific heat for the whole way is good to 0.1%.
     */
    @Test
    void makesSteamFromColdWaterAsPublished() {
        assertThat(heat.energyToWarmAndChange(0.001, 4184, 273.15, 373.15, 2_256_680))
                .isCloseTo(2675.33 * 1.00019, withinPercentage(0.1));
    }

    @Test
    void warmsAndThenChangesState() {
        answers(2 * (4000 * 50 + 300_000), () -> heat.energyToWarmAndChange(2, 4000, 250, 300, 300_000));
        answers(600_000, () -> heat.energyToWarmAndChange(2, 4000, 300, 300, 300_000));
        answers(400_000, () -> heat.energyToWarmAndChange(2, 4000, 250, 300, 0));
        answers(4000 * 300, () -> heat.energyToWarmAndChange(1, 4000, 0, 300, 0));
    }

    @Test
    void randomWarmingInTwoStepsIsTheSameAndGoesBackToTheTemperature() {
        Random random = new Random(20261227);
        for (int run = 0; run < 20_000; run++) {
            double mass = Math.pow(10, -6 + 12 * random.nextDouble());
            double specificHeat = Math.pow(10, 1 + 3 * random.nextDouble());
            double from = 1000 * random.nextDouble();
            double changesAt = from + 2000 * random.nextDouble();
            double between = from + (changesAt - from) * random.nextDouble();
            double change = 3e6 * random.nextDouble();
            String input = "run " + run + ": " + mass + " kg, " + specificHeat + " J/(kg K), " + from + " K, " + between
                    + " K, " + changesAt + " K, " + change + " J/kg";

            double all = heat.energyToWarmAndChange(mass, specificHeat, from, changesAt, change);
            double rounding = 1e-14 * mass * (specificHeat * changesAt + change);
            assertThat(heat.energyToWarm(mass, specificHeat, from, between)
                            + heat.energyToWarmAndChange(mass, specificHeat, between, changesAt, change))
                    .as(input)
                    .isCloseTo(all, within(rounding));
            assertThat((all / mass - change) / specificHeat + from)
                    .as(input)
                    .isCloseTo(changesAt, within(1e-14 * (changesAt + change / specificHeat)));
            assertThat(heat.energyToWarmAndChange(2 * mass, specificHeat, from, changesAt, change))
                    .as(input)
                    .isCloseTo(2 * all, within(rounding));
        }
    }

    @Test
    void refusesToWarmAndChangeWhatCannotBe() {
        for (double bad : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            refuses("mass", () -> heat.energyToWarmAndChange(bad, 4000, 250, 300, 1));
            refuses("specific heat", () -> heat.energyToWarmAndChange(1, bad, 250, 300, 1));
        }
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            refuses("from temperature", () -> heat.energyToWarmAndChange(1, 4000, bad, 300, 1));
            refuses("temperature of the change", () -> heat.energyToWarmAndChange(1, 4000, 250, bad, 1));
            refuses("heat of the change", () -> heat.energyToWarmAndChange(1, 4000, 250, 300, bad));
        }
        refuses("temperature of the change", () -> heat.energyToWarmAndChange(1, 4000, 301, 300, 1));
        refuses("energy to warm and change", () -> heat.energyToWarmAndChange(1e300, 1e300, 250, 300, 1));
    }

    @Test
    void wallHeatFollowsTheDifferenceBetweenItsSurfaces() {
        // The wall passes 24 W per kelvin, and its surfaces are 15 K apart.
        answers(360, () -> heat.throughWall(0.75, 8, 0.25, 293, 278));
        answers(-360, () -> heat.throughWall(0.75, 8, 0.25, 278, 293));
        answers(360, () -> heat.throughWall(3, 2, 0.25, 293, 278));
        plainZero(() -> heat.throughWall(Double.MAX_VALUE, 8, 0.25, 293, 293));
    }

    @Test
    void fluidHeatFollowsTheDifferenceBetweenTheSurfaceAndTheFluid() {
        // The surface passes 54 W per kelvin, and the fluid is 12 K away.
        answers(648, () -> heat.intoFluid(13.5, 4, 305, 293));
        answers(-648, () -> heat.intoFluid(13.5, 4, 293, 305));
        answers(648, () -> heat.intoFluid(9, 6, 305, 293));
        plainZero(() -> heat.intoFluid(Double.MAX_VALUE, 4, 293, 293));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.0})
    void zeroHeatFactorsNeverGiveNegativeZero(double zero) {
        plainZero(() -> heat.throughWall(zero, 8, 0.25, 278, 293));
        plainZero(() -> heat.throughWall(0.75, zero, 0.25, 278, 293));
        plainZero(() -> heat.intoFluid(zero, 4, 293, 305));
        plainZero(() -> heat.intoFluid(13.5, zero, 293, 305));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.0})
    void theTwoWallAndFluidTemperaturesMayEachBeAbsoluteZero(double zero) {
        answers(32, () -> heat.throughWall(0.5, 2, 0.25, 8, zero));
        answers(-32, () -> heat.throughWall(0.5, 2, 0.25, zero, 8));
        answers(270, () -> heat.intoFluid(13.5, 4, 5, zero));
        answers(-270, () -> heat.intoFluid(13.5, 4, zero, 5));
        plainZero(() -> heat.throughWall(0.75, 8, 0.25, -0.0, 0.0));
        plainZero(() -> heat.intoFluid(13.5, 4, -0.0, 0.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.0})
    void aWallNeedsPositiveThicknessEvenWithoutFlow(double zero) {
        refuses("thickness", () -> heat.throughWall(0.75, 8, zero, 293, 278));
        refuses("thickness", () -> heat.throughWall(0.75, 8, zero, 293, 293));
        refuses("thickness", () -> heat.throughWall(0.75, 0, zero, 293, 278));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void wallHeatNamesEveryBadInput(double bad) {
        refuses("conductivity", () -> heat.throughWall(bad, 8, 0.25, 293, 278));
        refuses("area", () -> heat.throughWall(0.75, bad, 0.25, 293, 278));
        refuses("thickness", () -> heat.throughWall(0.75, 8, bad, 293, 278));
        refuses("from temperature", () -> heat.throughWall(0.75, 8, 0.25, bad, 278));
        refuses("to temperature", () -> heat.throughWall(0.75, 8, 0.25, 293, bad));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void fluidHeatNamesEveryBadInput(double bad) {
        refuses("coefficient", () -> heat.intoFluid(bad, 4, 305, 293));
        refuses("area", () -> heat.intoFluid(13.5, bad, 305, 293));
        refuses("surface temperature", () -> heat.intoFluid(13.5, 4, bad, 293));
        refuses("fluid temperature", () -> heat.intoFluid(13.5, 4, 305, bad));
    }

    @Test
    void heatRejectsOverflowInEitherDirection() {
        refuses("heat through wall", () -> heat.throughWall(Double.MAX_VALUE, 8, 0.25, 293, 278));
        refuses("heat through wall", () -> heat.throughWall(Double.MAX_VALUE, 8, 0.25, 278, 293));
        refuses("heat into fluid", () -> heat.intoFluid(Double.MAX_VALUE, 4, 305, 293));
        refuses("heat into fluid", () -> heat.intoFluid(Double.MAX_VALUE, 4, 293, 305));
    }

    @ParameterizedTest
    @CsvSource({
        "1e200, 1e200, 1e-200, 1e200", "1e200, 1e-200, 1e200, 1e200", "1e-200, 1e200, 1e200, 1e200",
        "1e-200, 1e-200, 1e200, 1e-200", "1e-200, 1e200, 1e-200, 1e-200", "1e200, 1e-200, 1e-200, 1e-200"
    })
    void extremeFactorsKeepFiniteHeatInEveryOrder(double first, double area, double difference, double expected) {
        answers(expected, () -> heat.throughWall(first, area, 1, difference, 0));
        answers(-expected, () -> heat.throughWall(first, area, 1, 0, difference));
        answers(expected, () -> heat.intoFluid(first, area, difference, 0));
        answers(-expected, () -> heat.intoFluid(first, area, 0, difference));
    }

    @ParameterizedTest
    @CsvSource({
        "1e200, 1e200, 1e-200, 1e200, 1",
        "1e-200, 1e200, 1e200, 1e200, 1",
        "1e200, 1e-200, 1e200, 1e200, 1",
        "1e-200, 1e-200, 1e200, 1e-200, 1",
        "1e200, 1e-200, 1e-200, 1e-200, 1",
        "1e-200, 1e200, 1e-200, 1e-200, 1"
    })
    void extremeThicknessKeepsFiniteWallHeat(
            double conductivity, double area, double difference, double thickness, double expected) {
        answers(expected, () -> heat.throughWall(conductivity, area, thickness, difference, 0));
        answers(-expected, () -> heat.throughWall(conductivity, area, thickness, 0, difference));
    }

    @Test
    void bestEngineReturnsAnUpperBoundAsAShare() {
        // The 360 K gap is three fifths of the hot temperature.
        answers(0.6, () -> heat.bestEngine(600, 240));
        plainZero(() -> heat.bestEngine(300, 300));
    }

    @Test
    void nearlyEqualEngineTemperaturesKeepTheSmallShare() {
        // For the exact double above 600 K, the gap is 1.1368683772161603e-13 K. High-precision ratio:
        // 1.89478062869360013663696829295680636336e-16.
        answers(1.8947806286936001e-16, () -> heat.bestEngine(Math.nextUp(600.0), 600.0));
    }

    @Test
    void theColdSideMayNotBeWarmerEvenByOneStep() {
        refuses("cold temperature", () -> heat.bestEngine(300, 500));
        refuses("cold temperature", () -> heat.bestEngine(300, Math.nextUp(300.0)));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, 0.0, -0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void theEngineNamesEachInvalidTemperature(double bad) {
        refuses("hot temperature", () -> heat.bestEngine(bad, 240));
        refuses("cold temperature", () -> heat.bestEngine(600, bad));
    }

    @Test
    void lengthGrowthIsLengthTimesCoefficientTimesWarming() {
        answers(0.0036, () -> heat.lengthGrowth(10, 0.000012, 30));
        answers(-0.0036, () -> heat.lengthGrowth(10, 0.000012, -30));
        answers(-0.0036, () -> heat.lengthGrowth(10, -0.000012, 30));
        answers(0.0036, () -> heat.lengthGrowth(10, -0.000012, -30));
        for (double zero : new double[] {0, -0.0}) {
            plainZero(() -> heat.lengthGrowth(zero, 0.000012, 30));
            plainZero(() -> heat.lengthGrowth(10, zero, 30));
            plainZero(() -> heat.lengthGrowth(10, 0.000012, zero));
        }
        refuses("length", () -> heat.lengthGrowth(-10, 0.000012, 30));
    }

    /** The coefficient is the one for length; the volume grows three times as fast. */
    @Test
    void volumeGrowthIsVolumeTimesThreeTimesCoefficientTimesWarming() {
        answers(0.00216, () -> heat.volumeGrowth(2, 0.000012, 30));
        answers(-0.00216, () -> heat.volumeGrowth(2, 0.000012, -30));
        answers(-0.00216, () -> heat.volumeGrowth(2, -0.000012, 30));
        for (double zero : new double[] {0, -0.0}) {
            plainZero(() -> heat.volumeGrowth(zero, 0.000012, 30));
            plainZero(() -> heat.volumeGrowth(2, zero, 30));
            plainZero(() -> heat.volumeGrowth(2, 0.000012, zero));
        }
        refuses("volume", () -> heat.volumeGrowth(-2, 0.000012, 30));
    }

    @Test
    void shrinkingByTheWholeLengthOrMoreIsRefused() {
        refuses("length growth", () -> heat.lengthGrowth(10, -0.5, 2));
        refuses("length growth", () -> heat.lengthGrowth(10, -0.5, 3));
        refuses("length growth", () -> heat.lengthGrowth(0, -0.5, 2));
        answers(-9.99, () -> heat.lengthGrowth(10, -0.5, 1.998));
    }

    /** At -0.4 the length share alone would still be fine, but the volume share is -1.2. */
    @Test
    void shrinkingByTheWholeVolumeOrMoreIsRefused() {
        refuses("volume growth", () -> heat.volumeGrowth(2, -0.4, 1));
        refuses("volume growth", () -> heat.volumeGrowth(2, -1.0 / 3, 1));
        refuses("volume growth", () -> heat.volumeGrowth(0, -0.4, 1));
        answers(-1.998, () -> heat.volumeGrowth(2, -0.333, 1));
    }

    @Test
    void growthThatFitsWorksForExtremeInputs() {
        answers(2e100, () -> heat.lengthGrowth(1e200, 2e200, 1e-300));
        answers(2e100, () -> heat.lengthGrowth(1e200, 2e-300, 1e200));
        answers(2e-100, () -> heat.lengthGrowth(1e-200, 2e-200, 1e300));
        answers(2e-100, () -> heat.lengthGrowth(1e300, 2e-200, 1e-200));
        answers(6e100, () -> heat.volumeGrowth(1e200, 2e200, 1e-300));
        answers(6e100, () -> heat.volumeGrowth(1e200, 2e-300, 1e200));
        answers(6e-100, () -> heat.volumeGrowth(1e-200, 2e-200, 1e300));
        answers(6e-100, () -> heat.volumeGrowth(1e300, 2e-200, 1e-200));
        answers(-0.6, () -> heat.volumeGrowth(2, -1e308, 1e-309));
        refuses("length growth", () -> heat.lengthGrowth(1e200, 1e200, 2));
        refuses("volume growth", () -> heat.volumeGrowth(1e200, 1e200, 2));
        refuses("volume growth", () -> heat.volumeGrowth(1e308, 0.5, 2));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void growthInputsMustBeFinite(double bad) {
        refuses("length", () -> heat.lengthGrowth(bad, 0.000012, 30));
        refuses("coefficient", () -> heat.lengthGrowth(10, bad, 30));
        refuses("warming", () -> heat.lengthGrowth(10, 0.000012, bad));
        refuses("volume", () -> heat.volumeGrowth(bad, 0.000012, 30));
        refuses("coefficient", () -> heat.volumeGrowth(2, bad, 30));
        refuses("warming", () -> heat.volumeGrowth(2, 0.000012, bad));
    }

    private static void answers(double expected, DoubleSupplier call) {
        assertThatCode(() -> assertThat(call.getAsDouble()).isCloseTo(expected, within(Math.abs(expected) * 1e-12)))
                .doesNotThrowAnyException();
    }

    private static void plainZero(DoubleSupplier call) {
        assertThatCode(() -> assertThat(Double.doubleToRawLongBits(call.getAsDouble()))
                        .isZero())
                .doesNotThrowAnyException();
    }

    private static void refuses(String name, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " must");
    }
}
