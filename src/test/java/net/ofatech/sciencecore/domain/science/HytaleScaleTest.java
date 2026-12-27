package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.stream.Stream;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.science.HytaleScale.Basis;
import net.ofatech.sciencecore.domain.science.Unit.Quantity;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class HytaleScaleTest {

    /** Worked out by hand from the units' definitions in Unit.java. */
    @ParameterizedTest
    @MethodSource("workedExamples")
    void matchesHandWorkedExamples(Unit unit, double real, double expected) {
        assertThat(HytaleScale.toGame(unit, real)).isCloseTo(expected, within(1e-10));
    }

    private static Stream<Arguments> workedExamples() {
        return Stream.of(
                Arguments.of(Unit.FOOT, 6, 1.8288),
                Arguments.of(Unit.KILOMETRE_PER_HOUR, 100, 100_000.0 / 3600),
                Arguments.of(Unit.KILOGRAM, 1, 1),
                Arguments.of(Unit.US_GALLON, 1, 3.785412e-3),
                Arguments.of(Unit.CELSIUS, 20, 293.15),
                Arguments.of(Unit.METRE_PER_SECOND, -5, -5),
                Arguments.of(Unit.GRAY_PER_SECOND, 1, 1),
                Arguments.of(Unit.KILOWATT_PER_SQUARE_METRE, 1.361, 1361.0),
                Arguments.of(Unit.AMPERE, 10, 10),
                Arguments.of(Unit.MILLIAMPERE, 100000, 100),
                Arguments.of(Unit.COULOMB, 600, 600),
                Arguments.of(Unit.AMPERE_HOUR, 1, 3600),
                Arguments.of(Unit.VOLT, 100, 100),
                Arguments.of(Unit.KILOVOLT, 1, 1000),
                Arguments.of(Unit.FARAD, 0.01, 0.01),
                Arguments.of(Unit.MICROFARAD, 1000000, 1),
                Arguments.of(Unit.OHM, 10, 10),
                Arguments.of(Unit.KILOHM, 1, 1000),
                Arguments.of(Unit.SIEMENS, 0.1, 0.1),
                Arguments.of(Unit.WEBER, 0.5, 0.5),
                Arguments.of(Unit.TESLA, 0.5, 0.5),
                Arguments.of(Unit.GAUSS, 5000, 0.5),
                Arguments.of(Unit.HENRY, 0.1, 0.1),
                Arguments.of(Unit.NAUTICAL_MILE, 1, 1852.0),
                Arguments.of(Unit.YARD, 1, 0.9144),
                Arguments.of(Unit.PARSEC, 1, 3.085678e16),
                Arguments.of(Unit.OUNCE, 1, 0.02834952),
                Arguments.of(Unit.CARAT, 1, 0.0002),
                Arguments.of(Unit.SHORT_TON, 1, 907.1847),
                Arguments.of(Unit.MILLIGRAM, 1, 1e-6),
                Arguments.of(Unit.MILLISECOND, 1, 1e-3),
                Arguments.of(Unit.YEAR, 1, 31536000.0),
                Arguments.of(Unit.INCH_OF_MERCURY, 1, 3386.389),
                Arguments.of(Unit.MEGAJOULE, 1, 1e6),
                Arguments.of(Unit.ELECTRONVOLT, 1, 1.602176634e-19),
                Arguments.of(Unit.MEGAWATT, 1, 1e6),
                Arguments.of(Unit.METRIC_HORSEPOWER, 1, 735.4988),
                Arguments.of(Unit.GRAM_PER_LITRE, 1, 1.0),
                Arguments.of(Unit.MOLE, 1, 1.0),
                Arguments.of(Unit.KILOMOLE, 1, 1e3),
                Arguments.of(Unit.HERTZ, 1, 1.0),
                Arguments.of(Unit.KILOHERTZ, 1, 1e3),
                Arguments.of(Unit.KATAL, 1, 1.0),
                Arguments.of(Unit.KILOGRAM_METRE_PER_SECOND, 1, 1.0),
                Arguments.of(Unit.JOULE_PER_KELVIN, 1, 1.0),
                Arguments.of(Unit.WATT_PER_METRE_KELVIN, 1, 1.0),
                Arguments.of(Unit.SQUARE_METRE_KELVIN_PER_WATT, 1, 1.0),
                Arguments.of(Unit.CLO, 1, 0.155),
                Arguments.of(Unit.PASCAL_SECOND, 1, 1.0),
                Arguments.of(Unit.POISE, 1, 0.1),
                Arguments.of(Unit.MOLE_PER_CUBIC_METRE, 1, 1.0),
                Arguments.of(Unit.MOLE_PER_LITRE, 1, 1e3),
                Arguments.of(Unit.ONE, 1, 1.0),
                Arguments.of(Unit.PERCENT, 1, 0.01),
                Arguments.of(Unit.PART_PER_MILLION, 1, 1e-6),
                Arguments.of(Unit.BIT, 1, 1.0),
                Arguments.of(Unit.BYTE, 1, 8.0),
                Arguments.of(Unit.KILOBYTE, 1, 8e3),
                Arguments.of(Unit.KIBIBYTE, 1, 8192.0),
                Arguments.of(Unit.MEGABYTE, 1, 8e6),
                Arguments.of(Unit.MEBIBYTE, 1, 8388608.0));
    }

    @ParameterizedTest
    @EnumSource(Unit.class)
    void goesThereAndBackForEveryUnit(Unit unit) {
        double real = switch (unit.quantity()) {
            case TEMPERATURE -> 20;
            case TEMPERATURE_DIFFERENCE,
                    ENERGY,
                    POWER,
                    SPEED,
                    ACCELERATION,
                    VOLUME_FLOW,
                    MASS_FLOW,
                    FORCE,
                    TORQUE,
                    ANGULAR_SPEED,
                    ANGLE,
                    ELECTRIC_CURRENT,
                    ELECTRIC_CHARGE,
                    VOLTAGE,
                    MAGNETIC_FLUX,
                    MAGNETIC_FIELD,
                    MOMENTUM,
                    ANGULAR_ACCELERATION,
                    THERMAL_EXPANSION,
                    ELECTRIC_FIELD,
                    MAGNETIC_FIELD_STRENGTH,
                    CURRENT_DENSITY,
                    CHARGE_DENSITY,
                    CHARGE_PER_AREA,
                    MOLAR_ENERGY -> -3;
            default -> 2;
        };
        assertThatCode(() -> {
                    double game = HytaleScale.toGame(unit, real);
                    assertThat(HytaleScale.toReal(unit, game)).isCloseTo(real, within(1e-9));
                })
                .doesNotThrowAnyException();
    }

    /** Scale agreement: force x length = energy, energy / time = power, mass x acceleration = force. */
    @Test
    void theScalesAgreeWithEachOther() {
        double force = HytaleScale.toGame(Unit.POUND_FORCE, 50);
        double length = HytaleScale.toGame(Unit.FOOT, 10);
        assertThat(force * length).isCloseTo(677.909, within(0.001));
        assertThat(HytaleScale.toGame(Unit.POUND_FORCE_FOOT, 500)).isCloseTo(677.909, within(0.001));

        double energy = HytaleScale.toGame(Unit.KILOWATT_HOUR, 1);
        double time = HytaleScale.toGame(Unit.HOUR, 1);
        assertThat(energy / time).isCloseTo(1000, within(1e-9));
        assertThat(HytaleScale.toGame(Unit.KILOWATT, 1)).isEqualTo(1000);

        double mass = HytaleScale.toGame(Unit.POUND, 150);
        double acceleration = HytaleScale.toGame(Unit.STANDARD_GRAVITY, 1);
        assertThat(mass * acceleration).isCloseTo(667.2333, within(0.001));
        assertThat(HytaleScale.toGame(Unit.POUND_FORCE, 150)).isCloseTo(667.2333, within(0.001));
    }

    @Test
    void refusesWhatCannotBe() {
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.toGame(Unit.METRE, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining(String.valueOf(bad));
            assertThatThrownBy(() -> HytaleScale.toReal(Unit.METRE, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining(String.valueOf(bad));
        }
    }

    @Test
    void refusesOverflowTurningGameValuesBackIntoRealValues() {
        assertThatThrownBy(() -> HytaleScale.toReal(Unit.MILLINEWTON_PER_METRE, Double.MAX_VALUE))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("surface_tension");
    }

    @ParameterizedTest
    @MethodSource("marks")
    void marksEveryQuantity(Quantity quantity, Basis expected) {
        assertThat(HytaleScale.basis(quantity)).isEqualTo(expected);
    }

    private static Stream<Arguments> marks() {
        return Stream.of(
                Arguments.of(Quantity.LENGTH, Basis.HYTALE),
                Arguments.of(Quantity.MASS, Basis.HYTALE),
                Arguments.of(Quantity.TIME, Basis.HYTALE),
                Arguments.of(Quantity.SPEED, Basis.HYTALE),
                Arguments.of(Quantity.ACCELERATION, Basis.HYTALE),
                Arguments.of(Quantity.DENSITY, Basis.HYTALE),
                Arguments.of(Quantity.ANGLE, Basis.HYTALE),
                Arguments.of(Quantity.TEMPERATURE, Basis.MODS),
                Arguments.of(Quantity.TEMPERATURE_DIFFERENCE, Basis.MODS),
                Arguments.of(Quantity.PRESSURE, Basis.MODS),
                Arguments.of(Quantity.ENERGY, Basis.MODS),
                Arguments.of(Quantity.POWER, Basis.MODS),
                Arguments.of(Quantity.ABSORBED_DOSE, Basis.MODS),
                Arguments.of(Quantity.DOSE_EQUIVALENT, Basis.MODS),
                Arguments.of(Quantity.ACTIVITY, Basis.MODS),
                Arguments.of(Quantity.ABSORBED_DOSE_RATE, Basis.MODS),
                Arguments.of(Quantity.DOSE_EQUIVALENT_RATE, Basis.MODS),
                Arguments.of(Quantity.IRRADIANCE, Basis.MODS),
                Arguments.of(Quantity.HEAT_PER_MASS, Basis.MODS),
                Arguments.of(Quantity.VOLUME, Basis.MODS),
                Arguments.of(Quantity.VOLUME_FLOW, Basis.MODS),
                Arguments.of(Quantity.MASS_FLOW, Basis.MODS),
                Arguments.of(Quantity.TORQUE, Basis.MODS),
                Arguments.of(Quantity.ANGULAR_SPEED, Basis.MODS),
                Arguments.of(Quantity.HEAT_CAPACITY, Basis.MODS),
                Arguments.of(Quantity.SPECIFIC_HEAT, Basis.PROPOSED),
                Arguments.of(Quantity.AREA, Basis.PROPOSED),
                Arguments.of(Quantity.FORCE, Basis.PROPOSED),
                Arguments.of(Quantity.SOLID_ANGLE, Basis.PROPOSED),
                Arguments.of(Quantity.LUMINOUS_INTENSITY, Basis.PROPOSED),
                Arguments.of(Quantity.LUMINOUS_FLUX, Basis.PROPOSED),
                Arguments.of(Quantity.ILLUMINANCE, Basis.PROPOSED),
                Arguments.of(Quantity.LUMINANCE, Basis.PROPOSED),
                Arguments.of(Quantity.ELECTRIC_CURRENT, Basis.PROPOSED),
                Arguments.of(Quantity.ELECTRIC_CHARGE, Basis.PROPOSED),
                Arguments.of(Quantity.VOLTAGE, Basis.PROPOSED),
                Arguments.of(Quantity.CAPACITANCE, Basis.PROPOSED),
                Arguments.of(Quantity.RESISTANCE, Basis.PROPOSED),
                Arguments.of(Quantity.CONDUCTANCE, Basis.PROPOSED),
                Arguments.of(Quantity.MAGNETIC_FLUX, Basis.PROPOSED),
                Arguments.of(Quantity.MAGNETIC_FIELD, Basis.PROPOSED),
                Arguments.of(Quantity.INDUCTANCE, Basis.PROPOSED),
                Arguments.of(Quantity.AMOUNT_OF_SUBSTANCE, Basis.PROPOSED),
                Arguments.of(Quantity.FREQUENCY, Basis.PROPOSED),
                Arguments.of(Quantity.CATALYTIC_ACTIVITY, Basis.PROPOSED),
                Arguments.of(Quantity.MOMENTUM, Basis.PROPOSED),
                Arguments.of(Quantity.HEAT_CONDUCTION, Basis.PROPOSED),
                Arguments.of(Quantity.INSULATION, Basis.PROPOSED),
                Arguments.of(Quantity.VISCOSITY, Basis.PROPOSED),
                Arguments.of(Quantity.AMOUNT_CONCENTRATION, Basis.PROPOSED),
                Arguments.of(Quantity.FRACTION, Basis.PROPOSED),
                Arguments.of(Quantity.DATA_SIZE, Basis.PROPOSED),
                Arguments.of(Quantity.ENERGY_DENSITY, Basis.MODS),
                Arguments.of(Quantity.SURFACE_TENSION, Basis.PROPOSED),
                Arguments.of(Quantity.FORCE_PER_LENGTH, Basis.PROPOSED),
                Arguments.of(Quantity.ENERGY_PER_AREA, Basis.PROPOSED),
                Arguments.of(Quantity.KINEMATIC_VISCOSITY, Basis.PROPOSED),
                Arguments.of(Quantity.THERMAL_DIFFUSIVITY, Basis.PROPOSED),
                Arguments.of(Quantity.ANGULAR_ACCELERATION, Basis.PROPOSED),
                Arguments.of(Quantity.MOMENT_OF_INERTIA, Basis.PROPOSED),
                Arguments.of(Quantity.SECOND_MOMENT_OF_AREA, Basis.PROPOSED),
                Arguments.of(Quantity.THERMAL_EXPANSION, Basis.PROPOSED),
                Arguments.of(Quantity.HEAT_TRANSFER, Basis.PROPOSED),
                Arguments.of(Quantity.THERMAL_RESISTANCE, Basis.PROPOSED),
                Arguments.of(Quantity.ELECTRIC_FIELD, Basis.PROPOSED),
                Arguments.of(Quantity.MAGNETIC_FIELD_STRENGTH, Basis.PROPOSED),
                Arguments.of(Quantity.RESISTIVITY, Basis.PROPOSED),
                Arguments.of(Quantity.CONDUCTIVITY, Basis.PROPOSED),
                Arguments.of(Quantity.CURRENT_DENSITY, Basis.PROPOSED),
                Arguments.of(Quantity.CHARGE_DENSITY, Basis.PROPOSED),
                Arguments.of(Quantity.CHARGE_PER_AREA, Basis.PROPOSED),
                Arguments.of(Quantity.PERMITTIVITY, Basis.PROPOSED),
                Arguments.of(Quantity.PERMEABILITY, Basis.PROPOSED),
                Arguments.of(Quantity.MOLAR_MASS, Basis.PROPOSED),
                Arguments.of(Quantity.MOLAR_ENERGY, Basis.PROPOSED),
                Arguments.of(Quantity.MOLAR_HEAT_CAPACITY, Basis.PROPOSED),
                Arguments.of(Quantity.EXPOSURE, Basis.PROPOSED),
                Arguments.of(Quantity.RADIANT_INTENSITY, Basis.PROPOSED),
                Arguments.of(Quantity.RADIANCE, Basis.PROPOSED),
                Arguments.of(Quantity.CATALYTIC_CONCENTRATION, Basis.PROPOSED),
                Arguments.of(Quantity.WAVENUMBER, Basis.PROPOSED),
                Arguments.of(Quantity.SPECIFIC_VOLUME, Basis.PROPOSED),
                Arguments.of(Quantity.MASS_PER_AREA, Basis.PROPOSED),
                Arguments.of(Quantity.MASS_PER_LENGTH, Basis.PROPOSED),
                Arguments.of(Quantity.DISTANCE_PER_VOLUME, Basis.PROPOSED));
    }

    @Test
    void coversEveryQuantityInTheMarksTest() {
        assertThat(marks().map(a -> (Quantity) a.get()[0])).containsExactlyInAnyOrder(Quantity.values());
    }

    @Test
    void calendarFollowsTheWorldsDayLength() {
        assertThat(HytaleScale.calendarSeconds(3600, 2880)).isCloseTo(120, within(1e-12));
        assertThat(HytaleScale.calendarSeconds(8 * 3600, 2880)).isCloseTo(960, within(1e-12));
        assertThat(HytaleScale.calendarSeconds(3600, 5760)).isCloseTo(240, within(1e-12));
        assertThat(HytaleScale.calendarSeconds(86400, 1234)).isCloseTo(1234, within(1e-12));
        assertThat(HytaleScale.calendarSeconds(0, 2880)).isZero();
    }

    @Test
    void calendarRefusesBadNumbers() {
        for (double bad : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.calendarSeconds(3600, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining(String.valueOf(bad));
        }
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.calendarSeconds(bad, 2880))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining(String.valueOf(bad));
        }
    }

    @Test
    void fallingOnTheGroundScalesEarthsGravityToThirtyTwo() {
        assertThat(HytaleScale.fallAcceleration(Constants.STANDARD_GRAVITY)).isCloseTo(32, within(1e-12));
        assertThat(HytaleScale.fallAcceleration(1.62)).isCloseTo(5.2862, within(0.0001));
        assertThat(HytaleScale.fallAcceleration(0)).isZero();
        assertThat(HytaleScale.toGame(Unit.METRE_PER_SECOND_SQUARED, Constants.STANDARD_GRAVITY))
                .isEqualTo(Constants.STANDARD_GRAVITY);
    }

    @Test
    void fallingRefusesBadNumbers() {
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.fallAcceleration(bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining(String.valueOf(bad));
        }
    }

    @Test
    void sunlightAtEarthIsFromNasasFactSheet() {
        assertThat(Constants.SUNLIGHT_AT_EARTH).isEqualTo(1361.0);
    }

    /** Expected numbers are worked out by hand: steps = seconds * rate, rounded up. */
    @Test
    void ticksCountsWholeStepsRoundedUp() {
        assertThat(HytaleScale.ticks(2, 30)).isEqualTo(60);
        assertThat(HytaleScale.ticks(0.01, 30)).isEqualTo(1);
        assertThat(HytaleScale.ticks(0.1 * 3, 30)).isEqualTo(9);
        assertThat(HytaleScale.ticks(0, 30)).isZero();
        assertThat(HytaleScale.ticks(1e-12, 30)).isEqualTo(1);
        assertThat(HytaleScale.ticks(Double.MIN_VALUE, 30)).isEqualTo(1);
        assertThat(HytaleScale.ticks(1.001, 30)).isEqualTo(31);
        assertThat(HytaleScale.ticks(2.5, 20)).isEqualTo(50);
        assertThat(HytaleScale.ticks(0.001, 20)).isEqualTo(1);
        assertThat(HytaleScale.ticks(1.001, 20)).isEqualTo(21);
        assertThat(HytaleScale.ticks(1, 2048)).isEqualTo(2048);
        assertThat(HytaleScale.ticks(0.0001, 2048)).isEqualTo(1);
        assertThat(HytaleScale.ticks(1.0001, 2048)).isEqualTo(2049);
        assertThat(HytaleScale.ticks(1, 1)).isEqualTo(1);
        assertThat(HytaleScale.ticks(1.001, 1)).isEqualTo(2);
        assertThat(HytaleScale.ticks(0, 1)).isZero();
        assertThat(HytaleScale.ticks(0, 2048)).isZero();
    }

    @Test
    void ticksTreatsOnlyNearlyWholeNumbersAsWhole() {
        assertThat(HytaleScale.ticks(1 + 1e-11, 30)).isEqualTo(30);
        assertThat(HytaleScale.ticks(1 + 1e-6, 30)).isEqualTo(31);
        assertThat(HytaleScale.ticks(1 + 1e-11, 1)).isEqualTo(1);
        assertThat(HytaleScale.ticks(1 + 1e-6, 1)).isEqualTo(2);
        assertThat(HytaleScale.ticks(1000.0000001, 1)).isEqualTo(1000);
    }

    @Test
    void ticksRefusesBadNumbers() {
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.ticks(bad, 30))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("seconds")
                    .hasMessageContaining(String.valueOf(bad));
        }
        for (int bad : new int[] {0, -1, 2049}) {
            assertThatThrownBy(() -> HytaleScale.ticks(2, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("rate")
                    .hasMessageContaining(String.valueOf(bad));
        }
        for (double huge : new double[] {1e18, Double.MAX_VALUE}) {
            assertThatThrownBy(() -> HytaleScale.ticks(huge, 2048))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("ticks");
        }
    }

    @Test
    void tickSecondsIsTheWayBackFromSteps() {
        assertThat(HytaleScale.tickSeconds(45, 30)).isCloseTo(1.5, within(1e-12));
        assertThat(HytaleScale.tickSeconds(0, 30)).isZero();
        assertThat(HytaleScale.tickSeconds(1, 1)).isCloseTo(1, within(1e-12));
        assertThat(HytaleScale.tickSeconds(2048, 2048)).isCloseTo(1, within(1e-12));
    }

    @Test
    void stepsGoThereAndBack() {
        for (int rate : new int[] {1, 7, 20, 30, 60, 2048}) {
            for (long tick : new long[] {0, 1, 7, 29, 30, 60, 2048, 12345, 1_000_000, 3_500_000}) {
                assertThat(HytaleScale.ticks(HytaleScale.tickSeconds(tick, rate), rate))
                        .as("rate %d, ticks %d", rate, tick)
                        .isEqualTo(tick);
            }
        }
    }

    @Test
    void tickSecondsRefusesBadNumbers() {
        for (long bad : new long[] {-1, Long.MIN_VALUE}) {
            assertThatThrownBy(() -> HytaleScale.tickSeconds(bad, 30))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("ticks")
                    .hasMessageContaining(String.valueOf(bad));
        }
        for (int bad : new int[] {0, -1, 2049}) {
            assertThatThrownBy(() -> HytaleScale.tickSeconds(45, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("rate")
                    .hasMessageContaining(String.valueOf(bad));
        }
    }

    @Test
    void realSecondsIsTheWayBackFromTheCalendar() {
        assertThat(HytaleScale.realSeconds(120, 2880)).isCloseTo(3600, within(1e-9));
        assertThat(HytaleScale.realSeconds(240, 5760)).isCloseTo(3600, within(1e-9));
        assertThat(HytaleScale.realSeconds(0, 2880)).isZero();
    }

    @Test
    void calendarGoesThereAndBack() {
        for (double cal : new double[] {0.001, 1, 120, 240, 1234.5, 86400}) {
            for (double day : new double[] {1234, 2880, 5760}) {
                assertThat(HytaleScale.calendarSeconds(HytaleScale.realSeconds(cal, day), day))
                        .as("calendar %s, day %s", cal, day)
                        .isCloseTo(cal, within(cal * 1e-9));
            }
        }
    }

    @Test
    void realSecondsRefusesBadNumbers() {
        for (double bad : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.realSeconds(120, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("day seconds")
                    .hasMessageContaining(String.valueOf(bad));
        }
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.realSeconds(bad, 2880))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("calendar seconds")
                    .hasMessageContaining(String.valueOf(bad));
        }
        assertThatThrownBy(() -> HytaleScale.realSeconds(Double.MAX_VALUE, 1e-300))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("real seconds");
    }

    /** 18:12 is 65520, 03:00 is 10800 and 23:00 is 82800 calendar seconds. */
    @Test
    void playedSecondsHandlesDayNightAndMidnight() {
        assertThat(HytaleScale.playedSeconds(65520, 7200, 3456, 1152))
                .isCloseTo(360, within(1e-9)); // 240 of day + 120 of night
        assertThat(HytaleScale.playedSeconds(10800, 7200, 3456, 1152))
                .isCloseTo(264, within(1e-9)); // 216 of night + 48 of day
        assertThat(HytaleScale.playedSeconds(82800, 7200, 3456, 1152))
                .isCloseTo(240, within(1e-9)); // 120 before midnight + 120 after
        assertThat(HytaleScale.playedSeconds(65520, 0, 3456, 1152)).isZero();
    }

    @Test
    void playedSecondsIncludesExactBoundariesAndWholeDays() {
        assertThat(HytaleScale.playedSeconds(17280, 7200, 3456, 1152))
                .isCloseTo(480, within(1e-9)); // sunrise belongs to daytime
        assertThat(HytaleScale.playedSeconds(69120, 7200, 3456, 1152))
                .isCloseTo(240, within(1e-9)); // sunset belongs to night
        assertThat(HytaleScale.playedSeconds(65520, 86400, 3456, 1152))
                .isCloseTo(4608, within(1e-9)); // one whole calendar day
        assertThat(HytaleScale.playedSeconds(65520, 2 * 86400 + 7200, 3456, 1152))
                .isCloseTo(9576, within(1e-9)); // 2 x 4608 + 360
        assertThat(HytaleScale.playedSeconds(0, 86400, 3456, 1152)).isCloseTo(4608, within(1e-9));
    }

    @Test
    void playedSecondsAgreesWithTheAverageAtEqualPace() {
        assertThat(HytaleScale.playedSeconds(65520, 7200, 1728, 1152))
                .isCloseTo(HytaleScale.calendarSeconds(7200, 2880), within(1e-9));
        assertThat(HytaleScale.playedSeconds(65520, 3 * 86400 + 5000, 1728, 1152))
                .isCloseTo(HytaleScale.calendarSeconds(3 * 86400 + 5000, 2880), within(1e-9));
    }

    @Test
    void playedSecondsRefusesBadNumbers() {
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.playedSeconds(bad, 7200, 3456, 1152))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("time of day")
                    .hasMessageContaining(String.valueOf(bad));
            assertThatThrownBy(() -> HytaleScale.playedSeconds(65520, bad, 3456, 1152))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("calendar seconds")
                    .hasMessageContaining(String.valueOf(bad));
        }
        assertThatThrownBy(() -> HytaleScale.playedSeconds(86400, 7200, 3456, 1152))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("time of day")
                .hasMessageContaining("86400");
        for (double bad : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.playedSeconds(65520, 7200, bad, 1152))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("daytime seconds")
                    .hasMessageContaining(String.valueOf(bad));
            assertThatThrownBy(() -> HytaleScale.playedSeconds(65520, 7200, 3456, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("nighttime seconds")
                    .hasMessageContaining(String.valueOf(bad));
        }
        assertThatThrownBy(() -> HytaleScale.playedSeconds(65520, Double.MAX_VALUE, 3456e3, 1152e3))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("played seconds");
    }

    @Test
    void timeAfterIsTheWayBackFromPlayedSeconds() {
        assertThat(HytaleScale.timeAfter(65520, 360, 3456, 1152))
                .isCloseTo(7200, within(1e-9)); // 240 played of day + 120 of night
        assertThat(HytaleScale.timeAfter(65520, 0, 3456, 1152)).isZero();
    }

    @Test
    void timeAfterEndsExactlyOnSunriseOrSunsetAndAcrossDays() {
        assertThat(HytaleScale.timeAfter(65520, 240, 3456, 1152)).isCloseTo(3600, within(1e-9)); // ends at sunset 19:12
        assertThat(HytaleScale.timeAfter(65520, 1392, 3456, 1152))
                .isCloseTo(38160, within(1e-9)); // 240 day + 1152 night, ends at sunrise 04:48
        assertThat(HytaleScale.timeAfter(82800, 696, 3456, 1152)).isCloseTo(20880, within(1e-9)); // 23:00 to sunrise
        assertThat(HytaleScale.timeAfter(65520, 2 * (3456 + 1152) + 360, 3456, 1152))
                .isCloseTo(2 * 86400 + 7200, within(1e-9));
    }

    @Test
    void timeAndPlayedSecondsGoThereAndBack() {
        for (double start : new double[] {0, 10800, 17280, 43200, 65520, 69120, 82800}) {
            for (double calendar : new double[] {0, 1, 7200, 38160, 86400, 180000}) {
                for (double[] lengths : new double[][] {{1728, 1152}, {3456, 1152}, {1000, 3000}}) {
                    double played = HytaleScale.playedSeconds(start, calendar, lengths[0], lengths[1]);
                    double back = HytaleScale.timeAfter(start, played, lengths[0], lengths[1]);
                    assertThat(back)
                            .as("start %s, calendar %s, day %s, night %s", start, calendar, lengths[0], lengths[1])
                            .isCloseTo(calendar, within(calendar * 1e-9 + 1e-9));
                    assertThat(HytaleScale.playedSeconds(start, back, lengths[0], lengths[1]))
                            .as("start %s, played %s", start, played)
                            .isCloseTo(played, within(played * 1e-9 + 1e-9));
                }
            }
        }
    }

    @Test
    void noTimeIsExactlyNoTimeFromAnyStart() {
        for (double start = 0; start < 86400; start += 37.7) {
            assertThat(HytaleScale.timeAfter(start, 0, 1000, 3001))
                    .as("start %s", start)
                    .isZero();
            assertThat(HytaleScale.playedSeconds(start, 0, 1000, 3001))
                    .as("start %s", start)
                    .isZero();
        }
    }

    /** At night 34560 calendar seconds last 1152 played seconds, so 30 to 1. */
    @Test
    void shortTimesKeepTheirPrecision() {
        assertThat(HytaleScale.playedSeconds(82800, 3e-6, 3456, 1152)).isCloseTo(1e-7, within(1e-16));
        assertThat(HytaleScale.timeAfter(82800, 1e-7, 3456, 1152)).isCloseTo(3e-6, within(1e-15));
    }

    /** The longest walks: just under one day, from beside every edge, with even, uneven and extreme day lengths. */
    @Test
    void almostOneDayEndsFromEveryStart() {
        double almostADay = Math.nextDown(86400.0);
        for (double[] lengths : new double[][] {
            {1728, 1152}, {3456, 1152}, {1000, 3001}, {1, 1e17}, {1e17, 1}, {Double.MIN_VALUE, Double.MIN_VALUE}
        }) {
            double almostACycle = Math.nextDown(lengths[0] + lengths[1]);
            for (double edge : new double[] {0, 17280, 43200, 69120, 86400}) {
                for (double start : new double[] {Math.nextDown(edge), edge, Math.nextUp(edge)}) {
                    if (start < 0 || start >= 86400) {
                        continue;
                    }
                    assertThatCode(() -> {
                                HytaleScale.playedSeconds(start, almostADay, lengths[0], lengths[1]);
                                HytaleScale.timeAfter(start, almostACycle, lengths[0], lengths[1]);
                            })
                            .as("start %s, day %s, night %s", start, lengths[0], lengths[1])
                            .doesNotThrowAnyException();
                }
            }
        }
    }

    /** Rounding makes these two walks cross 5 and 6 stretches instead of 4. */
    @Test
    void roundingNeverStopsTheWalk() {
        assertThatCode(() -> assertThat(HytaleScale.timeAfter(
                                17279.99999999999, 109320.93510686593, 90903.96367423366, 18416.97143263228))
                        .isCloseTo(86400, within(1e-6)))
                .doesNotThrowAnyException();
        assertThatCode(() -> HytaleScale.timeAfter(
                        82954.1627018621, 5.931240620453415e-196, 5.931240620453415e-196, 7.75498418330321e-212))
                .doesNotThrowAnyException();
    }

    @Test
    void dayAndNightTooLongTogetherAreRefused() {
        assertThatThrownBy(() -> HytaleScale.playedSeconds(0, 1, Double.MAX_VALUE, Double.MAX_VALUE))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("daytime and nighttime seconds");
        assertThatThrownBy(() -> HytaleScale.timeAfter(0, 1, Double.MAX_VALUE, Double.MAX_VALUE))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("daytime and nighttime seconds");
    }

    @Test
    void timeAfterRefusesBadNumbers() {
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.timeAfter(bad, 360, 3456, 1152))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("time of day")
                    .hasMessageContaining(String.valueOf(bad));
            assertThatThrownBy(() -> HytaleScale.timeAfter(65520, bad, 3456, 1152))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("played seconds")
                    .hasMessageContaining(String.valueOf(bad));
        }
        assertThatThrownBy(() -> HytaleScale.timeAfter(86400, 360, 3456, 1152))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("time of day")
                .hasMessageContaining("86400");
        for (double bad : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.timeAfter(65520, 360, bad, 1152))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("daytime seconds")
                    .hasMessageContaining(String.valueOf(bad));
            assertThatThrownBy(() -> HytaleScale.timeAfter(65520, 360, 3456, bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("nighttime seconds")
                    .hasMessageContaining(String.valueOf(bad));
        }
        assertThatThrownBy(() -> HytaleScale.timeAfter(65520, Double.MAX_VALUE, 3456, 1152))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("calendar seconds");
    }

    @Test
    void realGravityIsTheWayBackFromGroundGravity() {
        assertThat(HytaleScale.realGravity(32)).isCloseTo(9.80665, within(1e-9));
        assertThat(HytaleScale.realGravity(0)).isZero();
        assertThat(HytaleScale.realGravity(12.1059)).isCloseTo(3.71, within(0.001)); // Mars
        for (double real : new double[] {0, 1.62, 3.71, 9.80665}) {
            assertThat(HytaleScale.realGravity(HytaleScale.fallAcceleration(real)))
                    .as("real gravity %s", real)
                    .isCloseTo(real, within(real * 1e-9 + 1e-9));
        }
        for (double blocks : new double[] {0, 5.2862, 12.1059, 32, 1000}) {
            assertThat(HytaleScale.fallAcceleration(HytaleScale.realGravity(blocks)))
                    .as("blocks %s", blocks)
                    .isCloseTo(blocks, within(blocks * 1e-9 + 1e-9));
        }
    }

    @Test
    void realGravityRefusesBadNumbers() {
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> HytaleScale.realGravity(bad))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("blocks")
                    .hasMessageContaining(String.valueOf(bad));
        }
        assertThatThrownBy(() -> HytaleScale.realGravity(Double.MAX_VALUE))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("real gravity");
    }

    @Test
    void liquidVolumeIsTheShareOfTheLiquidsOwnHighestLevel() {
        assertThat(HytaleScale.liquidVolume(4, 8)).isEqualTo(0.5);
        assertThat(HytaleScale.liquidVolume(1, 8)).isEqualTo(0.125);
        assertThat(HytaleScale.liquidVolume(8, 8)).isEqualTo(1);
        assertThat(HytaleScale.liquidVolume(1, 1)).isEqualTo(1); // a source is a full block
        assertThat(HytaleScale.liquidVolume(0, 8)).isZero();
        assertThat(HytaleScale.toReal(Unit.LITRE, HytaleScale.liquidVolume(4, 8)))
                .isCloseTo(500, within(1e-9));
    }

    @Test
    void liquidLevelIsTheWayBackAndIsNotRounded() {
        assertThatCode(() -> HytaleScale.liquidLevel(0, 8)).doesNotThrowAnyException();
        assertThat(HytaleScale.liquidLevel(0.5, 8)).isEqualTo(4);
        assertThat(HytaleScale.liquidLevel(1, 1)).isEqualTo(1);
        assertThat(HytaleScale.liquidLevel(0.3, 8)).isCloseTo(2.4, within(1e-12));
        assertThat(Double.doubleToRawLongBits(HytaleScale.liquidLevel(-0.0, 8))).isZero();
        for (int max : new int[] {1, 3, 8, 100}) {
            for (int level = 0; level <= max; level++) {
                assertThat(HytaleScale.liquidLevel(HytaleScale.liquidVolume(level, max), max))
                        .as("level %d of %d", level, max)
                        .isCloseTo(level, within(1e-9));
            }
        }
    }

    @Test
    void liquidRefusesWhatCannotBe() {
        refuses("level must be 0 or more", () -> HytaleScale.liquidVolume(-1, 8));
        refuses("level must be at most 8", () -> HytaleScale.liquidVolume(9, 8));
        for (int bad : new int[] {0, -1}) {
            refuses("max level must be above 0", () -> HytaleScale.liquidVolume(0, bad));
            refuses("max level must be above 0", () -> HytaleScale.liquidLevel(0, bad));
        }
        for (double bad : new double[] {-0.1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            refuses("volume must", () -> HytaleScale.liquidLevel(bad, 8));
        }
        refuses("volume must be at most 1", () -> HytaleScale.liquidLevel(Math.nextUp(1.0), 8));
    }

    /** By hand: 20 dB is ten times the pressure, and twice is 20 x lg 2 = 6.020599913 dB. */
    @Test
    void soundVolumeIsAChangeInSoundPressure() {
        assertThat(HytaleScale.soundPressureRatio(0)).isEqualTo(1);
        assertThat(HytaleScale.soundPressureRatio(20)).isCloseTo(10, within(1e-12));
        assertThat(HytaleScale.soundPressureRatio(-20)).isCloseTo(0.1, within(1e-12));
        assertThat(HytaleScale.soundPressureRatio(6.020599913279624)).isCloseTo(2, within(1e-12));
        assertThat(HytaleScale.soundVolume(10)).isCloseTo(20, within(1e-12));
        assertThat(HytaleScale.soundVolume(2)).isCloseTo(6.020599913279624, within(1e-12));
        assertThat(HytaleScale.soundVolume(1)).isZero();
    }

    @Test
    void soundVolumeOfMinusOneHundredIsSilenceAsInHytale() {
        assertThat(HytaleScale.soundPressureRatio(-100)).isZero();
        assertThat(HytaleScale.soundPressureRatio(-250)).isZero();
        assertThat(HytaleScale.soundPressureRatio(-99.9)).isCloseTo(1.0115794542598986e-5, within(1e-15));
        assertThat(HytaleScale.soundVolume(0)).isEqualTo(-100);
        assertThat(HytaleScale.soundVolume(1e-9)).isEqualTo(-100);
        assertThat(HytaleScale.soundVolume(1e-4)).isCloseTo(-80, within(1e-9));
    }

    @Test
    void soundPitchIsAChangeInFrequency() {
        assertThat(HytaleScale.frequencyRatio(0)).isEqualTo(1);
        assertThat(HytaleScale.frequencyRatio(12)).isCloseTo(2, within(1e-12));
        assertThat(HytaleScale.frequencyRatio(-12)).isCloseTo(0.5, within(1e-12));
        assertThat(HytaleScale.frequencyRatio(6)).isCloseTo(Math.sqrt(2), within(1e-12));
        assertThat(HytaleScale.soundPitch(2)).isCloseTo(12, within(1e-12));
        assertThat(HytaleScale.soundPitch(0.25)).isCloseTo(-24, within(1e-12));
        assertThat(HytaleScale.soundPitch(1)).isZero();
    }

    @Test
    void soundVolumeAndPitchGoThereAndBack() {
        for (double value : new double[] {-60, -12, -0.5, 0, 3.3, 10, 12}) {
            assertThat(HytaleScale.soundVolume(HytaleScale.soundPressureRatio(value)))
                    .as("volume %s", value)
                    .isCloseTo(value, within(1e-9));
            assertThat(HytaleScale.soundPitch(HytaleScale.frequencyRatio(value)))
                    .as("pitch %s", value)
                    .isCloseTo(value, within(1e-9));
        }
    }

    @Test
    void soundVolumeAndPitchRefuseBadNumbers() {
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            refuses("volume must", () -> HytaleScale.soundPressureRatio(bad));
            refuses("pitch must", () -> HytaleScale.frequencyRatio(bad));
            refuses("pressure ratio must", () -> HytaleScale.soundVolume(bad));
            refuses("frequency ratio must", () -> HytaleScale.soundPitch(bad));
        }
        refuses("pressure ratio must be 0 or more", () -> HytaleScale.soundVolume(-1));
        refuses("frequency ratio must be above 0", () -> HytaleScale.soundPitch(0));
        refuses("frequency ratio must be above 0", () -> HytaleScale.soundPitch(-1));
        refuses("pressure ratio must be a finite number", () -> HytaleScale.soundPressureRatio(1e5));
        refuses("frequency ratio must be a finite number", () -> HytaleScale.frequencyRatio(1e5));
        refuses("frequency ratio must be above 0", () -> HytaleScale.frequencyRatio(-1e5));
    }

    private static void refuses(String message, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith(message);
    }
}
