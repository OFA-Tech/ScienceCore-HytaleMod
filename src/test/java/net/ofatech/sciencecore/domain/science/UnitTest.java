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
}
