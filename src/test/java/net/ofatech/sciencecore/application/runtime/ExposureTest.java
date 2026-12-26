package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.ofatech.sciencecore.application.event.DomainEventBus;
import net.ofatech.sciencecore.application.materials.MaterialService;
import net.ofatech.sciencecore.application.radiation.Exposure;
import net.ofatech.sciencecore.application.radiation.PlacedSources;
import net.ofatech.sciencecore.application.radiation.Reaching;
import net.ofatech.sciencecore.application.radiation.Shields;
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

class ExposureTest {

    private static final String MOD = "Mine:MyMod";

    private final FakePlatform platform = new FakePlatform();
    private PlacedSources placed;
    private Exposure exposure;
    private MaterialService materials;
    private Shields shields;
    private final FakeBodies.FakeBody body = platform.bodies.of(PlayerId.of(UUID.randomUUID()));

    @BeforeEach
    void aPlayerInAnEmptyWorld() {
        Injector injector = new Injector(new ComponentIndex(getClass().getClassLoader()));
        platform.bind(injector::bind);
        injector.bind(EventPublisher.class, new DomainEventBus(injector.get(Log.class)));
        placed = injector.get(PlacedSources.class);
        exposure = injector.get(Exposure.class);
        materials = injector.get(MaterialService.class);
        shields = injector.get(Shields.class);
        platform.mods.loaded.add(MOD);
        body.eyes = new Bodies.Eyes("home", 0.5, 64.5, 0.5);
    }

    private void place(int x, double grayPerHour) {
        placed.place(
                MOD, new BlockSpot("home", x, 64, 0), Emission.game(Emission.GAMMA, grayPerHour), Optional.empty());
    }

    private void wall(int x, String item, boolean full) {
        body.blocks.put(new BlockSpot("home", x, 64, 0), new Bodies.Block(item, full, ""));
    }

    /** As for somebody who has just come here. */
    private double rate() {
        exposure.forget(body.player());
        return Emission.together(Reaching.emissions(exposure.reaching(body))).values().stream()
                .mapToDouble(Double::doubleValue)
                .sum();
    }

    @Test
    void distanceWeakensAPlacedSourceBySquares() {
        place(4, 8);

        assertThat(rate()).isCloseTo(8 / 16.0, within(1e-9));
    }

    @Test
    void aFullBlockLetsHalfThroughAndAnOpenOneAll() {
        place(4, 8);

        wall(1, "Rock_Stone", true);
        assertThat(rate()).isCloseTo(0.25, within(1e-9));
        wall(2, "Rock_Stone", true);
        assertThat(rate()).isCloseTo(0.125, within(1e-9));
        wall(1, "Furniture_Door", false);
        assertThat(rate()).isCloseTo(0.25, within(1e-9));
    }

    @Test
    void ironAndWaterUseTheRealFormulaForOneMetre() {
        place(4, 8);

        materials.addItem("mymod", 0, "Block_Iron", "sciencecore:iron", "block");
        wall(1, "Block_Iron", true);
        assertThat(rate())
                .isCloseTo(0.5 * Math.exp(-0.0595 * 7.874 * 100), within(1e-25))
                .isPositive();

        body.blocks.put(new BlockSpot("home", 1, 64, 0), new Bodies.Block("", false, "Water_Source"));
        assertThat(rate()).isCloseTo(0.5 * Math.exp(-0.0706 * 1.0 * 100), within(1e-9));
    }

    @Test
    void aModSaysWhatItsBlockLetsThroughAlsoIfItDoesNotFillItsSpace() {
        place(4, 8);
        materials.addItem("mymod", 0, "Block_Iron", "sciencecore:iron", "block");
        wall(1, "Lead_Door", false);
        wall(2, "Block_Iron", true);
        shields.register("mymod", 0, "Lead_Door", 0.1);
        var iron = shields.register("mymod", 0, "Block_Iron", 0.2);

        assertThat(rate()).isCloseTo(0.5 * 0.1 * 0.2, within(1e-9));

        iron.close();
        assertThat(rate()).as("the real value again").isLessThan(1e-9);

        shields.register("mymod", 0, "Block_Iron", 1);
        assertThat(rate()).isCloseTo(0.5 * 0.1, within(1e-9));
        shields.register("other", 1, "Lead_Door", 0);
        assertThat(rate()).isZero();
    }

    @Test
    void waterInARegisteredBlockStillCounts() {
        place(4, 8);
        shields.register("mymod", 0, "Lead_Door", 0.1);
        body.blocks.put(new BlockSpot("home", 1, 64, 0), new Bodies.Block("Lead_Door", false, "Water_Source"));

        assertThat(rate()).isCloseTo(0.5 * 0.1 * Math.exp(-0.0706 * 1.0 * 100), within(1e-9));
    }

    @Test
    void switchedOffNoStrongSourceCountsAndNothingIsSearched() {
        body.carried = List.of("Ore_Thorium");
        body.dropped = List.of(new Bodies.Dropped("Ore_Thorium", new BlockSpot("home", 1, 64, 0)));
        body.containers = List.of(
                () -> Optional.of(new Bodies.Contents(new BlockSpot("home", 1, 64, 0), List.of("Ore_Thorium"))));
        place(4, 8);
        platform.radiation.strong = false;

        for (int second = 0; second < 10; second++) {
            assertThat(exposure.reaching(body)).isEmpty();
        }
        assertThat(List.of(body.blockReads, body.droppedReads, body.searches)).containsOnly(0);

        platform.radiation.strong = true;
        exposure.reaching(body);
        assertThat(exposure.reaching(body)).hasSize(4);
    }

    @Test
    void ironOreIsNotAWallOfIron() {
        place(4, 8);
        materials.addItem("mymod", 0, "Ore_Iron", "sciencecore:iron", "ore");
        wall(1, "Ore_Iron", true);

        assertThat(rate()).isCloseTo(0.25, within(1e-9));
    }

    @Test
    void behindLandThatIsNotLoadedASourceGivesNothing() {
        place(4, 8);

        body.notLoaded.add(new BlockSpot("home", 2, 64, 0));

        assertThat(exposure.reaching(body)).isEmpty();
    }

    @Test
    void carriedAndPlacedSourcesShareTheEightStrongest() {
        body.carried = Collections.nCopies(6, "Ore_Thorium");
        for (int x = 1; x <= 4; x++) {
            place(x, x * x); // 1 Gy per hour each at the player
        }

        assertThat(rate()).isCloseTo(4 * 1 + 4 * 0.1, within(1e-9));
    }

    @Test
    void carriedAndPlacedSourcesTogetherStayAtSixtyGrayPerHour() {
        body.carried = List.of("Ore_Thorium");
        place(1, 59.95);

        assertThat(rate()).isCloseTo(60, within(1e-9));
    }

    @Test
    void everythingThatReachesAPlayerSaysWhatItIsWhereAndWhose() {
        PlayerId owner = PlayerId.of(UUID.randomUUID());
        BlockSpot reactor = new BlockSpot("home", 2, 64, 0);
        BlockSpot ground = new BlockSpot("home", 1, 64, 0);
        BlockSpot chest = new BlockSpot("home", 0, 64, 1);
        body.carried = List.of("Ore_Thorium");
        body.dropped = List.of(new Bodies.Dropped("Ore_Thorium", ground));
        body.containers = List.of(() -> Optional.of(new Bodies.Contents(chest, List.of("Ore_Thorium"))));
        body.blocks.put(reactor, new Bodies.Block("Reactor", true, ""));
        placed.place(MOD, reactor, Emission.game(Emission.GAMMA, 1), Optional.of(owner));

        exposure.reaching(body); // chests are looked into from the next second on
        assertThat(exposure.reaching(body))
                .extracting(Reaching::from, Reaching::itemId, Reaching::spot, Reaching::owner)
                .containsExactlyInAnyOrder(
                        tuple(Reaching.From.CARRIED, "Ore_Thorium", Optional.empty(), Optional.of(body.player())),
                        tuple(Reaching.From.GROUND, "Ore_Thorium", Optional.of(ground), Optional.empty()),
                        tuple(Reaching.From.CONTAINER, "Ore_Thorium", Optional.of(chest), Optional.empty()),
                        tuple(Reaching.From.BLOCK, "Reactor", Optional.of(reactor), Optional.of(owner)));
    }

    @Test
    void manySourcesInOnePlaceReadFewBlocks() {
        List<BlockSpot> spots = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            spots.add(new BlockSpot("home", 3 + i % 10, 60 + i / 10 % 10, i / 100));
        }
        spots.forEach(spot -> placed.place(MOD, spot, Emission.game(Emission.GAMMA, 6), Optional.empty()));

        exposure.reaching(body);
        assertThat(body.blockReads).isPositive().isLessThanOrEqualTo(8 * 27);

        // Iron, because behind stone eight sources are soon enough and the search ends before its limit.
        materials.addItem("mymod", 0, "Block_Iron", "sciencecore:iron", "block");
        for (int y = 50; y < 80; y++) {
            for (int z = -15; z < 15; z++) {
                body.blocks.put(new BlockSpot("home", 1, y, z), new Bodies.Block("Block_Iron", true, ""));
            }
        }
        exposure.forget(body.player());
        body.blockReads = 0;
        exposure.reaching(body);
        assertThat(body.blockReads).isPositive().isLessThanOrEqualTo(32 * 27);
    }

    @Test
    void whoStandsStillDoesNotReadTheBlocksAgainForFiveSeconds() {
        place(4, 8);
        exposure.reaching(body);
        int first = body.blockReads;
        assertThat(first).as("3 blocks in between, and the source for its name").isEqualTo(4);

        for (int second = 1; second < 5; second++) {
            exposure.reaching(body);
        }
        assertThat(body.blockReads).isEqualTo(first);

        exposure.reaching(body);
        assertThat(body.blockReads).isEqualTo(2 * first);

        body.eyes = new Bodies.Eyes("home", 0.5, 65.5, 0.5);
        exposure.reaching(body);
        assertThat(body.blockReads).isGreaterThan(2 * first);
    }

    @Test
    void aSourceThatIsTakenAwayStopsAtOnceAlsoForWhoStandsStill() {
        var source =
                placed.place(MOD, new BlockSpot("home", 2, 64, 0), Emission.game(Emission.GAMMA, 6), Optional.empty());
        assertThat(rate()).isPositive();

        source.close();

        assertThat(exposure.reaching(body)).isEmpty();
    }
}
