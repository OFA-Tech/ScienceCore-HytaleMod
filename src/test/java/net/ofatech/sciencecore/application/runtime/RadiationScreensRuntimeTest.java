package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.controlcore.domain.model.PlayerId;
import net.ofatech.controlcore.domain.model.hub.HubClick;
import net.ofatech.controlcore.domain.model.hub.HubElement;
import net.ofatech.controlcore.domain.model.hub.HubElement.Buttons;
import net.ofatech.controlcore.domain.model.hub.HubElement.Dropdown;
import net.ofatech.controlcore.domain.model.hub.HubElement.Fact;
import net.ofatech.controlcore.domain.model.hub.HubElement.Field;
import net.ofatech.controlcore.domain.model.hub.HubPage;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.api.RadiationApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.application.text.Texts;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.domain.ports.command.Reply;
import net.ofatech.sciencecore.domain.result.Result;
import net.ofatech.sciencecore.fakes.ErrorCode;
import net.ofatech.sciencecore.infrastructure.i18n.BundledTranslations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The Radiation page and the commands that do the same. */
class RadiationScreensRuntimeTest extends RuntimeTestBase {

    private static final String PAGE = "sciencecore:radiation";

    private PlayerInfo admin;
    private PlayerInfo guest;
    private RadiationApi radiation;

    @BeforeEach
    void start() {
        runtime.setup();
        runtime.start();
        admin = platform.players.join("Admin");
        guest = platform.players.join("Guest");
        platform.deniedNodesFor.put(guest.id(), List.of("settings", "admin"));
        radiation = ScienceCoreApi.get().radiation();
    }

    @Test
    void aPlayerSeesTheirOwnDoseAndNoControls() {
        platform.radiation.saved.put(guest.id(), new Dose(1.5, Stage.FIRST_SICKNESS, 80, 0, 40, false, 0.25));

        assertThat(fact(guest, "quick")).isEqualTo("1.5 Gy");
        assertThat(fact(guest, "stage")).isEqualTo("First sickness");
        assertThat(fact(guest, "time-left")).isEqualTo("1:20");
        assertThat(fact(guest, "bar")).isEqualTo("40 of 100 mSv");
        assertThat(fact(guest, "real")).isEqualTo("0.25 mSv");
        assertThat(all(guest, Field.class)).isEmpty();
        assertThat(all(guest, Buttons.class)).isEmpty();
        assertThat(all(guest, Dropdown.class)).isEmpty();
    }

    @Test
    void everyStageSaysWhatComesNext() {
        assertThat(next("a", 0.1, Stage.NONE)).contains("goes away by itself");
        assertThat(next("b", 1, Stage.BEFORE_SICKNESS)).contains("first sickness");
        assertThat(next("c", 0.5, Stage.FIRST_SICKNESS)).startsWith("Recovery");
        assertThat(next("d", 1, Stage.FIRST_SICKNESS)).contains("not the end");
        assertThat(next("e", 1, Stage.FALSE_RECOVERY)).contains("not the end");
        assertThat(next("f", 1, Stage.ILLNESS)).startsWith("Recovery");
        assertThat(next("g", 3, Stage.ILLNESS)).contains("takes health").doesNotContain("death");
        assertThat(next("h", 10, Stage.ILLNESS)).contains("death");
    }

    @Test
    void anUnknownPlaceSaysSoAndAKnownOneHasItsRealAndItsGameRate() {
        assertThat(fact(guest, "place")).isEqualTo("unknown");
        assertThat(fact(guest, "place-game")).isEqualTo("unknown");

        platform.radiation.place = Optional.of(0.67);

        assertThat(fact(guest, "place")).isEqualTo("0.67 mSv per day");
        assertThat(fact(guest, "place-game")).startsWith("8.096 mSv per hour");
    }

    @Test
    void itSaysHowMuchHealingWorksAndWhenRadiationIsOff() {
        assertThat(ids(guest)).doesNotContain("healing", "off");

        radiation.setSlow(guest.id(), 100);
        assertThat(fact(guest, "healing")).startsWith("Half");

        platform.radiation.on = false;
        assertThat(ids(guest)).contains("off").doesNotContain("healing");

        platform.radiation.on = true;
        platform.radiation.saved.put(admin.id(), new Dose(3, Stage.ILLNESS, 100, 60, 0, false, 0));
        assertThat(fact(admin, "healing")).startsWith("None");
    }

    @Test
    void whatOtherModsSayIsOnTheScreenOfThatPlayerAndInTheCommands() {
        assertThat(ids(guest)).noneMatch(id -> id.startsWith("note"));

        platform.radiation.notes.put(guest.id(), List.of(Text.of("Your genes may change."), Text.of("Rest.")));

        assertThat(fact(guest, "note-1")).isEqualTo("Your genes may change.");
        assertThat(fact(guest, "note-2")).isEqualTo("Rest.");
        assertThat(said("sc-dose", guest, Map.of())).contains("\nNote: Your genes may change.\nNote: Rest.");
        assertThat(ids(admin)).noneMatch(id -> id.startsWith("note"));
        press(admin, "player", id(guest));
        assertThat(fact(admin, "note-1")).isEqualTo("Your genes may change.");
    }

    @Test
    void anAdminReadsSetsAndClearsAnotherPlayer() {
        press(admin, "player", id(guest));
        press(admin, "set-quick:" + id(guest), "2");
        press(admin, "set-slow:" + id(guest), "40");

        assertThat(fact(admin, "quick")).isEqualTo("2 Gy");
        assertThat(dose(guest).bar()).isEqualTo(40);
        assertThat(dose(admin)).isEqualTo(Dose.NONE);

        press(admin, "clear:" + id(guest), null);
        assertThat(dose(guest)).isEqualTo(Dose.NONE);
        assertThat(platform.history.changes)
                .hasSize(3)
                .allSatisfy(change -> assertThat(change.who()).contains(admin.id()));
    }

    @Test
    void aControlOfAPlayerWhoLeftDoesNotHitTheAdmin() {
        radiation.setQuick(admin.id(), 2);
        press(admin, "player", id(guest));

        platform.players.leave(guest.id());
        press(admin, "clear:" + id(guest), null);

        assertThat(dose(admin).quick()).isEqualTo(2);
        assertThat(fact(admin, "quick")).isEqualTo("2 Gy");
    }

    @Test
    void theAdminsChoiceIsForgottenWhenTheyLeave() {
        radiation.setQuick(guest.id(), 2);
        press(admin, "player", id(guest));
        assertThat(fact(admin, "quick")).isEqualTo("2 Gy");

        platform.connectedPublisher.publish(new PlayerLeft(admin));

        assertThat(fact(admin, "quick")).isEqualTo("0 Gy");
    }

    @Test
    void aPlayerWhoPressesAHiddenControlChangesNothing() {
        radiation.setQuick(guest.id(), 2);
        radiation.setQuick(admin.id(), 3);

        press(guest, "clear:" + id(guest), null);
        press(guest, "set-quick:" + id(guest), "0");
        press(guest, "player", id(admin));

        assertThat(dose(guest).quick()).isEqualTo(2);
        assertThat(fact(guest, "quick")).isEqualTo("2 Gy");
    }

    @Test
    void aWrongNumberIsRefusedWithAMessage() {
        for (String wrong : List.of("much", "-1", "NaN", "", "1001")) {
            assertThat(press(admin, "set-quick:" + id(admin), wrong))
                    .as(wrong)
                    .isEqualTo("That number can't be used. The most is 1000.");
        }
        assertThat(dose(admin)).isEqualTo(Dose.NONE);
    }

    @Test
    void theCommandsSayAndDoTheSame() {
        assertThat(said("sc-dose-set", admin, Map.of("player", guest, "kind", "Quick", "amount", 2.0)))
                .contains("Quick dose: 2 Gy");
        said("sc-dose-set", admin, Map.of("player", guest, "kind", "slow", "amount", 40.0));

        assertThat(said("sc-dose", guest, Map.of()))
                .contains("Quick dose: 2 Gy")
                .contains("40 of 100 mSv")
                .contains(": unknown");
        assertThat(said("sc-dose-of", admin, Map.of("player", guest)))
                .startsWith("Guest")
                .contains("Quick dose: 2 Gy");

        assertThat(said("sc-dose-clear", admin, Map.of("player", guest))).contains("Quick dose: 0 Gy");
        assertThat(dose(guest)).isEqualTo(Dose.NONE);
    }

    @Test
    void theCommandsRefuseOtherPlayersAndUnknownKinds() {
        List<Result<Reply>> refused = List.of(
                run("sc-dose-of", guest, Map.of("player", admin)),
                run("sc-dose-set", guest, Map.of("player", guest, "kind", "quick", "amount", 0.0)),
                run("sc-dose-clear", guest, Map.of("player", guest)));
        assertThat(refused)
                .allSatisfy(result -> assertThat(ErrorCode.of(result)).isEqualTo("Radiation.Forbidden"));

        assertThat(ErrorCode.of(run("sc-dose-set", admin, Map.of("player", guest, "kind", "fast", "amount", 1.0))))
                .isEqualTo("Radiation.BadKind");
        assertThat(dose(guest)).isEqualTo(Dose.NONE);
    }

    private String next(String name, double quick, Stage stage) {
        PlayerInfo player = platform.players.join(name);
        platform.radiation.saved.put(player.id(), new Dose(quick, stage, 10, 0, 0, false, 0));
        return fact(player, "next");
    }

    private Dose dose(PlayerInfo player) {
        return radiation.dose(player.id()).value();
    }

    private static String id(PlayerInfo player) {
        return player.id().value().toString();
    }

    private Result<Reply> run(String command, PlayerInfo player, Map<String, Object> args) {
        return platform.commands.run(command, player, args);
    }

    private String said(String command, PlayerInfo player, Map<String, Object> args) {
        Result<Reply> result = run(command, player, args);
        assertThat(ErrorCode.of(result)).as(command).isEqualTo("(success)");
        return result.value().text().orElseThrow();
    }

    private HubPage page() {
        HubPage page = platform.hub.pages().get(PAGE);
        assertThat(page).as("the Radiation page").isNotNull();
        return page;
    }

    private List<HubElement> shown(PlayerInfo player) {
        return page().content().apply(PlayerId.of(player.id().value()));
    }

    private String press(PlayerInfo player, String elementId, String value) {
        return words(page().onClick()
                .apply(new HubClick(PlayerId.of(player.id().value()), PAGE, elementId, Optional.ofNullable(value)))
                .notice());
    }

    private List<String> ids(PlayerInfo player) {
        return shown(player).stream().map(HubElement::id).toList();
    }

    private String fact(PlayerInfo player, String id) {
        return all(player, Fact.class).stream()
                .filter(fact -> fact.id().equals(id))
                .map(fact -> words(fact.value()))
                .findFirst()
                .orElse("(no " + id + ")");
    }

    private <T extends HubElement> List<T> all(PlayerInfo player, Class<T> type) {
        return shown(player).stream().filter(type::isInstance).map(type::cast).toList();
    }

    private String words(Text text) {
        return new Texts(new BundledTranslations(), platform.players)
                .forServer()
                .translate(text);
    }
}
