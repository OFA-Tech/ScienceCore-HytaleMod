package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.model.radiation.HealingWatch;
import net.ofatech.sciencecore.fakes.RecordingLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HealingWatchesTest {

    private static final Healing NONE = new Healing(0, Healing.Cause.ILLNESS);

    private final UUID player = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final RecordingLog log = new RecordingLog();
    private final HealingWatches watches = new HealingWatches(log);

    @BeforeEach
    void start() {
        watches.start(() -> {}, () -> {}, () -> {});
    }

    @Test
    void aFailureSkipsOnlyThatTickOfThatPlayerAndIsLoggedOnce() {
        for (int i = 0; i < 3; i++) {
            watches.with(player, watch -> watch.before(40));
            assertThatCode(() -> watches.with(player, watch -> {
                        throw new IllegalStateException("broken");
                    }))
                    .doesNotThrowAnyException();
            assertThat(back(player, 60)).as("the rest of that tick").isZero();
        }
        assertThat(log.lines).hasSize(1).first().asString().contains(player.toString());

        assertThat(healed(other)).isEqualTo(20);
        assertThat(healed(player)).as("the next tick").isEqualTo(20);
    }

    @Test
    void whoLeavesIsForgotten() {
        watches.with(player, watch -> watch.before(40));

        watches.forget(player);

        assertThat(back(player, 60)).isZero();
    }

    @Test
    void ifOnePartCannotBeAddedNothingIsWatched() {
        List<Double> early = new ArrayList<>();
        HealingWatches half = new HealingWatches(log);

        half.start(() -> {}, () -> half.with(player, watch -> early.add(1.0)), () -> {
            throw new IllegalArgumentException("already there");
        });
        half.with(player, watch -> early.add(2.0));

        assertThat(early).isEmpty();
        assertThat(log.lines).hasSize(1);
    }

    private double healed(UUID who) {
        watches.with(who, watch -> watch.before(40));
        return back(who, 60);
    }

    private double back(UUID who, double healthNow) {
        double[] back = new double[1];
        watches.with(who, (HealingWatch watch) -> back[0] = watch.after(healthNow, () -> NONE));
        return back[0];
    }
}
