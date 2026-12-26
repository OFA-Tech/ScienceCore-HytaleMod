package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import net.ofatech.controlcore.domain.model.PlayerId;
import net.ofatech.controlcore.domain.model.hub.HubClick;
import net.ofatech.controlcore.domain.model.hub.HubElement;
import net.ofatech.controlcore.domain.model.hub.HubElement.Buttons;
import net.ofatech.controlcore.domain.model.hub.HubElement.CardGrid;
import net.ofatech.controlcore.domain.model.hub.HubElement.Dropdown;
import net.ofatech.controlcore.domain.model.hub.HubElement.Fact;
import net.ofatech.controlcore.domain.model.hub.HubElement.Field;
import net.ofatech.controlcore.domain.model.hub.HubElement.Paragraph;
import net.ofatech.controlcore.domain.model.hub.HubPage;
import net.ofatech.controlcore.domain.model.hub.HubReply;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.api.MaterialsApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.application.text.Texts;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.infrastructure.i18n.BundledTranslations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MaterialsPageRuntimeTest extends RuntimeTestBase {

    private static final String PAGE = "sciencecore:materials";
    private static final String IRON = "sciencecore:iron";
    private static final String DENSITY = "sciencecore:density";

    private PlayerInfo admin;
    private PlayerInfo guest;
    private MaterialsApi materials;

    @BeforeEach
    void start() {
        runtime.setup();
        runtime.start();
        admin = platform.players.join("Admin");
        guest = platform.players.join("Guest");
        platform.deniedNodesFor.put(guest.id(), List.of("admin"));
        materials = ScienceCoreApi.get().materials();
    }

    @Test
    void everyoneMaySeeItAndItLeavesWithTheMod() {
        HubPage page = platform.hub.pages().get(PAGE);
        assertThat(page.visibleTo().test(PlayerId.of(guest.id().value()))).isTrue();
        assertThat(words(page.name())).isEqualTo("Materials");
        assertThat(cards(open(guest))).isNotEmpty();

        runtime.shutdown();

        assertThat(platform.hub.pages()).isEmpty();
    }

    @Test
    void controlCoresHubTakesThePageAndGivesItsContentToAPlayer() {
        PlayerId player = PlayerId.of(guest.id().value());

        assertThat(platform.hub.api.visibleTo(player))
                .extracting(HubPage::id)
                .containsExactly(PAGE, "sciencecore:radiation");
        assertThat(platform.hub.api.isEnabled(PAGE)).isTrue();
        assertThat(platform.hub.api.content(player, PAGE).value()).isNotEmpty();
        assertThat(platform.log.lines).noneMatch(line -> line.startsWith("ERROR") || line.startsWith("WARN"));
    }

    @Test
    void aSearchIsKeptUntilThePlayerLeaves() {
        press(open(guest), "search", "iron");
        assertThat(cards(open(guest))).containsExactly(IRON);
        assertThat(cards(open(admin))).hasSize(30);

        platform.connectedPublisher.publish(new PlayerLeft(guest));

        assertThat(cards(open(guest))).hasSize(30);
    }

    @Test
    void aLongListIsCutAndSaysSo() {
        Viewer hub = open(guest);

        assertThat(cards(hub)).hasSize(30);
        assertThat(all(hub, Paragraph.class))
                .extracting(line -> words(line.text()))
                .containsExactly("Showing 30 of 178. Search to find the others.");
    }

    @Test
    void searchFindsANameASymbolAndAnIdAndStaysAfterACardWasOpened() {
        Viewer hub = open(guest);

        press(hub, "search", "IRON");
        assertThat(cards(hub)).containsExactly(IRON);
        press(hub, "search", "fe");
        assertThat(cards(hub)).contains(IRON);
        press(hub, "search", "sciencecore:iron");
        hub.card = IRON;
        hub.card = null;

        assertThat(cards(hub)).containsExactly(IRON);
        press(hub, "search", "nothing like this");
        assertThat(cards(hub)).isEmpty();
        press(hub, "search", "");
        assertThat(cards(hub)).hasSize(30);
    }

    @Test
    void theListCanShowOneSort() {
        Viewer hub = open(guest);

        press(hub, "type", "FANTASY");

        assertThat(cards(hub))
                .containsExactlyInAnyOrder(
                        "sciencecore:adamantite",
                        "sciencecore:mithril",
                        "sciencecore:onyxium",
                        "sciencecore:prisma",
                        "sciencecore:void-tar",
                        "sciencecore:slime",
                        "sciencecore:red-slime",
                        "sciencecore:poison");
    }

    @Test
    void aValueSaysItsUnitItsSourceAndWhatWasCorrected() {
        Viewer hub = opened(guest, "sciencecore:oxygen");

        assertThat(fact(hub, "value:sciencecore:oxygen/" + DENSITY))
                .contains("g/cm³")
                .contains("Los Alamos National Laboratory")
                .contains("corrected from")
                .contains("g/L");
    }

    @Test
    void aHalfLifeIsOnTheCardInYearsWithItsSource() {
        assertThat(fact(
                        opened(guest, "sciencecore:uranium-235"),
                        "value:sciencecore:uranium-235/sciencecore:half-life"))
                .isEqualTo("704000000 yr (U.S. Geological Survey)");
        assertThat(fact(opened(guest, "sciencecore:uranium"), "value:sciencecore:uranium/sciencecore:half-life"))
                .isEqualTo("unknown");
    }

    @Test
    void aLiquidIdIsShownAsItWasWritten() {
        assertThat(fact(opened(guest, "sciencecore:water"), "liquids:sciencecore:water"))
                .contains("Water_Source");
    }

    @Test
    void anUnknownValueSaysSoAndIsNever0() {
        Viewer hub = opened(guest, "sciencecore:mithril");

        assertThat(fact(hub, "value:sciencecore:mithril/" + DENSITY)).isEqualTo("unknown");
    }

    @Test
    void ammoniaIsAGasAtRoomTemperatureAndItsDensityIsUnknown() {
        Viewer hub = opened(guest, "sciencecore:ammonia");

        assertThat(fact(hub, "value:sciencecore:ammonia/" + DENSITY)).isEqualTo("unknown");
        assertThat(fact(hub, "value:sciencecore:ammonia/sciencecore:boiling-point"))
                .contains("239.8 K")
                .contains("a gas at room temperature")
                .contains("NIOSH Pocket Guide (CDC)");
    }

    @Test
    void aPredictedValueSaysSo() {
        assertThat(fact(opened(guest, "sciencecore:oganesson"), "value:sciencecore:oganesson/" + DENSITY))
                .contains("predicted");
    }

    @Test
    void onlyAdminsGetTheControls() {
        Viewer hub = opened(guest, IRON);
        assertThat(all(hub, Field.class)).isEmpty();
        assertThat(all(hub, Dropdown.class)).isEmpty();
        assertThat(all(hub, Buttons.class)).isEmpty();
        assertThat(fact(hub, "items:" + IRON + "/bar")).contains("Ingredient_Bar_Iron");

        assertThat(all(opened(admin, IRON), Field.class)).isNotEmpty();
    }

    @Test
    void aPlayerWhoPressesAHiddenControlChangesNothing() {
        materials.addItem("mymod", 0, "MyMod_Iron_Bar", IRON, "bar");
        double before = materials.value(IRON, DENSITY).orElseThrow().low();
        Viewer hub = opened(guest, IRON);

        press(hub, "set:" + IRON + "/" + DENSITY, "9.5");
        press(hub, "reset:" + IRON + "/" + DENSITY, null);
        press(hub, "item:" + IRON + "/bar", "MyMod_Iron_Bar");

        assertThat(materials.value(IRON, DENSITY).orElseThrow().low()).isEqualTo(before);
        assertThat(materials.preferredItem(IRON, "bar")).contains("Ingredient_Bar_Iron");
        assertThat(platform.history.changes).isEmpty();
    }

    @Test
    void anAdminSetsAValueAndTakesItBack() {
        double before = materials.value(IRON, DENSITY).orElseThrow().low();
        Viewer hub = opened(admin, IRON);

        press(hub, "set:" + IRON + "/" + DENSITY, "9.5");
        assertThat(materials.value(IRON, DENSITY).orElseThrow().low()).isEqualTo(9.5);
        assertThat(fact(hub, "value:" + IRON + "/" + DENSITY)).contains("9.5").contains("set on this server");
        assertThat(platform.history.changes)
                .singleElement()
                .satisfies(change -> assertThat(change.who()).contains(admin.id()));

        press(hub, "reset:" + IRON + "/" + DENSITY, null);
        assertThat(materials.value(IRON, DENSITY).orElseThrow().low()).isEqualTo(before);
    }

    @Test
    void aWrongNumberIsRefusedWithAMessage() {
        double before = materials.value(IRON, DENSITY).orElseThrow().low();
        Viewer hub = opened(admin, IRON);

        for (String wrong : List.of("heavy", "0", "-1", "NaN", "")) {
            assertThat(words(press(hub, "set:" + IRON + "/" + DENSITY, wrong).notice()))
                    .as(wrong)
                    .isEqualTo("Write a number above 0.");
        }

        assertThat(materials.value(IRON, DENSITY).orElseThrow().low()).isEqualTo(before);
    }

    @Test
    void anAdminChoosesTheItemMachinesMake() {
        materials.addItem("mymod", 0, "MyMod_Iron_Bar", IRON, "bar");
        Viewer hub = opened(admin, IRON);

        press(hub, "item:" + IRON + "/bar", "MyMod_Iron_Bar");
        assertThat(materials.preferredItem(IRON, "bar")).contains("MyMod_Iron_Bar");

        press(hub, "item:" + IRON + "/bar", "default");
        assertThat(materials.preferredItem(IRON, "bar")).contains("Ingredient_Bar_Iron");
    }

    @Test
    void aChoiceCanBeTakenBackAfterItsModIsGone() {
        var link = materials.addItem("mymod", 0, "MyMod_Iron_Dust", IRON, "dust");
        Viewer hub = opened(admin, IRON);
        press(hub, "item:" + IRON + "/dust", "MyMod_Iron_Dust");

        link.close();

        assertThat(fact(hub, "items:" + IRON + "/dust")).isEqualTo("-");
        press(hub, "item:" + IRON + "/dust", "default");
        materials.addItem("another", 0, "Another_Iron_Dust", IRON, "dust");
        materials.addItem("mymod", 0, "MyMod_Iron_Dust", IRON, "dust");
        assertThat(materials.preferredItem(IRON, "dust")).contains("Another_Iron_Dust");
    }

    @Test
    void aPlayerCannotTakeBackWhatAnAdminChose() {
        materials.addItem("mymod", 0, "MyMod_Iron_Bar", IRON, "bar");
        materials.setValue(IRON, DENSITY, 9.5);
        materials.setPreferredItem(IRON, "bar", "MyMod_Iron_Bar");
        Viewer hub = opened(guest, IRON);

        press(hub, "reset:" + IRON + "/" + DENSITY, null);
        press(hub, "item:" + IRON + "/bar", "default");

        assertThat(materials.value(IRON, DENSITY).orElseThrow().low()).isEqualTo(9.5);
        assertThat(materials.preferredItem(IRON, "bar")).contains("MyMod_Iron_Bar");
    }

    @Test
    void anAdminWhoLosesTheRightChangesNothing() {
        double before = materials.value(IRON, DENSITY).orElseThrow().low();
        Viewer hub = opened(admin, IRON);
        platform.deniedNodesFor.put(admin.id(), platform.deniedNodesFor.get(guest.id()));

        press(hub, "set:" + IRON + "/" + DENSITY, "9.5");

        assertThat(materials.value(IRON, DENSITY).orElseThrow().low()).isEqualTo(before);
    }

    private Viewer open(PlayerInfo player) {
        return new Viewer(
                platform.hub.pages().get(PAGE), PlayerId.of(player.id().value()));
    }

    private Viewer opened(PlayerInfo player, String material) {
        Viewer hub = open(player);
        press(hub, "search", material);
        hub.card = material;
        return hub;
    }

    private static HubReply press(Viewer hub, String elementId, String value) {
        return hub.page.onClick().apply(new HubClick(hub.player, PAGE, elementId, Optional.ofNullable(value)));
    }

    /** The page as ControlCore shows it to one player: the list, or what one card opens. */
    private static final class Viewer {

        private final HubPage page;
        private final PlayerId player;
        private String card;

        private Viewer(HubPage page, PlayerId player) {
            this.page = page;
            this.player = player;
        }

        private List<HubElement> shown() {
            List<HubElement> elements = page.content().apply(player);
            return card == null
                    ? elements
                    : elements.stream()
                            .filter(CardGrid.class::isInstance)
                            .map(CardGrid.class::cast)
                            .findFirst()
                            .orElseThrow()
                            .details()
                            .get(card);
        }
    }

    private static List<String> cards(Viewer hub) {
        return all(hub, CardGrid.class).stream()
                .flatMap(grid -> grid.cards().stream())
                .map(HubElement.Card::id)
                .toList();
    }

    private String fact(Viewer hub, String id) {
        return all(hub, Fact.class).stream()
                .filter(fact -> fact.id().equals(id))
                .map(fact -> words(fact.value()))
                .findFirst()
                .orElseThrow();
    }

    private String words(Text text) {
        return new Texts(new BundledTranslations(), platform.players)
                .forServer()
                .translate(text);
    }

    private static <T extends HubElement> List<T> all(Viewer hub, Class<T> type) {
        return hub.shown().stream().filter(type::isInstance).map(type::cast).toList();
    }
}
