package net.ofatech.sciencecore.domain.model.radiation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class BlockLineTest {

    private static List<BlockSpot> between(double x, double y, double z, BlockSpot source) {
        return BlockLine.between(x, y, z, source);
    }

    private static BlockSpot at(int x, int y, int z) {
        return new BlockSpot("home", x, y, z);
    }

    @Test
    void theBlocksBetweenAreThereWithoutThePlayersAndTheSourcesOwn() {
        assertThat(between(0.5, 0.5, 0.5, at(4, 0, 0))).containsExactly(at(1, 0, 0), at(2, 0, 0), at(3, 0, 0));
        assertThat(between(0.5, 0.5, 0.5, at(-3, 0, 0))).containsExactly(at(-1, 0, 0), at(-2, 0, 0));
        assertThat(between(0.5, 5.5, 0.5, at(0, 2, 0))).containsExactly(at(0, 4, 0), at(0, 3, 0));
    }

    @Test
    void nothingIsBetweenNeighboursAndInTheSameBlock() {
        assertThat(between(0.5, 0.5, 0.5, at(1, 0, 0))).isEmpty();
        assertThat(between(0.2, 0.9, 0.5, at(0, 0, 0))).isEmpty();
    }

    @Test
    void aSlantedLineGoesThroughEveryBlockItTouches() {
        // From (0.5, 0.4) to (3.5, 1.5) the line crosses y = 1 at x = 2.14.
        assertThat(between(0.5, 0.4, 0.5, at(3, 1, 0))).containsExactly(at(1, 0, 0), at(2, 0, 0), at(2, 1, 0));
    }

    @Test
    void theLongestLineStaysShort() {
        // 16 blocks away in a straight diagonal.
        assertThat(between(0.5, 0.5, 0.5, at(9, 9, 9)).size()).isLessThanOrEqualTo(27);
    }
}
