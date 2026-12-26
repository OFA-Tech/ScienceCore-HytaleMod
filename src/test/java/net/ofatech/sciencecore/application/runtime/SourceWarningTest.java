package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ofatech.controlcore.domain.model.PlayerId;
import net.ofatech.controlcore.domain.model.hub.HubElement.Fact;
import net.ofatech.sciencecore.application.radiation.RadiationLine;
import net.ofatech.sciencecore.application.radiation.RadiationService;
import net.ofatech.sciencecore.application.radiation.Reaching;
import net.ofatech.sciencecore.application.radiation.Reaching.From;
import net.ofatech.sciencecore.application.radiation.SourceLog;
import net.ofatech.sciencecore.application.text.Texts;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.infrastructure.i18n.BundledTranslations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The page and the line say what adds dose, but never where. The server log says where. */
class SourceWarningTest extends RuntimeTestBase {

    private static final BlockSpot CHEST = new BlockSpot("secretworld", 4711, 64, -4712);
    private static final double WEAK = 0.1;
    private static final double STRONG = 6;

    private PlayerInfo guest;
    private PlayerInfo owner;

    @BeforeEach
    void start() {
        runtime.setup();
        runtime.start();
        guest = platform.players.join("Guest");
        owner = platform.players.join("Griefer");
    }

    @Test
    void thePageNamesEverythingThatAddsDoseTheStrongestFirst() {
        second(
                source(From.CARRIED, "Ore_A", WEAK, null, guest),
                source(From.CONTAINER, "Waste", STRONG, CHEST, null),
                source(From.GROUND, "Ore_B", 0.09, CHEST, null),
                source(From.BLOCK, "Reactor", 0.08, CHEST, owner),
                source(From.BLOCK, "", 0.07, CHEST, owner));

        assertThat(adding())
                .isEqualTo("Waste, in a container; Ore_A, carried; Ore_B, on the ground; Reactor, a block nearby;"
                        + " a block nearby");
    }

    @Test
    void theSameThingIsNamedOnce() {
        second(source(From.CARRIED, "Ore_A", WEAK, null, guest), source(From.CARRIED, "Ore_A", WEAK, null, guest));

        assertThat(adding()).isEqualTo("Ore_A, carried");
    }

    @Test
    void anItemHasItsNameInThePlayersLanguage() {
        platform.gameItems.names.put("Waste", "sciencecore.radiation.stage");
        platform.players.languages.put(guest.id(), "pt-BR");

        second(source(From.CARRIED, "Waste", WEAK, null, guest));

        assertThat(platform.doseLine.of(guest.id())).contains("Doença").doesNotContain("Waste");
    }

    @Test
    void neitherThePageNorTheLineSaysWhereOrWhose() {
        second(source(From.CONTAINER, "Waste", STRONG, CHEST, owner));

        assertThat(List.of(adding(), platform.doseLine.of(guest.id())))
                .allSatisfy(text -> assertThat(text)
                        .contains("Waste, in a container")
                        .doesNotContain(
                                "4711",
                                "4712",
                                "secretworld",
                                "Griefer",
                                owner.id().value().toString()));
    }

    @Test
    void theLineNamesOnlyTheStrongest() {
        second(source(From.CARRIED, "Ore_A", WEAK, null, guest), source(From.CONTAINER, "Waste", STRONG, CHEST, null));

        assertThat(platform.doseLine.of(guest.id()))
                .startsWith("Radiation is coming in from Waste, in a container: ")
                .doesNotContain("Ore_A");
    }

    @Test
    void theLineOfASickPlayerNamesItToo() {
        platform.radiation.saved.put(guest.id(), new Dose(1.5, Stage.FIRST_SICKNESS, 81, 0, 0, false, 0));

        second(source(From.CARRIED, "Waste", WEAK, null, guest));

        assertThat(platform.doseLine.of(guest.id()))
                .startsWith("Radiation: First sickness, ")
                .endsWith("Coming in: Waste, carried");
    }

    @Test
    void aPlaceIsNamedAfterTheStrongSourcesAndNothingIsNamedOnceItStops() {
        platform.radiation.place = Optional.of(0.67);
        second(source(From.CARRIED, "Ore_A", WEAK, null, guest));
        assertThat(adding()).isEqualTo("Ore_A, carried; this place");
        second();
        assertThat(adding()).isEqualTo("this place");
        assertThat(platform.doseLine.of(guest.id())).startsWith("Radiation is coming in from this place: ");

        platform.radiation.place = Optional.of(0.0);
        second();

        assertThat(adding()).isEqualTo("(not there)");
    }

    @Test
    void theFirstDoseFromSomebodyElsesSourceIsLoggedOnceWithPlaceAndOwner() {
        seconds(3600, source(From.BLOCK, "Reactor", WEAK, CHEST, owner));

        assertThat(logged()).hasSize(1);
        assertThat(logged().getFirst()).contains("Guest", "Reactor", "secretworld", "4711", "64", "-4712", "Griefer");
    }

    @Test
    void anUnknownOwnerIsLoggedAsUnknown() {
        second(source(From.CONTAINER, "Waste", WEAK, CHEST, null));

        assertThat(logged()).hasSize(1);
        assertThat(logged().getFirst()).contains("Waste", "4711").containsIgnoringCase("owner unknown");
    }

    @Test
    void whatAPlayerCarriesOrOwnsIsNotLogged() {
        second(source(From.CARRIED, "Ore_A", WEAK, null, guest), source(From.BLOCK, "Reactor", WEAK, CHEST, guest));

        assertThat(logged()).isEmpty();
    }

    @Test
    void whoStandsAtTheEdgeOfASourceIsLoggedOnce() {
        for (int i = 0; i < 600; i++) {
            second(source(From.BLOCK, "Reactor", WEAK, CHEST, owner));
            second();
        }

        assertThat(logged()).hasSize(1);
    }

    @Test
    void manyNewSourcesMakeOneLineAMinuteAndNoneIsLost() {
        second(source(From.BLOCK, "First", WEAK, CHEST, owner));
        seconds(59, source(From.BLOCK, "Second", WEAK, CHEST, owner), source(From.BLOCK, "Third", WEAK, CHEST, owner));
        assertThat(logged()).hasSize(1);

        seconds(1, source(From.BLOCK, "Second", WEAK, CHEST, owner), source(From.BLOCK, "Third", WEAK, CHEST, owner));
        assertThat(logged()).hasSize(2);
        assertThat(logged().getLast()).contains("Second", "Third").doesNotContain("First");

        for (int x = 0; x < 600; x++) {
            second(source(From.GROUND, "Rolling", WEAK, new BlockSpot("home", x, 64, 0), null));
        }
        assertThat(logged()).hasSizeBetween(3, 12);
    }

    @Test
    void whoComesBackIsLoggedAgain() {
        second(source(From.BLOCK, "Reactor", WEAK, CHEST, owner));

        platform.connectedPublisher.publish(new PlayerLeft(guest));
        second(source(From.BLOCK, "Reactor", WEAK, CHEST, owner));

        assertThat(logged()).hasSize(2);
    }

    @Test
    void whatStillWaitsIsWrittenWhenThePlayerLeavesAndALineNamesAtMostEight() {
        second(source(From.BLOCK, "First", WEAK, CHEST, owner));
        for (int x = 0; x < 20; x++) {
            second(source(From.GROUND, "Rolling", WEAK, new BlockSpot("home", x, 64, 0), null));
        }

        platform.connectedPublisher.publish(new PlayerLeft(guest));

        assertThat(logged()).hasSize(2);
        assertThat(logged().getLast().split("Rolling", -1)).hasSize(1 + 8);
        assertThat(logged().getLast()).endsWith("and 12 more");
    }

    private Reaching source(From from, String item, double rate, BlockSpot spot, PlayerInfo whose) {
        return new Reaching(
                Emission.game(Emission.GAMMA, rate),
                from,
                item,
                Optional.ofNullable(spot),
                Optional.ofNullable(whose).map(PlayerInfo::id));
    }

    private void second(Reaching... reaching) {
        seconds(1, reaching);
    }

    /** What the module does each second, with the sources it does not pass on yet. */
    private void seconds(int count, Reaching... reaching) {
        for (int i = 0; i < count; i++) {
            runtime.get(RadiationService.class).turn(platform.bodies.of(guest.id()), List.of(reaching));
            runtime.get(RadiationLine.class).update(guest.id());
            runtime.get(SourceLog.class).update(guest.id());
        }
    }

    private List<String> logged() {
        List<String> lines = new ArrayList<>(platform.log.lines);
        lines.removeIf(line -> !line.startsWith("INFO Radiation: "));
        return lines;
    }

    private String adding() {
        var tr = new Texts(new BundledTranslations(), platform.players).forServer();
        return platform
                .hub
                .pages()
                .get("sciencecore:radiation")
                .content()
                .apply(PlayerId.of(guest.id().value()))
                .stream()
                .filter(element -> element.id().equals("adding"))
                .map(element -> tr.translate(((Fact) element).value()))
                .findFirst()
                .orElse("(not there)");
    }
}
