package net.ofatech.sciencecore.application.radiation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.fakes.FakeModLookup;
import net.ofatech.sciencecore.fakes.FakeWorlds;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlacedSourcesTest {

    private static final String MOD = "Mine:MyMod";
    private static final String OTHER = "Other:Mod";
    private static final Emission WASTE = Emission.game(Emission.GAMMA, 6);
    private static final Emission WEAK = Emission.game(Emission.GAMMA, 0.3);
    private static final BlockSpot SPOT = new BlockSpot("home", 10, 64, 10);

    private final FakeModLookup mods = new FakeModLookup();
    private final FakeWorlds worlds = new FakeWorlds();
    private final PlacedSources placed = new PlacedSources(mods, worlds);

    @BeforeEach
    void modsAreLoaded() {
        mods.loaded.add(MOD);
        mods.loaded.add(OTHER);
    }

    private List<PlacedSources.Placed> nearSpot() {
        return placed.near("home", 10.5, 64.5, 10.5, 32).stream()
                .map(PlacedSources.Near::source)
                .toList();
    }

    @Test
    void aSourceIsThereUntilItsModClosesIt() {
        Subscription source = placed.place(MOD, SPOT, WASTE);
        assertThat(nearSpot()).containsExactly(new PlacedSources.Placed(SPOT, WASTE));

        source.close();
        source.close();
        assertThat(nearSpot()).isEmpty();
        assertThat(placed.isEmpty()).isTrue();
    }

    @Test
    void theSameSpotTwiceCountsOnceAndTheOldHandleDoesNotCloseTheNewSource() {
        Subscription old = placed.place(MOD, SPOT, WASTE);
        Subscription now = placed.place(OTHER, SPOT, WEAK);
        assertThat(nearSpot()).containsExactly(new PlacedSources.Placed(SPOT, WEAK));

        old.close();
        assertThat(nearSpot()).containsExactly(new PlacedSources.Placed(SPOT, WEAK));
        now.close();
        assertThat(nearSpot()).isEmpty();
    }

    @Test
    void theSameSourceAgainIsStillClosedOnlyByItsOwnHandle() {
        Subscription old = placed.place(MOD, SPOT, WASTE);
        placed.place(MOD, SPOT, WASTE);

        old.close();

        assertThat(nearSpot()).hasSize(1);
    }

    @Test
    void aMovedSourceIsOnlyAtItsNewSpot() {
        Subscription before = placed.place(MOD, SPOT, WASTE);
        BlockSpot next = new BlockSpot("home", 11, 64, 10);

        before.close();
        placed.place(MOD, next, WASTE);

        assertThat(nearSpot()).containsExactly(new PlacedSources.Placed(next, WASTE));
    }

    @Test
    void onlySourcesWithinSixteenBlocksOfTheSameWorldAreFound() {
        placed.place(MOD, new BlockSpot("home", 26, 64, 10), WASTE);
        placed.place(MOD, new BlockSpot("home", 27, 64, 10), WASTE);
        placed.place(MOD, new BlockSpot("home", -6, 64, 10), WASTE);
        placed.place(MOD, new BlockSpot("home", 10, 48, 10), WASTE);
        placed.place(MOD, new BlockSpot("away", 10, 64, 10), WASTE);

        assertThat(nearSpot())
                .extracting(source -> source.spot().x(), source -> source.spot().y())
                .containsExactlyInAnyOrder(tuple(26, 64), tuple(-6, 64), tuple(10, 48));
    }

    @Test
    void onlyTheStrongestAreKeptAndTheStrongestComesFirst() {
        for (int distance : new int[] {5, 2, 9, 3, 7, 4}) {
            placed.place(MOD, new BlockSpot("home", 10 + distance, 64, 10), WASTE);
        }

        assertThat(placed.near("home", 10.5, 64.5, 10.5, 3))
                .extracting(near -> near.source().spot().x(), PlacedSources.Near::rate)
                .containsExactly(tuple(12, 6 / 4.0), tuple(13, 6 / 9.0), tuple(14, 6 / 16.0));
    }

    @Test
    void aClosedWorldLeavesNothingBehind() {
        Subscription gone = placed.place(MOD, SPOT, WASTE);
        placed.place(MOD, new BlockSpot("away", 0, 0, 0), WASTE);

        worlds.closed.add("home");
        placed.dropClosed();
        assertThat(nearSpot()).isEmpty();
        assertThat(placed.near("away", 0, 0, 0, 32)).hasSize(1);

        worlds.closed.add("away");
        placed.dropClosed();
        assertThat(placed.isEmpty()).isTrue();
        gone.close();
    }

    @Test
    void aNewWorldOfTheSameNameStartsWithoutTheOldSources() {
        placed.place(MOD, SPOT, WASTE);
        placed.place(MOD, new BlockSpot("away", 0, 0, 0), WASTE);

        placed.startWorld("home");

        assertThat(nearSpot()).isEmpty();
        assertThat(placed.near("away", 0, 0, 0, 32)).hasSize(1);
    }

    @Test
    void aModThatIsSwitchedOffLeavesNothingBehind() {
        placed.place(MOD, SPOT, WASTE);
        BlockSpot others = new BlockSpot("home", 12, 64, 10);
        placed.place(OTHER, others, WASTE);

        placed.dropClosed();
        assertThat(nearSpot()).hasSize(2);

        mods.loaded.remove(MOD);
        placed.dropClosed();
        assertThat(nearSpot()).containsExactly(new PlacedSources.Placed(others, WASTE));

        mods.loaded.remove(OTHER);
        placed.dropClosed();
        assertThat(placed.isEmpty()).isTrue();
    }

    @Test
    void aModThatIsNotLoadedAndASourceWithoutARateAreRefused() {
        assertThatThrownBy(() -> placed.place("mymod", SPOT, WASTE)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> placed.place(MOD, SPOT, Emission.NONE)).isInstanceOf(DomainException.class);
        assertThat(placed.isEmpty()).isTrue();
    }
}
