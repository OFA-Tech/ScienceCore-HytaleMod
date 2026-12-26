package net.ofatech.sciencecore.domain.model.radiation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShieldTest {

    /** The table of the design, worked out from Circular 583: ln 2 / (coefficient x density). */
    @ParameterizedTest
    @CsvSource({"lead, 0.89", "iron, 1.48", "water, 9.82"})
    void theThicknessThatHalvesTheDoseIsTheOneOfTheTable(String material, double halvesEveryCm) {
        double through = Shield.of("sciencecore:" + material, 1);

        assertThat(100 * Math.log(2) / -Math.log(through)).isCloseTo(halvesEveryCm, within(0.005));
    }

    @Test
    void aMaterialWithoutAValueGetsTheValueOfTheGame() {
        assertThat(Shield.of("sciencecore:gold", Shield.FULL_BLOCK)).isEqualTo(0.5);
    }
}
