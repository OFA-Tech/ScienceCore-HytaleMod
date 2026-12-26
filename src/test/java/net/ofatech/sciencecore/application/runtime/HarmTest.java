package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.ofatech.sciencecore.application.event.DomainEventBus;
import net.ofatech.sciencecore.application.radiation.Exposure;
import net.ofatech.sciencecore.application.radiation.PlacedSources;
import net.ofatech.sciencecore.application.radiation.Reaching;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.model.radiation.SourcesHurt;
import net.ofatech.sciencecore.domain.ports.event.EventPublisher;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.domain.ports.system.Log;
import net.ofatech.sciencecore.fakes.FakeBodies;
import net.ofatech.sciencecore.fakes.FakeClaims;
import net.ofatech.sciencecore.fakes.FakePlatform;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The setting "Sources hurt". */
class HarmTest {

    private static final String MOD = "Mine:MyMod";

    private final FakePlatform platform = new FakePlatform();
    private final PlayerId victim = PlayerId.of(UUID.randomUUID());
    private final PlayerId other = PlayerId.of(UUID.randomUUID());
    private final FakeBodies.FakeBody body = platform.bodies.of(victim);
    private PlacedSources placed;
    private Exposure exposure;

    @BeforeEach
    void onePlayerWithEveryKindOfSource() {
        Injector injector = new Injector(new ComponentIndex(getClass().getClassLoader()));
        platform.bind(injector::bind);
        injector.bind(EventPublisher.class, new DomainEventBus(injector.get(Log.class)));
        placed = injector.get(PlacedSources.class);
        exposure = injector.get(Exposure.class);
        platform.mods.loaded.add(MOD);
        body.eyes = new Bodies.Eyes("home", -0.5, 64.5, 0.5);
        body.carried = List.of("Ore_Thorium");
        body.dropped = List.of(new Bodies.Dropped("Ore_Thorium", new BlockSpot("home", 1, 64, 0)));
        body.containers = List.of(
                () -> Optional.of(new Bodies.Contents(new BlockSpot("home", 0, 64, 1), List.of("Ore_Thorium"))));
        place(2, 1, Optional.of(victim));
        place(3, 1, Optional.of(other));
        place(4, 1, Optional.empty());
    }

    private void place(int x, double grayPerHour, Optional<PlayerId> owner) {
        placed.place(MOD, new BlockSpot("home", x, 64, 0), Emission.game(Emission.GAMMA, grayPerHour), owner);
    }

    private List<Optional<PlayerId>> owners() {
        exposure.reaching(body); // chests are looked into from the next second on
        platform.radiation.guardsAsked.clear();
        platform.claims.asked.clear();
        return exposure.reaching(body).stream().map(Reaching::owner).toList();
    }

    private void everybodyAllows() {
        platform.radiation.hurt = SourcesHurt.WHERE_PVP;
        platform.worlds.pvp.add("home");
    }

    private void onlyTheirOwnCount() {
        assertThat(owners()).containsExactlyInAnyOrder(Optional.of(victim), Optional.of(victim));
    }

    @Test
    void byDefaultEverySourceCountsAndNobodyIsAsked() {
        platform.claims.letHurt = false;
        platform.radiation.guards = false;

        assertThat(owners()).hasSize(6);
        assertThat(platform.worlds.pvpAsked).isZero();
        assertThat(platform.claims.asked).isEmpty();
        assertThat(platform.radiation.guardsAsked).isEmpty();
    }

    @Test
    void onlyTheirOwnerIsHurtByWhatTheyCarryOrPlacedAndNothingElseIsSearched() {
        everybodyAllows();
        platform.radiation.hurt = SourcesHurt.ONLY_OWNER;

        onlyTheirOwnCount();
        assertThat(List.of(body.droppedReads, body.searches)).containsOnly(0);
        assertThat(platform.claims.asked).isEmpty();
        assertThat(platform.radiation.guardsAsked).isEmpty();
    }

    @Test
    void wherePvpIsOnEverySourceCountsIfAllAllowIt() {
        everybodyAllows();

        assertThat(owners()).hasSize(6);
    }

    @Test
    void aWorldWithoutPvpIsEnoughToRefuse() {
        everybodyAllows();
        platform.worlds.pvp.clear();

        onlyTheirOwnCount();
    }

    @Test
    void aClaimIsEnoughToRefuse() {
        everybodyAllows();
        platform.claims.letHurt = false;

        onlyTheirOwnCount();
    }

    @Test
    void aGuardIsEnoughToRefuse() {
        everybodyAllows();
        platform.radiation.guards = false;

        onlyTheirOwnCount();
    }

    @Test
    void theLandUnderThePlayerCountsAndEachOwnerIsAskedAboutOnceASecond() {
        everybodyAllows();
        for (int x = 5; x < 10; x++) {
            place(x, 1, Optional.of(other));
        }

        owners();

        assertThat(platform.claims.asked)
                .containsExactlyInAnyOrder(
                        new FakeClaims.Question(victim, "home", -1, 0, Optional.of(other)),
                        new FakeClaims.Question(victim, "home", -1, 0, Optional.empty()));
        assertThat(platform.radiation.guardsAsked).containsExactlyInAnyOrder(Optional.of(other), Optional.empty());
    }

    @Test
    void sourcesThatDoNotCountDoNotHideTheOwnOne() {
        platform.radiation.hurt = SourcesHurt.ONLY_OWNER;
        for (int y = 0; y < 2 * Exposure.MOST_LINES; y++) {
            placed.place(
                    MOD,
                    new BlockSpot("home", 1 + y / 8, 60 + y % 8, 1),
                    Emission.game(Emission.GAMMA, 60),
                    Optional.of(other));
        }

        onlyTheirOwnCount();
    }
}
