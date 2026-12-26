package net.ofatech.sciencecore.domain.model.radiation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.Collections;
import java.util.List;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class EmissionTest {

    private static final String KIND = "mymod:rays";

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
    void anUnknownRateCannotBeWrittenAsANumber(double rate) {
        assertThatThrownBy(() -> Emission.game(KIND, rate)).isInstanceOf(DomainException.class);
    }

    @Test
    void nothingIsAKnownAnswerAndGivesNoDose() {
        assertThat(Emission.NONE.grayPerHour()).isZero();
        assertThat(Emission.NONE.at(1)).isZero();
        assertThatThrownBy(() -> Emission.game(Emission.NONE.kind(), 1)).isInstanceOf(DomainException.class);
    }

    @Test
    void aRateIsAGameValueUnlessItNamesItsSource() {
        assertThat(Emission.game(KIND, 1).source()).isEmpty();
        assertThat(Emission.real(KIND, 1, "A paper").source()).contains("A paper");
        assertThatThrownBy(() -> Emission.real(KIND, 1, " ")).isInstanceOf(DomainException.class);
    }

    @Test
    void itGetsWeakerWithTheSquareOfTheDistanceAndEndsAfter16Blocks() {
        Emission source = Emission.game(KIND, 6);

        assertThat(source.at(0)).as("never closer than 1 block").isEqualTo(6);
        assertThat(source.at(1)).isEqualTo(6);
        assertThat(source.at(2)).isCloseTo(1.5, within(1e-9));
        assertThat(source.at(16)).isCloseTo(6.0 / 256, within(1e-9));
        assertThat(source.at(16.01)).isZero();
    }

    @Test
    void onlyTheEightStrongestCountAndNeverMoreThan60() {
        assertThat(Emission.together(List.of())).isEmpty();
        assertThat(all(Collections.nCopies(20, 0.1))).isCloseTo(0.8, within(1e-9));
        assertThat(all(List.of(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 5.0)))
                .as("the weakest is left out")
                .isCloseTo(12, within(1e-9));
        assertThat(all(List.of(60.0, 60.0))).isCloseTo(60, within(1e-9));
    }

    @Test
    void eachKindKeepsItsShareOfTheMost() {
        assertThat(Emission.together(List.of(Emission.game(KIND, 90), Emission.game(Emission.GAMMA, 30))))
                .containsOnlyKeys(KIND, Emission.GAMMA)
                .hasEntrySatisfying(KIND, rate -> assertThat(rate).isCloseTo(45, within(1e-9)))
                .hasEntrySatisfying(Emission.GAMMA, rate -> assertThat(rate).isCloseTo(15, within(1e-9)));
    }

    private static double all(List<Double> rates) {
        return Emission.together(
                        rates.stream().map(rate -> Emission.game(KIND, rate)).toList())
                .getOrDefault(KIND, 0.0);
    }

    /** The two tables of the design: seconds of staying at 1 block until a quick dose is reached. */
    @ParameterizedTest
    @CsvSource({
        "0.1, 1, 0.3, 10800",
        "0.1, 1, 0.7, 25200",
        "0.1, 1, 2.5, 90000",
        "0.1, 1, 10, 360000",
        "0.3, 1, 0.3, 3600",
        "0.3, 1, 0.7, 8400",
        "0.3, 1, 2.5, 30000",
        "0.3, 1, 10, 120000",
        "6, 1, 0.3, 180",
        "6, 1, 0.7, 420",
        "6, 1, 2.5, 1500",
        "6, 1, 10, 6000",
        "60, 1, 0.3, 18",
        "60, 1, 0.7, 42",
        "60, 1, 2.5, 150",
        "60, 1, 10, 600",
        "0.1, 8, 0.3, 1350",
        "0.1, 8, 10, 45000",
        "0.3, 8, 0.3, 450",
        "0.3, 8, 10, 15000",
        "6, 8, 0.3, 22.5",
        "6, 8, 10, 750"
    })
    void theTimesAreThoseOfTheDesign(double rate, int stacks, double gray, double seconds) {
        double together = all(Collections.nCopies(stacks, rate));
        double step = seconds / 100;
        Dose dose = Dose.NONE;
        for (int i = 0; i < 100; i++) {
            dose = dose.after(together, 0, Rules.DEFAULT, step);
        }

        assertThat(dose.quick()).isCloseTo(gray, within(1e-6));
    }
}
