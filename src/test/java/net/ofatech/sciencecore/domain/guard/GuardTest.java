package net.ofatech.sciencecore.domain.guard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GuardTest {

    @Test
    void givesBackWhatIsFine() {
        assertThat(Guard.notNull("a", "x")).isEqualTo("a");
        assertThat(Guard.notBlank(" a ", "x")).isEqualTo(" a ");
        assertThat(Guard.finite(-1, "x")).isEqualTo(-1);
        assertThat(Guard.aboveZero(Double.MIN_VALUE, "x")).isEqualTo(Double.MIN_VALUE);
        assertThat(Guard.zeroOrMore(0, "x")).isZero();
        assertThat(Guard.atMost(1, 1, "x")).isEqualTo(1);
    }

    @Test
    void refusesNothingAndBlank() {
        refused(() -> Guard.notNull(null, "x"), "must not be null");
        refused(() -> Guard.notBlank(null, "x"), "must not be blank");
        refused(() -> Guard.notBlank(" \t", "x"), "must not be blank");
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void refusesWhatIsNoNumber(double value) {
        refused(() -> Guard.finite(value, "x"), "must be a finite number");
        refused(() -> Guard.aboveZero(value, "x"), "must be a finite number");
        refused(() -> Guard.zeroOrMore(value, "x"), "must be a finite number");
        refused(() -> Guard.atMost(value, 1, "x"), "must be a finite number");
    }

    @Test
    void refusesWhatIsTooSmallOrTooLarge() {
        refused(() -> Guard.aboveZero(0, "x"), "must be above 0");
        refused(() -> Guard.aboveZero(-1, "x"), "must be above 0");
        refused(() -> Guard.zeroOrMore(-Double.MIN_VALUE, "x"), "must be 0 or more");
        refused(() -> Guard.atMost(Math.nextUp(1.0), 1, "x"), "must be at most 1");
    }

    private static void refused(ThrowingCallable call, String why) {
        assertThatThrownBy(call).isInstanceOf(DomainException.class).hasMessageStartingWith("x " + why);
    }
}
