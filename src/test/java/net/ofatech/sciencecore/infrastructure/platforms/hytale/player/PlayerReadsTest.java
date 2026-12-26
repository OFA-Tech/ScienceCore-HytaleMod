package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.ofatech.sciencecore.fakes.RecordingLog;
import org.junit.jupiter.api.Test;

class PlayerReadsTest {

    private static final Supplier<List<String>> WORKS = () -> List.of("Ore_Thorium");
    private static final Supplier<List<String>> FAILS = () -> {
        throw new IllegalStateException("broken");
    };

    private final UUID player = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final RecordingLog log = new RecordingLog();
    private final PlayerReads reads = new PlayerReads("Stacks on the ground", log);

    @Test
    void aFailureOfOnePlayerLeavesTheOthersAloneAndIsLoggedOnce() {
        for (int second = 0; second < 3; second++) {
            assertThat(reads.of(player, FAILS)).isEmpty();
            assertThat(reads.of(other, WORKS)).containsExactly("Ore_Thorium");
        }

        assertThat(log.lines).hasSize(1).first().asString().contains(player.toString());
    }

    @Test
    void whoFailedIsTriedAgainTheNextTime() {
        reads.of(player, FAILS);

        assertThat(reads.of(player, WORKS)).containsExactly("Ore_Thorium");
    }

    @Test
    void eachFailingPlayerIsLoggedAndAgainAfterTheyLeft() {
        reads.of(player, FAILS);
        reads.of(other, FAILS);
        assertThat(log.lines).hasSize(2);

        reads.forget(player);
        reads.of(player, FAILS);

        assertThat(log.lines).hasSize(3);
    }

    @Test
    void aMissingHytaleClassSwitchesItOffForEverybody() {
        for (int second = 0; second < 3; second++) {
            reads.of(player, () -> {
                throw new NoClassDefFoundError("gone");
            });
            assertThat(reads.of(other, WORKS)).isEmpty();
        }

        assertThat(log.lines).hasSize(1);
    }
}
