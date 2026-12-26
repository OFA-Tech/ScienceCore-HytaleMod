package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.ofatech.sciencecore.application.event.DomainEventBus;
import net.ofatech.sciencecore.application.radiation.Exposure;
import net.ofatech.sciencecore.application.radiation.FoundSources;
import net.ofatech.sciencecore.application.radiation.Reaching;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.ports.event.EventPublisher;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.domain.ports.system.Log;
import net.ofatech.sciencecore.fakes.FakeBodies;
import net.ofatech.sciencecore.fakes.FakePlatform;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ContainerSourcesTest {

    private final FakePlatform platform = new FakePlatform();
    private final FakeBodies.FakeBody body = platform.bodies.of(PlayerId.of(UUID.randomUUID()));
    private Exposure exposure;
    private FoundSources found;

    @BeforeEach
    void start() {
        Injector injector = new Injector(new ComponentIndex(getClass().getClassLoader()));
        platform.bind(injector::bind);
        injector.bind(EventPublisher.class, new DomainEventBus(injector.get(Log.class)));
        exposure = injector.get(Exposure.class);
        found = injector.get(FoundSources.class);
    }

    /** Not a record: two chests are never equal, like Hytale's. */
    private static final class Chest implements Bodies.Container {

        private final BlockSpot spot;
        private List<String> stacks;
        private boolean readable = true;
        private int looks;

        Chest(int x, String... stacks) {
            this.spot = new BlockSpot("home", x, 64, 0);
            this.stacks = List.of(stacks);
        }

        @Override
        public Optional<Bodies.Contents> look() {
            looks++;
            return readable ? Optional.of(new Bodies.Contents(spot, stacks)) : Optional.empty();
        }
    }

    private static List<Chest> chests(int count) {
        List<Chest> chests = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            chests.add(new Chest(2, "Ore_Thorium"));
        }
        return chests;
    }

    private static int looks(List<Chest> chests) {
        return chests.stream().mapToInt(chest -> chest.looks).sum();
    }

    private double rate() {
        return Emission.together(Reaching.emissions(exposure.reaching(body))).values().stream()
                .mapToDouble(Double::doubleValue)
                .sum();
    }

    private double rateAfter(int seconds) {
        for (int i = 1; i < seconds; i++) {
            rate();
        }
        return rate();
    }

    @Test
    void everyStackInAContainerCountsWeakenedByDistance() {
        body.containers = List.of(new Chest(2, "Ore_Thorium", "Ore_Thorium", "Unknown_Item"));

        assertThat(rateAfter(2)).isCloseTo(2 * 0.1 / 4, within(1e-9));
    }

    @Test
    void aFullChestGivesNoMoreThanEightStacks() {
        body.containers =
                List.of(new Chest(2, Collections.nCopies(30, "Ore_Thorium").toArray(String[]::new)));

        assertThat(rateAfter(2)).isCloseTo(8 * 0.1 / 4, within(1e-9));
    }

    @Test
    void aContainerThatCannotBeReadWaitsAndIsTriedAgain() {
        Chest chest = new Chest(2, "Ore_Thorium");
        chest.readable = false;
        body.containers = List.of(chest);
        assertThat(rateAfter(6)).isZero();

        chest.readable = true;

        assertThat(rateAfter(5)).isCloseTo(0.1 / 4, within(1e-9));
    }

    @Test
    void aContainerOrPlayerThatCannotBeReadLeavesTheOthersAlone() {
        Chest broken = new Chest(2, "Ore_Thorium");
        broken.readable = false;
        FakeBodies.FakeBody unread = platform.bodies.of(PlayerId.of(UUID.randomUUID()));
        body.containers = List.of(broken, new Chest(2, "Ore_Thorium"));

        for (int second = 0; second < 12; second++) {
            exposure.reaching(unread);
            assertThat(exposure.reaching(body)).as("second %d", second).hasSize(second == 0 ? 0 : 1);
        }
    }

    @Test
    void aChangeOrALostContainerCountsWithinFiveSeconds() {
        Chest chest = new Chest(2, "Ore_Thorium");
        body.containers = List.of(chest);
        assertThat(rateAfter(2)).isPositive();

        chest.stacks = List.of();
        assertThat(rateAfter(5)).isZero();

        chest.stacks = List.of("Ore_Thorium");
        assertThat(rateAfter(5)).isPositive();

        chest.readable = false;
        assertThat(rateAfter(5)).as("broken or unloaded").isZero();
    }

    @Test
    void noSecondLooksIntoMoreThan64AndEachOfAThousandGetsItsTurn() {
        List<Chest> chests = chests(1000);
        body.containers = List.copyOf(chests);
        int before = 0;
        for (int second = 0; second < 17; second++) {
            rate();
            int now = looks(chests);
            assertThat(now - before).as("second %d", second).isLessThanOrEqualTo(64);
            before = now;
        }

        assertThat(chests).allSatisfy(chest -> assertThat(chest.looks).isPositive());
    }

    @Test
    void upTo320ContainersAreNeverOlderThanFiveSeconds() {
        List<Chest> chests = chests(320);
        body.containers = List.copyOf(chests);
        rateAfter(6);
        assertThat(looks(chests)).isEqualTo(320);

        rateAfter(5);

        assertThat(chests).allSatisfy(chest -> assertThat(chest.looks).isEqualTo(2));
    }

    @Test
    void playersNearTheSameContainerShareOneLook() {
        Chest chest = new Chest(2, "Ore_Thorium");
        FakeBodies.FakeBody other = platform.bodies.of(PlayerId.of(UUID.randomUUID()));
        body.containers = List.of(chest);
        other.containers = List.of(chest);

        for (int second = 0; second < 2; second++) {
            exposure.reaching(body);
            assertThat(exposure.reaching(other)).hasSize(second);
        }

        assertThat(chest.looks).isEqualTo(1);
    }

    @Test
    void whatNobodyIsNearAnyMoreIsNotLookedInto() {
        Chest chest = new Chest(2, "Ore_Thorium");
        body.containers = List.of(chest);
        rateAfter(2);
        body.containers = List.of();
        rateAfter(12);
        int before = chest.looks;

        rateAfter(20);

        assertThat(chest.looks).isEqualTo(before);
    }

    @Test
    void switchedOffNothingIsSearchedOrRead() {
        Chest chest = new Chest(2, "Ore_Thorium");
        body.containers = List.of(chest);
        assertThat(rateAfter(2)).isPositive();
        int looks = chest.looks;
        int searches = body.searches;

        platform.radiation.containers = false;

        assertThat(rateAfter(10)).isZero();
        assertThat(chest.looks).isEqualTo(looks);
        assertThat(body.searches).isEqualTo(searches);
    }

    @Test
    void aClosedOrNewWorldLeavesNothingBehind() {
        body.containers = List.of(new Chest(2, "Ore_Thorium"));
        assertThat(rateAfter(2)).isPositive();
        body.containers = List.of();

        found.startWorld("home");
        assertThat(rate()).isZero();

        body.containers = List.of(new Chest(2, "Ore_Thorium"));
        assertThat(rateAfter(6)).isPositive();
        body.containers = List.of();
        platform.worlds.closed.add("home");
        found.dropClosed();
        assertThat(rate()).isZero();
    }
}
