package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.stream.Stream;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.science.HytaleScale.Basis;
import net.ofatech.sciencecore.domain.science.Unit.Quantity;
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
}
