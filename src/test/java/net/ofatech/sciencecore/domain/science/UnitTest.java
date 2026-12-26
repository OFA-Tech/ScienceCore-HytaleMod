package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import net.ofatech.sciencecore.domain.guard.DomainException;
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
            if (other != unit) {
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
}
