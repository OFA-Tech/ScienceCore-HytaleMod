package net.ofatech.sciencecore.domain.model.radiation;

import static org.assertj.core.api.Assertions.assertThat;

import net.ofatech.sciencecore.domain.model.radiation.Healing.Cause;
import org.junit.jupiter.api.Test;

class HealingWatchTest {

    private static final Healing NONE = new Healing(0, Cause.ILLNESS);
    private static final Healing HALF = new Healing(0.5, Cause.SLOW_DOSE);

    private final HealingWatch watch = new HealingWatch();

    @Test
    void theIllnessTakesAllOfAHealBackAndAFullBarHalf() {
        watch.before(40);
        assertThat(watch.after(60, () -> NONE)).isEqualTo(20);

        watch.before(40);
        assertThat(watch.after(60, () -> HALF)).isEqualTo(10);

        watch.before(40);
        assertThat(watch.after(60, () -> Healing.FULL)).isZero();
    }

    @Test
    void aHitInTheSameMomentNeitherHidesAHealNorIsGivenBack() {
        watch.before(40);
        watch.hit(15);

        assertThat(watch.after(45, () -> NONE)).as("20 healed, 15 lost").isEqualTo(20);
    }

    @Test
    void lostHealthIsNeverTakenTwice() {
        watch.before(40);
        watch.hit(15);
        assertThat(watch.after(25, () -> NONE)).isZero();

        watch.before(40);
        assertThat(watch.after(30, () -> NONE)).as("lost without a hit").isZero();
    }

    @Test
    void healingOutsideTheWatchedMomentsIsLeftAlone() {
        watch.before(40);
        watch.after(40, () -> NONE);
        watch.hit(5);

        watch.before(100);
        assertThat(watch.after(100, () -> NONE))
                .as("a respawn or an admin in between")
                .isZero();
        assertThat(watch.after(120, () -> NONE)).as("never started").isZero();
    }

    @Test
    void takingAHealBackNeverLeavesAPlayerWithoutHealth() {
        watch.before(10);
        watch.hit(15);
        assertThat(watch.after(15, () -> NONE)).as("20 healed, 15 lost").isEqualTo(14);

        watch.before(0.5);
        assertThat(watch.after(0.75, () -> NONE)).isEqualTo(0.25);
    }

    @Test
    void aMomentThatNeverEndedDoesNotSpoilTheNext() {
        watch.before(40);

        watch.before(90);

        assertThat(watch.after(100, () -> NONE)).isEqualTo(10);
    }
}
