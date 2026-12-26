package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import net.ofatech.sciencecore.application.event.DomainEventBus;
import net.ofatech.sciencecore.application.materials.MaterialService;
import net.ofatech.sciencecore.application.radiation.Exposure;
import net.ofatech.sciencecore.application.radiation.PlacedSources;
import net.ofatech.sciencecore.application.radiation.Reaching;
import net.ofatech.sciencecore.application.radiation.Sources;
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

class DroppedSourcesTest {

    private static final int MOST = 512;

    private final FakePlatform platform = new FakePlatform();
    private final FakeBodies.FakeBody body = player();
    private PlacedSources placed;
    private Exposure exposure;
    private Sources sources;
    private MaterialService materials;

    @BeforeEach
    void start() {
        Injector injector = new Injector(new ComponentIndex(getClass().getClassLoader()));
        platform.bind(injector::bind);
        injector.bind(EventPublisher.class, new DomainEventBus(injector.get(Log.class)));
        placed = injector.get(PlacedSources.class);
        exposure = injector.get(Exposure.class);
        sources = injector.get(Sources.class);
        materials = injector.get(MaterialService.class);
        platform.mods.loaded.add("Mine:MyMod");
    }

    private FakeBodies.FakeBody player() {
        return platform.bodies.of(PlayerId.of(UUID.randomUUID()));
    }

    private static Bodies.Dropped thorium(int x) {
        return new Bodies.Dropped("Ore_Thorium", new BlockSpot("home", x, 64, 0));
    }

    private double rate() {
        return Emission.together(Reaching.emissions(exposure.reaching(body))).values().stream()
                .mapToDouble(Double::doubleValue)
                .sum();
    }

    @Test
    void aStackOnTheGroundGivesTheRateOfItsMaterialWeakenedByDistance() {
        body.dropped = List.of(thorium(2));
        assertThat(rate()).isCloseTo(0.1 / 4, within(1e-9));

        body.dropped = List.of(thorium(2), new Bodies.Dropped("Unknown_Item", new BlockSpot("home", 1, 64, 0)));
        assertThat(rate()).as("unknown gives nothing").isCloseTo(0.1 / 4, within(1e-9));
    }

    @Test
    void aWallWeakensItAndLandThatIsNotLoadedStopsIt() {
        body.dropped = List.of(thorium(2));
        body.blocks.put(new BlockSpot("home", 1, 64, 0), new Bodies.Block("Rock_Stone", true, ""));
        assertThat(rate()).isCloseTo(0.1 / 8, within(1e-9));

        exposure.forget(body.player());
        body.notLoaded.add(new BlockSpot("home", 1, 64, 0));
        assertThat(rate()).isZero();
    }

    @Test
    void whoPicksItUpEndsItAtOnce() {
        body.dropped = List.of(thorium(2));
        assertThat(rate()).isPositive();

        body.dropped = List.of();

        assertThat(rate()).isZero();
    }

    @Test
    void carriedPlacedAndDroppedSourcesShareTheEightStrongest() {
        body.carried = Collections.nCopies(3, "Ore_Thorium");
        body.dropped = Collections.nCopies(20, thorium(1));
        placed.place("Mine:MyMod", new BlockSpot("home", 2, 64, 0), Emission.game(Emission.GAMMA, 4), Optional.empty());

        assertThat(rate()).isCloseTo(1 + 7 * 0.1, within(1e-9));
    }

    @Test
    void manyStacksBehindAWallReadFewBlocks() {
        materials.addItem("mymod", 0, "Block_Iron", "sciencecore:iron", "block");
        List<Bodies.Dropped> stacks = new ArrayList<>();
        for (int y = 60; y < 70; y++) {
            for (int z = -5; z < 5; z++) {
                stacks.add(new Bodies.Dropped("Waste", new BlockSpot("home", 3, y, z)));
            }
        }
        sources.registerItem("mymod", 0, "Waste", Emission.game(Emission.GAMMA, 6));
        for (int y = 50; y < 80; y++) {
            for (int z = -15; z < 15; z++) {
                body.blocks.put(new BlockSpot("home", 1, y, z), new Bodies.Block("Block_Iron", true, ""));
            }
        }
        body.dropped = stacks;

        exposure.reaching(body);

        assertThat(body.blockReads).isPositive().isLessThanOrEqualTo(32 * 9);
    }

    @Test
    void oneWorldLooksAtNoMoreThan512StacksASecondAndEveryPlayerGetsAShare() {
        List<FakeBodies.FakeBody> players =
                IntStream.range(0, 20).mapToObj(i -> player()).toList();
        players.forEach(player -> player.dropped = Collections.nCopies(5000, thorium(1)));

        second(players);
        assertThat(reads(players)).isPositive().isLessThanOrEqualTo(MOST);
        for (int i = 0; i < 3; i++) {
            second(players);
            assertThat(reads(players)).isGreaterThan(MOST - 20).isLessThanOrEqualTo(MOST);
            assertThat(players)
                    .allSatisfy(player -> assertThat(player.droppedReads).isGreaterThanOrEqualTo(25));
        }
    }

    @Test
    void whatOnePlayerDoesNotNeedIsLeftForTheOthers() {
        FakeBodies.FakeBody other = player();
        other.dropped = Collections.nCopies(5000, thorium(1));
        second(List.of(body, other));
        second(List.of(body, other));

        assertThat(other.droppedReads).isEqualTo(MOST);
    }

    @Test
    void eachWorldHasItsOwnLimit() {
        FakeBodies.FakeBody away = player();
        away.eyes = new Bodies.Eyes("away", 0.5, 64.5, 0.5);
        List<FakeBodies.FakeBody> both = List.of(body, away);
        both.forEach(player -> player.dropped = Collections.nCopies(5000, thorium(1)));

        second(both);

        assertThat(both).allSatisfy(player -> assertThat(player.droppedReads).isEqualTo(MOST));
    }

    private void second(List<FakeBodies.FakeBody> players) {
        for (FakeBodies.FakeBody player : players) {
            player.droppedReads = 0;
            exposure.reaching(player);
        }
    }

    private static int reads(List<FakeBodies.FakeBody> players) {
        return players.stream().mapToInt(player -> player.droppedReads).sum();
    }
}
