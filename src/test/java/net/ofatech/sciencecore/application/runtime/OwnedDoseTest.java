package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import net.ofatech.sciencecore.api.RadiationApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.radiation.SourcesHurt;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.fakes.ErrorCode;
import net.ofatech.sciencecore.fakes.FakeClaims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A dose that a mod gives in somebody's name, and the setting "Sources hurt". */
class OwnedDoseTest extends RuntimeTestBase {

    private static final String GIVEN = "(success)";
    private static final String PROTECTED = "Radiation.Protected";

    private PlayerInfo victim;
    private Optional<PlayerId> other;
    private RadiationApi radiation;

    @BeforeEach
    void aVictimInAWorldWhereAllAllowIt() {
        runtime.setup();
        runtime.start();
        victim = platform.players.join("Victim");
        other = Optional.of(platform.players.join("Other").id());
        radiation = ScienceCoreApi.get().radiation();
        platform.radiation.hurt = SourcesHurt.WHERE_PVP;
        platform.worlds.pvp.add("home");
        platform.bodies.of(victim.id()).eyes = new Bodies.Eyes("home", -0.5, 64.5, 0.5);
        aSecondLater();
    }

    /** Also forgets whom the sources around the players asked in that second. */
    private void aSecondLater() {
        platform.bodies.seconds(1);
        platform.worlds.pvpAsked = 0;
        platform.claims.asked.clear();
        platform.radiation.guardsAsked.clear();
    }

    private void gives(Optional<PlayerId> owner, String outcome) {
        double before = quick();
        assertThat(ErrorCode.of(radiation.add("mymod", victim.id(), 0.1, owner)))
                .isEqualTo(outcome);
        assertThat(quick() - before).isEqualTo(outcome.equals(GIVEN) ? 0.1 : 0);
    }

    private double quick() {
        double quick = radiation.dose(victim.id()).value().quick();
        radiation.setQuick(victim.id(), 0);
        return quick;
    }

    private void allRefuse() {
        platform.worlds.pvp.clear();
        platform.claims.letHurt = false;
        platform.radiation.guards = false;
    }

    @Test
    void everyoneLetsItThroughAndAsksNobody() {
        allRefuse();
        platform.radiation.hurt = SourcesHurt.EVERYONE;

        gives(other, GIVEN);
        gives(Optional.empty(), GIVEN);

        assertThat(platform.worlds.pvpAsked).isZero();
        assertThat(platform.claims.asked).isEmpty();
        assertThat(platform.radiation.guardsAsked).isEmpty();
    }

    @Test
    void onlyTheirOwnerLetsOnlyTheVictimsOwnThrough() {
        platform.radiation.hurt = SourcesHurt.ONLY_OWNER;

        gives(other, PROTECTED);
        gives(Optional.empty(), PROTECTED);
        gives(Optional.of(victim.id()), GIVEN);
    }

    @Test
    void wherePvpIsOnWorldClaimAndGuardsAreAskedForTheVictimsPlace() {
        gives(other, GIVEN);
        gives(Optional.empty(), GIVEN);

        assertThat(platform.claims.asked)
                .containsExactly(
                        new FakeClaims.Question(victim.id(), "home", -1, 0, other),
                        new FakeClaims.Question(victim.id(), "home", -1, 0, Optional.empty()));
        assertThat(platform.radiation.guardsAsked).containsExactly(other, Optional.empty());
    }

    @Test
    void theWorldAloneCanRefuse() {
        platform.worlds.pvp.clear();
        gives(other, PROTECTED);
    }

    @Test
    void aClaimAloneCanRefuse() {
        platform.claims.letHurt = false;
        gives(other, PROTECTED);
    }

    @Test
    void aGuardAloneCanRefuse() {
        platform.radiation.guards = false;
        gives(other, PROTECTED);
    }

    @Test
    void theOwnDoseIsNeverRefused() {
        allRefuse();
        gives(Optional.of(victim.id()), GIVEN);
    }

    @Test
    void thePlaceFollowsTheVictim() {
        platform.worlds.pvp.add("arena");
        platform.bodies.of(victim.id()).eyes = new Bodies.Eyes("arena", 20.5, 64.5, 30.5);
        aSecondLater();

        gives(other, GIVEN);

        assertThat(platform.claims.asked).containsExactly(new FakeClaims.Question(victim.id(), "arena", 20, 30, other));
    }

    @Test
    void whoseVictimsPlaceIsNotKnownIsProtected() {
        platform.connectedPublisher.publish(new PlayerLeft(victim));

        gives(other, PROTECTED);
        gives(Optional.of(victim.id()), GIVEN);
    }

    @Test
    void theCallWithoutAnOwnerIsNotLimited() {
        allRefuse();
        for (SourcesHurt hurt : SourcesHurt.values()) {
            platform.radiation.hurt = hurt;
            radiation.setQuick(victim.id(), 0);

            assertThat(ErrorCode.of(radiation.add("mymod", victim.id(), 0.1))).isEqualTo(GIVEN);

            assertThat(quick()).as("%s", hurt).isEqualTo(0.1);
        }
    }

    @Test
    void rightsAndNumbersAreCheckedAsWithoutAnOwner() {
        platform.deniedNodesFor.put(victim.id(), List.of("admin"));

        assertThat(ErrorCode.of(radiation.actingFor(victim.id()).add("mymod", victim.id(), 1, other)))
                .isEqualTo("Radiation.Forbidden");
        gives(other, GIVEN);
        for (double gray : new double[] {0, -1, 1001, Double.NaN}) {
            assertThat(ErrorCode.of(radiation.add("mymod", victim.id(), gray, other)))
                    .isEqualTo("Radiation.BadNumber");
        }
        platform.players.leave(victim.id());
        assertThat(ErrorCode.of(radiation.add("mymod", victim.id(), 1, other))).isEqualTo("Radiation.NotOnline");
    }

    @Test
    void theLogSaysWhoseItWasAndOnlyWhatWasGiven() {
        radiation.add("mymod", victim.id(), 0.1, other);
        assertThat(platform.log.lines).contains("DEBUG mymod gave Victim 0.1 Gy, caused by Other");
        radiation.add("mymod", victim.id(), 0.2, Optional.empty());
        assertThat(platform.log.lines).contains("DEBUG mymod gave Victim 0.2 Gy, caused by unknown");

        platform.radiation.guards = false;
        radiation.add("mymod", victim.id(), 0.3, other);
        assertThat(platform.log.contains("0.3 Gy")).isFalse();
    }
}
