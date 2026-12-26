package net.ofatech.sciencecore.domain.model.radiation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WholeHitsTest {

    private static final double SHARE = 1.0 / 600;

    private final WholeHits hits = new WholeHits();

    @Test
    void smallSharesAreSavedUpUntilTheyMakeAWholePoint() {
        double health = 100;
        for (int second = 1; second <= 300; second++) {
            int hit = hits.next(health, 100, SHARE, 0);
            assertThat(hit).isBetween(0, 1);
            health -= hit;
        }

        assertThat(health).isEqualTo(50);
    }

    @ParameterizedTest
    @ValueSource(doubles = {1, 20, 100, 133, 999})
    void nothingIsTakenBelowTheFloor(double most) {
        double health = most;
        for (int second = 0; second < 600; second++) {
            health -= hits.next(health, most, SHARE, 0.1);
        }

        assertThat(health).isBetween(most * 0.1, most * 0.1 + 1);
        assertThat(hits.next(most * 0.05, most, 1, 0.1)).isZero();
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0004, 0.4, 1, 99.5, 200})
    void theLastHitTakesAllThatIsLeft(double health) {
        assertThat(hits.next(health, 200, 1, 0)).isGreaterThanOrEqualTo((int) Math.ceil(health));
    }
}
