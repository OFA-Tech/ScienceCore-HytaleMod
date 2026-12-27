package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.science.Unit.Quantity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class UnitTest {

    @ParameterizedTest
    @CsvSource({
        "100, CELSIUS, 212, FAHRENHEIT",
        "0, CELSIUS, 273.15, KELVIN",
        "-40, CELSIUS, -40, FAHRENHEIT",
        "1, ATMOSPHERE, 760, MILLIMETRE_OF_MERCURY",
        "1, BAR, 100, KILOPASCAL",
        "1, ATMOSPHERE, 14.69595, PSI",
        "1, KILOWATT_HOUR, 3600, KILOJOULE",
        "1, BTU, 252.164, CALORIE",
        "1, HORSEPOWER, 0.7456999, KILOWATT",
        "1, MILE, 5280, FOOT",
        "1, FOOT, 12, INCH",
        "1, LIGHT_YEAR, 63241.1, ASTRONOMICAL_UNIT",
        "1, TONNE, 2204.62, POUND",
        "1, DAY, 1440, MINUTE",
        "1, DAY, 24, HOUR",
        "1, INCH, 2.54, CENTIMETRE",
        "1, MILE, 1.609344, KILOMETRE",
        "1, KILOMETRE, 1000, METRE",
        "1, ASTRONOMICAL_UNIT, 149597870700, METRE",
        "1, POUND, 453.5924, GRAM",
        "1, POUND, 0.4535924, KILOGRAM",
        "1, HOUR, 3600, SECOND",
        "1, ATMOSPHERE, 101325, PASCAL",
        "1, CALORIE, 4.184, JOULE",
        "1, KILOWATT, 1000, WATT"
    })
    void convertsAsPublished(double value, Unit from, double expected, Unit to) {
        assertThat(from.to(to, value)).isCloseTo(expected, within(Math.abs(expected) * 2e-6 + 1e-9));
        assertThat(to.to(from, expected)).isCloseTo(value, within(Math.abs(value) * 2e-6 + 1e-3));
    }

    @ParameterizedTest
    @EnumSource(Unit.class)
    void goesToSiAndBack(Unit unit) {
        assertThat(unit.fromSi(unit.toSi(12.5))).isCloseTo(12.5, within(1e-9));
    }

    @Test
    void refusesWhatCannotBe() {
        assertThat(Unit.FAHRENHEIT.toSi(-459.67)).isZero();
        assertThatThrownBy(() -> Unit.CELSIUS.toSi(-273.16))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("temperature");
        assertThatThrownBy(() -> Unit.KELVIN.fromSi(-1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Unit.GRAM.toSi(-1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Unit.JOULE.toSi(Double.NaN)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Unit.JOULE.to(Unit.WATT, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("ENERGY")
                .hasMessageContaining("POWER");
    }

    /** NIST Special Publication 330, table 4: Gy and Sv are both J/kg, but not the same thing. Bq is 1/s. */
    @ParameterizedTest
    @CsvSource({"GRAY, Gy", "SIEVERT, Sv", "BECQUEREL, Bq"})
    void theUnitsOfRadiationAreSiUnitsAndNeverMixed(Unit unit, String symbol) {
        assertThat(unit.symbol()).isEqualTo(symbol);
        assertThat(unit.toSi(1)).isEqualTo(1);
        assertThatThrownBy(() -> unit.toSi(-1)).isInstanceOf(DomainException.class);
        for (Unit other : Unit.values()) {
            if (other.quantity() == unit.quantity()) {
                assertThatCode(() -> unit.to(other, 1)).as(other.name()).doesNotThrowAnyException();
            } else {
                assertThatThrownBy(() -> unit.to(other, 1)).as(other.name()).isInstanceOf(DomainException.class);
            }
        }
    }

    @Test
    void energyGivenOffMayBeBelowZero() {
        assertThat(Unit.KILOJOULE.toSi(-2)).isEqualTo(-2000);
    }

    @ParameterizedTest
    @CsvSource({
        "1, KELVIN_DIFFERENCE, 1, CELSIUS_DIFFERENCE",
        "18, FAHRENHEIT_DIFFERENCE, 10, KELVIN_DIFFERENCE",
        "10, KELVIN_DIFFERENCE, 18, FAHRENHEIT_DIFFERENCE",
        "1, KILOJOULE_PER_KILOGRAM_KELVIN, 1000, JOULE_PER_KILOGRAM_KELVIN",
        "1, JOULE_PER_KILOGRAM_KELVIN, 0.001, KILOJOULE_PER_KILOGRAM_KELVIN",
        "1, CALORIE_PER_GRAM_CELSIUS, 4184, JOULE_PER_KILOGRAM_KELVIN",
        "4184, JOULE_PER_KILOGRAM_KELVIN, 1, CALORIE_PER_GRAM_CELSIUS",
        "1, BTU_PER_POUND_FAHRENHEIT, 4186.8, JOULE_PER_KILOGRAM_KELVIN",
        "1, BTU_PER_POUND, 2326, JOULE_PER_KILOGRAM",
        "1, MEGAJOULE_PER_KILOGRAM, 1000, KILOJOULE_PER_KILOGRAM"
    })
    void newUnitsConvertAsPublished(double value, Unit from, double expected, Unit to) {
        assertThat(from.to(to, value)).isCloseTo(expected, within(Math.abs(expected) * 2e-6 + 1e-9));
        assertThat(to.to(from, expected)).isCloseTo(value, within(Math.abs(value) * 2e-6 + 1e-9));
    }

    @ParameterizedTest
    @CsvSource({
        "KELVIN_DIFFERENCE, K",
        "CELSIUS_DIFFERENCE, °C",
        "FAHRENHEIT_DIFFERENCE, °F",
        "JOULE_PER_KILOGRAM_KELVIN, J/(kg·K)",
        "KILOJOULE_PER_KILOGRAM_KELVIN, kJ/(kg·K)",
        "CALORIE_PER_GRAM_CELSIUS, cal/(g·°C)",
        "BTU_PER_POUND_FAHRENHEIT, Btu/(lb·°F)",
        "JOULE_PER_KILOGRAM, J/kg",
        "KILOJOULE_PER_KILOGRAM, kJ/kg",
        "MEGAJOULE_PER_KILOGRAM, MJ/kg",
        "BTU_PER_POUND, Btu/lb"
    })
    void newUnitsHaveTheirSymbols(Unit unit, String symbol) {
        assertThat(unit.symbol()).isEqualTo(symbol);
    }

    @Test
    void aTemperatureDifferenceMayBeBelowZero() {
        assertThat(Unit.KELVIN_DIFFERENCE.toSi(-10)).isEqualTo(-10);
        assertThat(Unit.FAHRENHEIT_DIFFERENCE.toSi(-18)).isCloseTo(-10, within(1e-9));
        assertThat(Unit.KELVIN_DIFFERENCE.fromSi(-10)).isEqualTo(-10);
    }

    @Test
    void temperatureAndItsDifferenceNeverConvert() {
        assertThatThrownBy(() -> Unit.KELVIN.to(Unit.KELVIN_DIFFERENCE, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("TEMPERATURE")
                .hasMessageContaining("TEMPERATURE_DIFFERENCE");
        assertThatThrownBy(() -> Unit.KELVIN_DIFFERENCE.to(Unit.KELVIN, 1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Unit.CELSIUS.to(Unit.FAHRENHEIT_DIFFERENCE, 100))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void specificHeatAndHeatPerMassRefuseBelowZero() {
        assertThatThrownBy(() -> Unit.JOULE_PER_KILOGRAM_KELVIN.toSi(-1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Unit.KILOJOULE_PER_KILOGRAM.toSi(-1)).isInstanceOf(DomainException.class);
    }

    @Test
    void heatPerMassStaysApartFromAbsorbedDose() {
        assertThatThrownBy(() -> Unit.JOULE_PER_KILOGRAM.to(Unit.GRAY, 1))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("HEAT_PER_MASS")
                .hasMessageContaining("ABSORBED_DOSE");
        assertThatThrownBy(() -> Unit.GRAY.to(Unit.JOULE_PER_KILOGRAM, 1)).isInstanceOf(DomainException.class);
    }

    @Test
    void specificHeatStaysApartFromTemperature() {
        assertThatThrownBy(() -> Unit.JOULE_PER_KILOGRAM_KELVIN.to(Unit.KELVIN, 1))
                .isInstanceOf(DomainException.class);
    }

    @ParameterizedTest
    @CsvSource({
        "SQUARE_METRE, AREA, m², 1",
        "SQUARE_CENTIMETRE, AREA, cm², 0.0001",
        "SQUARE_KILOMETRE, AREA, km², 1000000",
        "HECTARE, AREA, ha, 10000",
        "ACRE, AREA, acre, 4046.873",
        "SQUARE_FOOT, AREA, ft², 0.09290304",
        "CUBIC_METRE, VOLUME, m³, 1",
        "LITRE, VOLUME, L, 0.001",
        "MILLILITRE, VOLUME, mL, 0.000001",
        "US_GALLON, VOLUME, US gal, 0.003785412",
        "UK_GALLON, VOLUME, UK gal, 0.00454609",
        "CUBIC_FOOT, VOLUME, ft³, 0.02831685",
        "BARREL, VOLUME, bbl, 0.1589873",
        "METRE_PER_SECOND, SPEED, m/s, 1",
        "KILOMETRE_PER_HOUR, SPEED, km/h, 0.2777777777777778",
        "MILE_PER_HOUR, SPEED, mi/h, 0.44704",
        "KNOT, SPEED, kn, 0.5144444",
        "LIGHT_SPEED, SPEED, c, 299792458",
        "METRE_PER_SECOND_SQUARED, ACCELERATION, m/s², 1",
        "STANDARD_GRAVITY, ACCELERATION, gₙ, 9.80665",
        "KILOGRAM_PER_CUBIC_METRE, DENSITY, kg/m³, 1",
        "GRAM_PER_CUBIC_CENTIMETRE, DENSITY, g/cm³, 1000",
        "POUND_PER_CUBIC_FOOT, DENSITY, lb/ft³, 16.01846",
        "CUBIC_METRE_PER_SECOND, VOLUME_FLOW, m³/s, 1",
        "LITRE_PER_SECOND, VOLUME_FLOW, L/s, 0.001",
        "LITRE_PER_MINUTE, VOLUME_FLOW, L/min, 0.00001666666666666667",
        "CUBIC_FOOT_PER_MINUTE, VOLUME_FLOW, ft³/min, 0.0004719474",
        "KILOGRAM_PER_SECOND, MASS_FLOW, kg/s, 1",
        "TONNE_PER_HOUR, MASS_FLOW, t/h, 0.2777777777777778",
        "NEWTON, FORCE, N, 1",
        "KILONEWTON, FORCE, kN, 1000",
        "KILOGRAM_FORCE, FORCE, kgf, 9.80665",
        "POUND_FORCE, FORCE, lbf, 4.448222",
        "NEWTON_METRE, TORQUE, N·m, 1",
        "POUND_FORCE_FOOT, TORQUE, lbf·ft, 1.355818",
        "RADIAN_PER_SECOND, ANGULAR_SPEED, rad/s, 1",
        "REVOLUTION_PER_MINUTE, ANGULAR_SPEED, rpm, 0.1047197551196598",
        "RADIAN, ANGLE, rad, 1",
        "DEGREE, ANGLE, °, 0.0174532925199433",
        "REVOLUTION, ANGLE, rev, 6.283185307179586"
    })
    void everydayUnitsHaveTheirQuantitySymbolAndFactor(Unit unit, Quantity quantity, String symbol, double factor) {
        assertThat(unit.quantity()).isEqualTo(quantity);
        assertThat(unit.symbol()).isEqualTo(symbol);
        assertThat(unit.toSi(1)).isCloseTo(factor, within(factor * 1e-12));
    }

    @ParameterizedTest
    @CsvSource({
        "MILLIGRAY, ABSORBED_DOSE, mGy, 0.001",
        "RAD, ABSORBED_DOSE, rd, 0.01",
        "MILLISIEVERT, DOSE_EQUIVALENT, mSv, 0.001",
        "REM, DOSE_EQUIVALENT, rem, 0.01",
        "KILOBECQUEREL, ACTIVITY, kBq, 1000",
        "CURIE, ACTIVITY, Ci, 37000000000",
        "GRAY_PER_SECOND, ABSORBED_DOSE_RATE, Gy/s, 1",
        "GRAY_PER_HOUR, ABSORBED_DOSE_RATE, Gy/h, 0.0002777777777777778",
        "SIEVERT_PER_SECOND, DOSE_EQUIVALENT_RATE, Sv/s, 1",
        "MILLISIEVERT_PER_DAY, DOSE_EQUIVALENT_RATE, mSv/d, 0.000000011574074074074074",
        "WATT_PER_SQUARE_METRE, IRRADIANCE, W/m², 1",
        "KILOWATT_PER_SQUARE_METRE, IRRADIANCE, kW/m², 1000",
        "STERADIAN, SOLID_ANGLE, sr, 1",
        "CANDELA, LUMINOUS_INTENSITY, cd, 1",
        "LUMEN, LUMINOUS_FLUX, lm, 1",
        "LUX, ILLUMINANCE, lx, 1",
        "FOOTCANDLE, ILLUMINANCE, fc, 10.76391",
        "CANDELA_PER_SQUARE_METRE, LUMINANCE, cd/m², 1",
        "AMPERE, ELECTRIC_CURRENT, A, 1",
        "MILLIAMPERE, ELECTRIC_CURRENT, mA, 0.001",
        "COULOMB, ELECTRIC_CHARGE, C, 1",
        "AMPERE_HOUR, ELECTRIC_CHARGE, A·h, 3600",
        "VOLT, VOLTAGE, V, 1",
        "KILOVOLT, VOLTAGE, kV, 1000",
        "FARAD, CAPACITANCE, F, 1",
        "MICROFARAD, CAPACITANCE, µF, 0.000001",
        "OHM, RESISTANCE, Ω, 1",
        "KILOHM, RESISTANCE, kΩ, 1000",
        "SIEMENS, CONDUCTANCE, S, 1",
        "WEBER, MAGNETIC_FLUX, Wb, 1",
        "TESLA, MAGNETIC_FIELD, T, 1",
        "GAUSS, MAGNETIC_FIELD, G, 0.0001",
        "HENRY, INDUCTANCE, H, 1",
        "MILLIMETRE, LENGTH, mm, 0.001",
        "YARD, LENGTH, yd, 0.9144",
        "NAUTICAL_MILE, LENGTH, nmi, 1852",
        "PARSEC, LENGTH, pc, 3.085678e16",
        "LIGHT_SECOND, LENGTH, ls, 299792458",
        "LIGHT_MINUTE, LENGTH, lmin, 17987547480",
        "MILLIGRAM, MASS, mg, 0.000001",
        "OUNCE, MASS, oz, 0.02834952",
        "CARAT, MASS, ct, 0.0002",
        "SHORT_TON, MASS, short ton, 907.1847",
        "ATOMIC_MASS_UNIT, MASS, u, 1.66053906892e-27",
        "MILLISECOND, TIME, ms, 0.001",
        "YEAR, TIME, yr, 31536000.0",
        "INCH_OF_MERCURY, PRESSURE, inHg, 3386.389",
        "MEGAJOULE, ENERGY, MJ, 1000000.0",
        "ELECTRONVOLT, ENERGY, eV, 1.602176634e-19",
        "MEGAWATT, POWER, MW, 1000000.0",
        "METRIC_HORSEPOWER, POWER, hp (metric), 735.4988",
        "GRAM_PER_LITRE, DENSITY, g/L, 1",
        "MOLE, AMOUNT_OF_SUBSTANCE, mol, 1",
        "KILOMOLE, AMOUNT_OF_SUBSTANCE, kmol, 1000.0",
        "HERTZ, FREQUENCY, Hz, 1",
        "KILOHERTZ, FREQUENCY, kHz, 1000.0",
        "KATAL, CATALYTIC_ACTIVITY, kat, 1",
        "KILOGRAM_METRE_PER_SECOND, MOMENTUM, kg·m/s, 1",
        "JOULE_PER_KELVIN, HEAT_CAPACITY, J/K, 1",
        "WATT_PER_METRE_KELVIN, HEAT_CONDUCTION, W/(m·K), 1",
        "SQUARE_METRE_KELVIN_PER_WATT, INSULATION, m²·K/W, 1",
        "CLO, INSULATION, clo, 0.155",
        "PASCAL_SECOND, VISCOSITY, Pa·s, 1",
        "POISE, VISCOSITY, P, 0.1",
        "MOLE_PER_CUBIC_METRE, AMOUNT_CONCENTRATION, mol/m³, 1",
        "MOLE_PER_LITRE, AMOUNT_CONCENTRATION, mol/L, 1000.0",
        "ONE, FRACTION, 1, 1",
        "PERCENT, FRACTION, %, 0.01",
        "PART_PER_MILLION, FRACTION, ppm, 0.000001",
        "BIT, DATA_SIZE, bit, 1",
        "BYTE, DATA_SIZE, B, 8",
        "KILOBYTE, DATA_SIZE, kB, 8000.0",
        "KIBIBYTE, DATA_SIZE, KiB, 8192.0",
        "MEGABYTE, DATA_SIZE, MB, 8000000.0",
        "MEBIBYTE, DATA_SIZE, MiB, 8388608.0"
    })
    void newUnitsHaveTheirQuantitySymbolAndFactor(Unit unit, Quantity quantity, String symbol, double factor) {
        assertThat(unit.quantity()).isEqualTo(quantity);
        assertThat(unit.symbol()).isEqualTo(symbol);
        assertThat(unit.toSi(1)).isCloseTo(factor, within(factor * 1e-12));
    }

    @ParameterizedTest
    @EnumSource(Quantity.class)
    void eachQuantityAppliesItsSignRule(Quantity quantity) {
        var signed = EnumSet.of(
                Quantity.ENERGY,
                Quantity.POWER,
                Quantity.TEMPERATURE_DIFFERENCE,
                Quantity.SPEED,
                Quantity.ACCELERATION,
                Quantity.VOLUME_FLOW,
                Quantity.MASS_FLOW,
                Quantity.FORCE,
                Quantity.TORQUE,
                Quantity.ANGULAR_SPEED,
                Quantity.ANGLE,
                Quantity.ELECTRIC_CURRENT,
                Quantity.ELECTRIC_CHARGE,
                Quantity.VOLTAGE,
                Quantity.MAGNETIC_FLUX,
                Quantity.MAGNETIC_FIELD,
                Quantity.MOMENTUM,
                Quantity.ANGULAR_ACCELERATION,
                Quantity.THERMAL_EXPANSION,
                Quantity.ELECTRIC_FIELD,
                Quantity.MAGNETIC_FIELD_STRENGTH,
                Quantity.CURRENT_DENSITY,
                Quantity.CHARGE_DENSITY,
                Quantity.CHARGE_PER_AREA,
                Quantity.MOLAR_ENERGY);
        var nonnegative = EnumSet.of(
                Quantity.TEMPERATURE,
                Quantity.PRESSURE,
                Quantity.LENGTH,
                Quantity.MASS,
                Quantity.TIME,
                Quantity.ABSORBED_DOSE,
                Quantity.DOSE_EQUIVALENT,
                Quantity.ACTIVITY,
                Quantity.ABSORBED_DOSE_RATE,
                Quantity.DOSE_EQUIVALENT_RATE,
                Quantity.IRRADIANCE,
                Quantity.SPECIFIC_HEAT,
                Quantity.HEAT_PER_MASS,
                Quantity.SOLID_ANGLE,
                Quantity.LUMINOUS_INTENSITY,
                Quantity.LUMINOUS_FLUX,
                Quantity.ILLUMINANCE,
                Quantity.LUMINANCE,
                Quantity.AREA,
                Quantity.VOLUME,
                Quantity.DENSITY,
                Quantity.CAPACITANCE,
                Quantity.RESISTANCE,
                Quantity.CONDUCTANCE,
                Quantity.INDUCTANCE,
                Quantity.AMOUNT_OF_SUBSTANCE,
                Quantity.FREQUENCY,
                Quantity.CATALYTIC_ACTIVITY,
                Quantity.HEAT_CAPACITY,
                Quantity.HEAT_CONDUCTION,
                Quantity.INSULATION,
                Quantity.VISCOSITY,
                Quantity.AMOUNT_CONCENTRATION,
                Quantity.FRACTION,
                Quantity.DATA_SIZE,
                Quantity.ENERGY_DENSITY,
                Quantity.SURFACE_TENSION,
                Quantity.FORCE_PER_LENGTH,
                Quantity.ENERGY_PER_AREA,
                Quantity.KINEMATIC_VISCOSITY,
                Quantity.THERMAL_DIFFUSIVITY,
                Quantity.MOMENT_OF_INERTIA,
                Quantity.SECOND_MOMENT_OF_AREA,
                Quantity.HEAT_TRANSFER,
                Quantity.THERMAL_RESISTANCE,
                Quantity.RESISTIVITY,
                Quantity.CONDUCTIVITY,
                Quantity.PERMITTIVITY,
                Quantity.PERMEABILITY,
                Quantity.MOLAR_MASS,
                Quantity.MOLAR_HEAT_CAPACITY,
                Quantity.EXPOSURE,
                Quantity.RADIANT_INTENSITY,
                Quantity.RADIANCE,
                Quantity.CATALYTIC_CONCENTRATION,
                Quantity.WAVENUMBER,
                Quantity.SPECIFIC_VOLUME,
                Quantity.MASS_PER_AREA,
                Quantity.MASS_PER_LENGTH,
                Quantity.DISTANCE_PER_VOLUME);
        assertThat(signed.contains(quantity) ^ nonnegative.contains(quantity))
                .as("%s belongs in exactly one sign list", quantity)
                .isTrue();

        Unit si = Arrays.stream(Unit.values())
                .filter(unit -> unit.quantity() == quantity)
                .findFirst()
                .orElseThrow();
        assertThat(si.toSi(0)).isZero();
        assertThat(si.fromSi(0)).isZero();
        if (signed.contains(quantity)) {
            assertThatCode(() -> {
                        assertThat(si.toSi(-1)).isEqualTo(-1);
                        assertThat(si.fromSi(-1)).isEqualTo(-1);
                    })
                    .doesNotThrowAnyException();
        } else {
            assertThatThrownBy(() -> si.toSi(-1)).isInstanceOf(DomainException.class);
            assertThatThrownBy(() -> si.fromSi(-1)).isInstanceOf(DomainException.class);
        }
    }

    @ParameterizedTest
    @EnumSource(Unit.class)
    void refusesNonFiniteValues(Unit unit) {
        String quantity = unit.quantity().name().toLowerCase(Locale.ROOT);
        for (double value : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> unit.toSi(value))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith(quantity);
            assertThatThrownBy(() -> unit.fromSi(value))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith(quantity);
            assertThatThrownBy(() -> unit.to(unit, value))
                    .isInstanceOf(DomainException.class)
                    .hasMessageStartingWith(quantity);
        }
    }

    @ParameterizedTest
    @CsvSource({
        "NEWTON_METRE, JOULE",
        "RADIAN_PER_SECOND, BECQUEREL",
        "CUBIC_METRE, KILOGRAM",
        "KILOGRAM_PER_CUBIC_METRE, KILOGRAM",
        "METRE_PER_SECOND, METRE_PER_SECOND_SQUARED"
    })
    void refusesEverydayUnitsOfDifferentQuantities(Unit first, Unit second) {
        assertThatThrownBy(() -> first.to(second, 1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> second.to(first, 1)).isInstanceOf(DomainException.class);
    }

    @ParameterizedTest
    @EnumSource(Unit.class)
    void refusesEveryUnitOfAnotherKind(Unit unit) {
        for (Unit other : Unit.values()) {
            if (other.quantity() != unit.quantity()) {
                assertThatThrownBy(() -> unit.to(other, 1)).as(other.name()).isInstanceOf(DomainException.class);
            }
        }
    }

    @Test
    void forceTimesLengthHasTheSameNumberAsTorque() {
        double joules = Unit.POUND_FORCE.toSi(1) * Unit.FOOT.toSi(1);
        assertThat(joules).isCloseTo(Unit.POUND_FORCE_FOOT.toSi(1), within(joules * 1e-7));
    }

    @Test
    void oneHundredKilometresPerHourInMetresPerSecond() {
        assertThat(Unit.KILOMETRE_PER_HOUR.to(Unit.METRE_PER_SECOND, 100)).isCloseTo(27.7778, within(0.00005));
    }

    @Test
    void oneRpmGivesTwoPiRadiansInSixtySeconds() {
        assertThat(Unit.REVOLUTION_PER_MINUTE.toSi(1) * 60).isCloseTo(2 * Math.PI, within(1e-12));
    }

    @Test
    void petroleumBarrelIsFortyTwoUsGallonsWithinRounding() {
        assertThat(Unit.BARREL.to(Unit.US_GALLON, 1)).isCloseTo(42, within(42e-6));
    }

    @Test
    void thirtyRadIsZeroPointThreeGray() {
        assertThat(Unit.RAD.to(Unit.GRAY, 30)).isCloseTo(0.3, within(1e-9));
    }

    @Test
    void oneRemIsTenMillisievert() {
        assertThat(Unit.REM.to(Unit.MILLISIEVERT, 1)).isCloseTo(10, within(1e-9));
    }

    @Test
    void atomicMassUnitRoundTripsAndMatchesNist() {
        assertThat(Unit.ATOMIC_MASS_UNIT.quantity()).isEqualTo(Unit.Quantity.MASS);
        assertThat(Unit.ATOMIC_MASS_UNIT.symbol()).isEqualTo("u");
        assertThat(Unit.ATOMIC_MASS_UNIT.toSi(1)).isEqualTo(1.66053906892e-27);
        assertThat(Unit.ATOMIC_MASS_UNIT.fromSi(1.66053906892e-27)).isEqualTo(1);
    }

    @Test
    void oneMicrocurieIsThirtySevenThousandBecquerel() {
        assertThat(Unit.CURIE.to(Unit.BECQUEREL, 0.000001)).isCloseTo(37000, within(1e-6));
    }

    @Test
    void zeroPointOneGrayPerHourForTenHoursIsOneGray() {
        double gray = Unit.GRAY_PER_HOUR.toSi(0.1) * 10 * Unit.HOUR.toSi(1);
        assertThat(gray).isCloseTo(1.0, within(1e-9));
    }

    @Test
    void zeroPointSixSevenMillisievertPerDayForThreeHundredSixtyFiveDays() {
        double sievert = Unit.MILLISIEVERT_PER_DAY.toSi(0.67) * 365 * Unit.DAY.toSi(1);
        assertThat(Unit.MILLISIEVERT.fromSi(sievert)).isCloseTo(244.55, within(1e-6));
    }

    @Test
    void oneHundredLumenOnTwoSquareMetresIsFiftyLux() {
        double lx = Unit.LUX.fromSi(Unit.LUMEN.toSi(100) / Unit.SQUARE_METRE.toSi(2));
        assertThat(lx).isCloseTo(50, within(1e-9));
    }

    @Test
    void tenCandelaFromTwoMetresIsTwoPointFiveLux() {
        double lx = Unit.LUX.fromSi(Unit.CANDELA.toSi(10) / (2 * 2));
        assertThat(lx).isCloseTo(2.5, within(1e-9));
    }

    @Test
    void oneCandelaInAllDirectionsIsAboutTwelvePointFiveSixSixLumen() {
        double lm = Unit.LUMEN.fromSi(Unit.CANDELA.toSi(1) * 4 * Math.PI);
        assertThat(lm).isCloseTo(12.566, within(0.001));
    }

    @Test
    void oneFootcandleIsOneLumenOnOneSquareFootWithinRounding() {
        double fc = Unit.FOOTCANDLE.fromSi(Unit.LUMEN.toSi(1) / Unit.SQUARE_FOOT.toSi(1));
        assertThat(fc).isCloseTo(1, within(1e-6));
    }

    @Test
    void onePointThreeSixOneKilowattPerSquareMetreIsSunlightAtEarth() {
        assertThat(Unit.KILOWATT_PER_SQUARE_METRE.to(Unit.WATT_PER_SQUARE_METRE, 1.361))
                .isCloseTo(Constants.SUNLIGHT_AT_EARTH, within(1e-9));
    }

    @Test
    void oneThousandWattAtOneHundredVoltIsTenAmpere() {
        assertThat(Unit.AMPERE.fromSi(Unit.WATT.toSi(1000) / Unit.VOLT.toSi(100)))
                .isCloseTo(10, within(1e-9));
    }

    @Test
    void tenAmpereForSixtySecondsIsSixHundredCoulomb() {
        assertThat(Unit.COULOMB.fromSi(Unit.AMPERE.toSi(10) * Unit.SECOND.toSi(60)))
                .isCloseTo(600, within(1e-9));
    }

    @Test
    void oneAmpereHourIsThreeThousandSixHundredCoulomb() {
        assertThat(Unit.COULOMB.fromSi(Unit.AMPERE_HOUR.toSi(1))).isCloseTo(3600, within(1e-9));
    }

    @Test
    void oneCoulombAtOneHundredVoltIsZeroPointZeroOneFarad() {
        assertThat(Unit.FARAD.fromSi(Unit.COULOMB.toSi(1) / Unit.VOLT.toSi(100)))
                .isCloseTo(0.01, within(1e-9));
    }

    @Test
    void oneHundredVoltAtTenAmpereIsTenOhm() {
        assertThat(Unit.OHM.fromSi(Unit.VOLT.toSi(100) / Unit.AMPERE.toSi(10))).isCloseTo(10, within(1e-9));
    }

    @Test
    void tenOhmIsZeroPointOneSiemens() {
        assertThat(Unit.SIEMENS.fromSi(1 / Unit.OHM.toSi(10))).isCloseTo(0.1, within(1e-9));
    }

    @Test
    void zeroPointFiveTeslaThroughOneSquareMetreIsZeroPointFiveWeber() {
        assertThat(Unit.WEBER.fromSi(Unit.TESLA.toSi(0.5) * Unit.SQUARE_METRE.toSi(1)))
                .isCloseTo(0.5, within(1e-9));
    }

    @Test
    void fiveThousandGaussIsZeroPointFiveTesla() {
        assertThat(Unit.TESLA.fromSi(Unit.GAUSS.toSi(5000))).isCloseTo(0.5, within(1e-9));
    }

    @Test
    void oneWeberAtTenAmpereIsZeroPointOneHenry() {
        assertThat(Unit.HENRY.fromSi(Unit.WEBER.toSi(1) / Unit.AMPERE.toSi(10))).isCloseTo(0.1, within(1e-9));
    }

    @Test
    void oneHundredVoltTenAmpereThreeThousandSixHundredSecondsIsOneKilowattHour() {
        assertThat(Unit.KILOWATT_HOUR.fromSi(Unit.VOLT.toSi(100) * Unit.AMPERE.toSi(10) * Unit.SECOND.toSi(3600)))
                .isCloseTo(1, within(1e-9));
    }

    /** Worked examples through toSi/fromSi or to, hand-typed from the unit definitions. */
    @Test
    void workedUnitConversions() {
        assertThat(Unit.NAUTICAL_MILE.to(Unit.KILOMETRE, 1)).isCloseTo(1.852, within(1e-9));
        assertThat(Unit.YARD.to(Unit.FOOT, 1)).isEqualTo(3);
        assertThat(Unit.POUND.to(Unit.OUNCE, 1)).isCloseTo(16, within(16e-6));
        assertThat(Unit.CARAT.to(Unit.GRAM, 5)).isCloseTo(1, within(1e-9));
        assertThat(Unit.SHORT_TON.to(Unit.POUND, 1)).isCloseTo(2000, within(2000e-6));
        assertThat(Unit.YEAR.to(Unit.DAY, 1)).isEqualTo(365);
        assertThat(Unit.INCH_OF_MERCURY.to(Unit.ATMOSPHERE, 29.92)).isCloseTo(1, within(1e-4));
        assertThat(Unit.MEGAJOULE.to(Unit.KILOWATT_HOUR, 3.6)).isCloseTo(1, within(1e-9));
        assertThat(Unit.MEGAWATT.to(Unit.KILOWATT, 1)).isCloseTo(1000, within(1e-9));
        assertThat(Unit.GRAM_PER_LITRE.to(Unit.GRAM_PER_CUBIC_CENTIMETRE, 1)).isCloseTo(0.001, within(1e-12));
        assertThat(Unit.MOLE_PER_LITRE.to(Unit.MOLE_PER_CUBIC_METRE, 1)).isCloseTo(1000, within(1e-9));
        assertThat(Unit.POISE.to(Unit.PASCAL_SECOND, 10)).isCloseTo(1, within(1e-9));
        assertThat(Unit.PERCENT.to(Unit.ONE, 50)).isCloseTo(0.5, within(1e-12));
        assertThat(Unit.PERCENT.to(Unit.PART_PER_MILLION, 1)).isCloseTo(10000, within(1e-9));
        assertThat(Unit.MEBIBYTE.to(Unit.BYTE, 1)).isEqualTo(1048576);
        assertThat(Unit.KIBIBYTE.to(Unit.KILOBYTE, 1)).isCloseTo(1.024, within(1e-9));
        assertThat(Unit.PARSEC.to(Unit.LIGHT_YEAR, 1)).isCloseTo(3.26, within(0.01));
    }

    /** Worked examples of quantities built from units, hand-typed from the unit definitions. */
    @Test
    void workedQuantityExamples() {
        assertThat(Unit.KILOGRAM.toSi(68) * Unit.METRE_PER_SECOND.toSi(7)).isEqualTo(476);
        assertThat(Unit.KILOGRAM_METRE_PER_SECOND.toSi(476)).isEqualTo(476);
        assertThat(Unit.JOULE_PER_KELVIN.toSi(200) * Unit.KELVIN_DIFFERENCE.toSi(10))
                .isEqualTo(2000);
        assertThat(Unit.WATT_PER_METRE_KELVIN.toSi(1)
                        * Unit.SQUARE_METRE.toSi(1)
                        * Unit.KELVIN_DIFFERENCE.toSi(10)
                        / Unit.METRE.toSi(1))
                .isEqualTo(10);
        assertThat(Unit.KELVIN_DIFFERENCE.toSi(10) / Unit.CLO.toSi(1)).isCloseTo(64.5, within(0.1));
        assertThat(Unit.MOLE.fromSi(Unit.MOLE_PER_LITRE.toSi(1) * Unit.CUBIC_METRE.toSi(1)))
                .isEqualTo(1000);
        assertThat(Unit.KATAL.fromSi(Unit.MOLE.toSi(1) / Unit.SECOND.toSi(1))).isEqualTo(1);
        assertThat(Unit.HERTZ.toSi(30)).isEqualTo(30);
    }

    @ParameterizedTest
    @CsvSource({
        "JOULE_PER_CUBIC_METRE, ENERGY_DENSITY, J/m³, 1, 0",
        "MEGAJOULE_PER_LITRE, ENERGY_DENSITY, MJ/L, 1e9, 0",
        "BTU_PER_CUBIC_FOOT, ENERGY_DENSITY, Btu/ft³, 3.725895e4, 0.005",
        "NEWTON_PER_METRE, SURFACE_TENSION, N/m, 1, 0",
        "MILLINEWTON_PER_METRE, SURFACE_TENSION, mN/m, 1e-3, 0",
        "KILONEWTON_PER_METRE, FORCE_PER_LENGTH, kN/m, 1e3, 0",
        "POUND_FORCE_PER_FOOT, FORCE_PER_LENGTH, lbf/ft, 1.459390e1, 0.000005",
        "JOULE_PER_SQUARE_METRE, ENERGY_PER_AREA, J/m², 1, 0",
        "LANGLEY, ENERGY_PER_AREA, Ly, 4.184e4, 0",
        "SQUARE_METRE_PER_SECOND, KINEMATIC_VISCOSITY, m²/s, 1, 0",
        "STOKES, KINEMATIC_VISCOSITY, St, 1e-4, 0",
        "CENTISTOKES, KINEMATIC_VISCOSITY, cSt, 1e-6, 0",
        "SQUARE_MILLIMETRE_PER_SECOND, THERMAL_DIFFUSIVITY, mm²/s, 1e-6, 0",
        "SQUARE_FOOT_PER_HOUR, THERMAL_DIFFUSIVITY, ft²/h, 2.58064e-5, 0",
        "RADIAN_PER_SECOND_SQUARED, ANGULAR_ACCELERATION, rad/s², 1, 0",
        "DEGREE_PER_SECOND_SQUARED, ANGULAR_ACCELERATION, °/s², 1.745329e-2, 0.000000005",
        "KILOGRAM_SQUARE_METRE, MOMENT_OF_INERTIA, kg·m², 1, 0",
        "POUND_SQUARE_FOOT, MOMENT_OF_INERTIA, lb·ft², 4.214011e-2, 0.000000005",
        "METRE_TO_THE_FOURTH, SECOND_MOMENT_OF_AREA, m⁴, 1, 0",
        "INCH_TO_THE_FOURTH, SECOND_MOMENT_OF_AREA, in⁴, 4.162314e-7, 0.00000000000005",
        "PER_KELVIN, THERMAL_EXPANSION, K⁻¹, 1, 0",
        "MICROMETRE_PER_METRE_KELVIN, THERMAL_EXPANSION, µm/(m·K), 1e-6, 0",
        "PER_DEGREE_FAHRENHEIT, THERMAL_EXPANSION, °F⁻¹, 1.8, 0",
        "WATT_PER_SQUARE_METRE_KELVIN, HEAT_TRANSFER, W/(m²·K), 1, 0",
        "BTU_PER_HOUR_SQUARE_FOOT_FAHRENHEIT, HEAT_TRANSFER, Btu/(h·ft²·°F), 5.678263, 0",
        "KELVIN_PER_WATT, THERMAL_RESISTANCE, K/W, 1, 0",
        "FAHRENHEIT_HOUR_PER_BTU, THERMAL_RESISTANCE, °F·h/Btu, 1.895634, 0.0000005",
        "VOLT_PER_METRE, ELECTRIC_FIELD, V/m, 1, 0",
        "KILOVOLT_PER_METRE, ELECTRIC_FIELD, kV/m, 1e3, 0",
        "AMPERE_PER_METRE, MAGNETIC_FIELD_STRENGTH, A/m, 1, 0",
        "OERSTED, MAGNETIC_FIELD_STRENGTH, Oe, 7.957747e1, 0",
        "OHM_METRE, RESISTIVITY, Ω·m, 1, 0",
        "OHM_CENTIMETRE, RESISTIVITY, Ω·cm, 1e-2, 0",
        "SIEMENS_PER_METRE, CONDUCTIVITY, S/m, 1, 0",
        "SIEMENS_PER_CENTIMETRE, CONDUCTIVITY, S/cm, 1e2, 0",
        "AMPERE_PER_SQUARE_METRE, CURRENT_DENSITY, A/m², 1, 0",
        "AMPERE_PER_SQUARE_MILLIMETRE, CURRENT_DENSITY, A/mm², 1e6, 0",
        "COULOMB_PER_CUBIC_METRE, CHARGE_DENSITY, C/m³, 1, 0",
        "COULOMB_PER_SQUARE_METRE, CHARGE_PER_AREA, C/m², 1, 0",
        "FARAD_PER_METRE, PERMITTIVITY, F/m, 1, 0",
        "HENRY_PER_METRE, PERMEABILITY, H/m, 1, 0",
        "KILOGRAM_PER_MOLE, MOLAR_MASS, kg/mol, 1, 0",
        "GRAM_PER_MOLE, MOLAR_MASS, g/mol, 1e-3, 0",
        "JOULE_PER_MOLE, MOLAR_ENERGY, J/mol, 1, 0",
        "KILOJOULE_PER_MOLE, MOLAR_ENERGY, kJ/mol, 1e3, 0",
        "KILOCALORIE_PER_MOLE, MOLAR_ENERGY, kcal/mol, 4184, 0",
        "JOULE_PER_MOLE_KELVIN, MOLAR_HEAT_CAPACITY, J/(mol·K), 1, 0",
        "COULOMB_PER_KILOGRAM, EXPOSURE, C/kg, 1, 0",
        "ROENTGEN, EXPOSURE, R, 2.58e-4, 0",
        "WATT_PER_STERADIAN, RADIANT_INTENSITY, W/sr, 1, 0",
        "WATT_PER_SQUARE_METRE_STERADIAN, RADIANCE, W/(m²·sr), 1, 0",
        "KATAL_PER_CUBIC_METRE, CATALYTIC_CONCENTRATION, kat/m³, 1, 0",
        "PER_METRE, WAVENUMBER, m⁻¹, 1, 0",
        "PER_CENTIMETRE, WAVENUMBER, cm⁻¹, 1e2, 0",
        "CUBIC_METRE_PER_KILOGRAM, SPECIFIC_VOLUME, m³/kg, 1, 0",
        "LITRE_PER_KILOGRAM, SPECIFIC_VOLUME, L/kg, 1e-3, 0",
        "KILOGRAM_PER_SQUARE_METRE, MASS_PER_AREA, kg/m², 1, 0",
        "GRAM_PER_SQUARE_METRE, MASS_PER_AREA, g/m², 1e-3, 0",
        "POUND_PER_SQUARE_FOOT, MASS_PER_AREA, lb/ft², 4.882428, 0.0000005",
        "KILOGRAM_PER_METRE, MASS_PER_LENGTH, kg/m, 1, 0",
        "TEX, MASS_PER_LENGTH, tex, 1e-6, 0",
        "POUND_PER_FOOT, MASS_PER_LENGTH, lb/ft, 1.488164, 0.0000005",
        "KILOMETRE_PER_LITRE, DISTANCE_PER_VOLUME, km/L, 1e6, 0",
        "MILE_PER_US_GALLON, DISTANCE_PER_VOLUME, mpg US, 4.251437e5, 0.05"
    })
    void engineeringUnitsHaveTheirQuantitySymbolAndFactor(
            Unit unit, Quantity quantity, String symbol, double factor, double rounding) {
        assertThat(unit.quantity()).isEqualTo(quantity);
        assertThat(unit.symbol()).isEqualTo(symbol);
        assertThat(unit.toSi(1)).isCloseTo(factor, within(Math.max(rounding, Math.ulp(factor))));
        assertThat(unit.fromSi(factor))
                .isCloseTo(1, within(Math.max(rounding / (factor - rounding), 2 * Math.ulp(1.0))));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "Fuel with 6 MJ in 2 L gives 3 MJ/L, MEGAJOULE_PER_LITRE, 3, 3E+9, 0",
        "A surface pulls with 40 mN along 2 m, MILLINEWTON_PER_METRE, 20, 0.020, 0",
        "A beam carries 6 kN over 2 m, KILONEWTON_PER_METRE, 3, 3E+3, 0",
        "A 6 J pulse spreads over 2 m², JOULE_PER_SQUARE_METRE, 3, 3, 0",
        "A fluid with dynamic viscosity 0.002 Pa·s and density 1000 kg/m³ has 2 cSt, CENTISTOKES, 2, 0.000002, 0",
        "In a diffusion model the squared length grows by 8 mm² in 2 s, SQUARE_MILLIMETRE_PER_SECOND, 4, 0.000004, 0",
        "A wheel gains 360 degrees per second over 2 s, DEGREE_PER_SECOND_SQUARED, 180, 3.14159220, 9.00E-7",
        "A 2 kg point mass sits 2 m from its axis, KILOGRAM_SQUARE_METRE, 8, 8, 0",
        "A 3 in wide by 4 in deep rectangle has b times h cubed divided by 12 equal to 16 in⁴, INCH_TO_THE_FOURTH, 16, 0.0000066597024, 8.0E-13",
        "A 2 m rod lengthens by 8 µm for a 1 K rise, MICROMETRE_PER_METRE_KELVIN, 4, 0.000004, 0",
        "A 12 W flow through 2 m² with a 2 K difference, WATT_PER_SQUARE_METRE_KELVIN, 3, 3, 0",
        "A heat sink has an 8 K rise at 4 W, KELVIN_PER_WATT, 2, 2, 0",
        "A 4 kV change across 2 m, KILOVOLT_PER_METRE, 2, 2E+3, 0",
        "An ideal 2 m coil with 6 ampere turns, AMPERE_PER_METRE, 3, 3, 0",
        "A 2 m sample of cross section 1 m² measures 6 Ω, OHM_METRE, 3, 3, 0",
        "A sample 2 cm long with 1 cm² cross section has 1 S conductance, SIEMENS_PER_CENTIMETRE, 2, 2E+2, 0",
        "A 6 A current through 2 mm², AMPERE_PER_SQUARE_MILLIMETRE, 3, 3E+6, 0",
        "A volume of 2 m³ holds 6 C, COULOMB_PER_CUBIC_METRE, 3, 3, 0",
        "A plate of 2 m² holds 6 C, COULOMB_PER_SQUARE_METRE, 3, 3, 0",
        "An ideal 4 F capacitor with area 2 m² and plate spacing 1 m, FARAD_PER_METRE, 2, 2, 0",
        "An ideal sample has 4 T at 2 A/m, HENRY_PER_METRE, 2, 2, 0",
        "Two moles of a sample weigh 8 g, GRAM_PER_MOLE, 4, 0.004, 0",
        "A reaction absorbs 6 kJ with 2 mol, KILOJOULE_PER_MOLE, 3, 3E+3, 0",
        "Heating 2 mol by 2 K takes 12 J, JOULE_PER_MOLE_KELVIN, 3, 3, 0",
        "Two roentgen of X-ray exposure, ROENTGEN, 2, 0.000516, 0",
        "A uniform 6 W beam through 2 sr, WATT_PER_STERADIAN, 3, 3, 0",
        "A normal 12 W beam through 2 sr from 2 m², WATT_PER_SQUARE_METRE_STERADIAN, 3, 3, 0",
        "There are 6 kat of catalytic activity in 2 m³, KATAL_PER_CUBIC_METRE, 3, 3, 0",
        "A wave has a wavelength of half a centimetre, PER_CENTIMETRE, 2, 2E+2, 0",
        "A 2 kg sample takes up 6 L, LITRE_PER_KILOGRAM, 3, 0.003, 0",
        "A 2 m² sheet has a mass of 6 g, GRAM_PER_SQUARE_METRE, 3, 0.003, 0",
        "A 2000 m thread has a mass of 4 g, TEX, 2, 0.000002, 0",
        "A car covers 60 km on 5 L, KILOMETRE_PER_LITRE, 12, 1.2E+7, 0"
    })
    void convertsWorkedEngineeringExamples(
            String example, Unit unit, double value, double expectedSi, double rounding) {
        assertThat(unit.toSi(value))
                .as(example)
                .isCloseTo(expectedSi, within(Math.max(rounding, 2 * Math.ulp(expectedSi))));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "energyDensityAndPressure, MEGAJOULE_PER_LITRE, PASCAL",
        "surfaceTensionAndForcePerLength, NEWTON_PER_METRE, KILONEWTON_PER_METRE",
        "surfaceTensionAndEnergyPerArea, NEWTON_PER_METRE, JOULE_PER_SQUARE_METRE",
        "forcePerLengthAndEnergyPerArea, KILONEWTON_PER_METRE, JOULE_PER_SQUARE_METRE",
        "exposureAndAbsorbedDose, COULOMB_PER_KILOGRAM, GRAY",
        "kinematicAndDynamicViscosity, SQUARE_METRE_PER_SECOND, PASCAL_SECOND",
        "kinematicViscosityAndThermalDiffusivity, SQUARE_METRE_PER_SECOND, SQUARE_MILLIMETRE_PER_SECOND",
        "molarEnergyAndEnergy, JOULE_PER_MOLE, JOULE",
        "magneticFieldStrengthAndFluxDensity, AMPERE_PER_METRE, TESLA",
        "radiantIntensityAndPower, WATT_PER_STERADIAN, WATT",
        "radianceAndIrradiance, WATT_PER_SQUARE_METRE_STERADIAN, WATT_PER_SQUARE_METRE"
    })
    void engineeringKindsStayApart(String pair, Unit first, Unit second) {
        assertThatThrownBy(() -> first.to(second, 1)).as(pair).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> second.to(first, 1)).as(pair).isInstanceOf(DomainException.class);
    }

    @Test
    void refusesOverflowGoingToSiDirectlyAndBetweenUnits() {
        assertThatThrownBy(() -> Unit.KILONEWTON_PER_METRE.toSi(Double.MAX_VALUE))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("force_per_length");
        assertThatThrownBy(() -> Unit.KILONEWTON_PER_METRE.to(Unit.POUND_FORCE_PER_FOOT, Double.MAX_VALUE))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("force_per_length");
    }

    @Test
    void refusesOverflowComingFromSiDirectlyAndBetweenUnits() {
        assertThatThrownBy(() -> Unit.MILLINEWTON_PER_METRE.fromSi(Double.MAX_VALUE))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("surface_tension");
        assertThatThrownBy(() -> Unit.NEWTON_PER_METRE.to(Unit.MILLINEWTON_PER_METRE, Double.MAX_VALUE))
                .isInstanceOf(DomainException.class)
                .hasMessageStartingWith("surface_tension");
    }

    @Test
    void fromSiStillReturnsTemperaturesBelowZeroCelsius() {
        assertThat(Unit.CELSIUS.fromSi(233.15)).isEqualTo(233.15 - 273.15);
        assertThat(Unit.FAHRENHEIT.fromSi(233.15)).isEqualTo(233.15 / (5.0 / 9) - 459.67);
    }

    @Test
    void onlyTemperatureDifferencesShareSymbols() {
        assertThat(Arrays.stream(Unit.values())
                        .filter(unit -> unit != Unit.KELVIN_DIFFERENCE
                                && unit != Unit.CELSIUS_DIFFERENCE
                                && unit != Unit.FAHRENHEIT_DIFFERENCE)
                        .map(Unit::symbol))
                .doesNotHaveDuplicates();
    }
}
