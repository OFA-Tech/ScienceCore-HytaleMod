package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.ofatech.controlcore.api.HistoryApi;
import net.ofatech.controlcore.application.history.ChangeHistory;
import net.ofatech.controlcore.application.history.HistoryEditor;
import net.ofatech.controlcore.application.players.PlayerDirectory;
import net.ofatech.controlcore.application.runtime.HistoryApiService;
import net.ofatech.controlcore.application.settings.SettingPermissionPolicy;
import net.ofatech.controlcore.application.text.Texts;
import net.ofatech.controlcore.domain.model.history.ChangeRecord;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.controlcore.domain.ports.config.ChangeLogStore;
import net.ofatech.controlcore.domain.ports.event.EventPublisher;
import net.ofatech.controlcore.domain.ports.game.Permissions;
import net.ofatech.controlcore.domain.ports.game.PlayerData;
import net.ofatech.controlcore.domain.ports.game.Players;
import net.ofatech.controlcore.domain.ports.mods.ModCatalog;
import net.ofatech.controlcore.domain.ports.system.Log;
import net.ofatech.controlcore.domain.ports.system.Translations;
import net.ofatech.controlcore.domain.result.Result;
import net.ofatech.sciencecore.api.MaterialsApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.event.MaterialChanged;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.ValueKind;
import net.ofatech.sciencecore.domain.result.ErrorType;
import net.ofatech.sciencecore.fakes.Empty;
import net.ofatech.sciencecore.fakes.FakePlatform;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore.ControlCoreHistory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Undoes through ControlCore's own History, so its refusals and its entry for the undo are the real ones. */
class MaterialUndoTest extends RuntimeTestBase {

    private static final String MOD = "OFATech:ScienceCore";
    private static final String MITHRIL = "sciencecore:mithril";
    private static final String DENSITY = "sciencecore:density";
    private static final String DIESEL = "technicalcore:diesel";
    private static final String TARGET = MITHRIL + "/" + DENSITY;

    private final Set<PlayerId> controlCoreAdmins = new HashSet<>();
    private final ChangeHistory stored = new ChangeHistory(
            Empty.of(ChangeLogStore.class),
            () -> Instant.parse("2026-01-01T00:00:00Z"),
            Empty.of(EventPublisher.class),
            Empty.of(Log.class));
    private final HistoryApi history = history();
    private PlayerInfo admin;
    private MaterialsApi materials;
    private ModRuntime next;

    @BeforeEach
    void start() {
        platform.usedHistory = new ControlCoreHistory(history, platform.log);
        runtime.setup();
        runtime.start();
        admin = platform.players.join("Admin");
        controlCoreAdmins.add(admin.id());
        materials = ScienceCoreApi.get().materials();
    }

    @AfterEach
    void stopTheSecond() {
        if (next != null) {
            next.shutdown();
        }
    }

    @Test
    void theExactValueFromBeforeIsBack() {
        materials.setValue(MITHRIL, DENSITY, 7.123456789012345);
        materials.setValue(MITHRIL, DENSITY, 9);

        assertThat(undoNewest()).isEmpty();

        assertThat(number()).contains(7.123456789012345);
    }

    @Test
    void undoingTheFirstChangeRemovesTheServersValue() throws IOException {
        materials.setValue(MITHRIL, DENSITY, 9);

        assertThat(undoNewest()).isEmpty();

        assertThat(number()).isEmpty();
        assertThat(Files.readString(platform.materialFile)).contains("{\"values\":{},\"items\":{}}");
    }

    @Test
    void undoingAResetBringsTheServersValueBack() {
        materials.setValue(MITHRIL, DENSITY, 9);
        materials.resetValue(MITHRIL, DENSITY);

        assertThat(undoNewest()).isEmpty();

        assertThat(number()).contains(9.0);
    }

    @Test
    void theItemFromBeforeIsBack() {
        link("Mod_Bar_A");
        link("Mod_Bar_B");
        materials.setPreferredItem(MITHRIL, "bar", "Mod_Bar_A");
        materials.setPreferredItem(MITHRIL, "bar", "Mod_Bar_B");
        assertThat(undoNewest()).isEmpty();
        assertThat(materials.preferredItem(MITHRIL, "bar")).contains("Mod_Bar_A");

        materials.resetPreferredItem(MITHRIL, "bar");
        assertThat(undoNewest()).isEmpty();
        assertThat(savedFile()).contains("\"bar\":\"Mod_Bar_A\"");
    }

    @Test
    void undoingTheFirstChoiceOfAnItemLeavesNoChoice() {
        link("Mod_Bar_A");
        materials.setPreferredItem(MITHRIL, "bar", "Mod_Bar_A");

        assertThat(undoNewest()).isEmpty();

        assertThat(savedFile()).contains("\"items\":{}");
    }

    @Test
    void aValueChangedAgainIsNotOverwritten() {
        materials.setValue(MITHRIL, DENSITY, 8);
        long first = newest().id();
        materials.setValue(MITHRIL, DENSITY, 9);

        assertThat(undo(first)).contains("History.Changed");
        assertThat(number()).contains(9.0);

        assertThat(undoNewest()).isEmpty();
        assertThat(undo(first)).as("once the newer one is undone").isEmpty();
        assertThat(number()).isEmpty();
    }

    @Test
    void aValueChangedOutsideHistoryIsNotOverwritten() throws IOException {
        materials.setValue(MITHRIL, DENSITY, 8);
        materials.setValue(MITHRIL, DENSITY, 9);
        Files.writeString(platform.materialFile, savedFile().replace("9.0", "9.5"));
        restart();

        assertThat(undoNewest()).contains("Materials.ChangedSince");

        assertThat(number()).contains(9.5);
        assertThat(newest().isRollback()).isFalse();
    }

    @Test
    void anItemChangedOutsideHistoryIsNotOverwritten() throws IOException {
        link("Mod_Bar_A");
        materials.setPreferredItem(MITHRIL, "bar", "Mod_Bar_A");
        Files.writeString(platform.materialFile, savedFile().replace("Mod_Bar_A", "Mod_Bar_B"));
        restart();

        assertThat(undoNewest()).contains("Materials.ChangedSince");

        assertThat(savedFile()).contains("\"bar\":\"Mod_Bar_B\"");
    }

    @Test
    void aTargetThatCannotBeReadChangesNothing() {
        materials.setValue(MITHRIL, DENSITY, 9);
        record(MITHRIL, "value|8.0|9.0");

        assertThat(undoNewest()).contains("Materials.CannotUndo");

        assertThat(number()).contains(9.0);
    }

    @Test
    void controlCoreGetsTheCategoryOfARefusal() {
        materials.setValue(MITHRIL, DENSITY, 9);
        platform.deniedNodesFor.put(admin.id(), List.of("admin"));

        Result<String> refused = history.actingFor(cc(admin)).rollback(newest().id());

        assertThat(refused.error().type()).isEqualTo(net.ofatech.controlcore.domain.result.ErrorType.FORBIDDEN);
    }

    /** They are passed on by name. */
    @ParameterizedTest
    @EnumSource(ErrorType.class)
    void controlCoreKnowsEveryCategory(ErrorType type) {
        assertThat(net.ofatech.controlcore.domain.result.ErrorType.values())
                .extracting(Enum::name)
                .contains(type.name());
    }

    @Test
    void aMaterialThatIsGoneIsRefusedAlsoOnTheWayToTheDefault() {
        Subscription diesel = addDiesel();
        materials.setValue(DIESEL, DENSITY, 0.9);
        diesel.close();

        assertThat(undoNewest()).contains("Materials.Unknown");

        addDiesel();
        assertThat(materials.value(DIESEL, DENSITY).orElseThrow().low()).isEqualTo(0.9);
    }

    @Test
    void aKindOfValueThatIsGoneIsRefused() {
        String kind = "technicalcore:heating-value";
        Subscription added =
                materials.addKind("technicalcore", 0, new ValueKind(kind, Text.of("Heating value"), "MJ/kg"));
        materials.setValue(MITHRIL, kind, 42);
        added.close();

        assertThat(undoNewest()).contains("Materials.UnknownKind");

        assertThat(savedFile()).contains("42.0");
    }

    @Test
    void anItemThatIsNoLongerLinkedIsRefused() {
        Subscription first = link("Mod_Bar_A");
        link("Mod_Bar_B");
        materials.setPreferredItem(MITHRIL, "bar", "Mod_Bar_A");
        materials.setPreferredItem(MITHRIL, "bar", "Mod_Bar_B");
        first.close();

        assertThat(undoNewest()).contains("Materials.NotThatItem");

        assertThat(materials.preferredItem(MITHRIL, "bar")).contains("Mod_Bar_B");
    }

    @Test
    void whoMayNotChangeMaterialsMayNotUndoThem() {
        materials.setValue(MITHRIL, DENSITY, 9);
        platform.deniedNodesFor.put(admin.id(), List.of("admin"));

        assertThat(undo(history.actingFor(cc(admin)), newest().id())).contains("Materials.Forbidden");

        assertThat(number()).contains(9.0);
    }

    /** The accepted limit of SC-035. */
    @Test
    void anAdminOfThisModAloneCannotUndoFromHistory() {
        controlCoreAdmins.clear();
        materials.actingFor(admin.id()).setValue(MITHRIL, DENSITY, 9);

        assertThat(undo(history.actingFor(cc(admin)), newest().id())).contains("History.Forbidden");

        assertThat(number()).contains(9.0);
    }

    @Test
    void anUndoIsOneEntryUnderWhoeverUndidIt() {
        materials.setValue(MITHRIL, DENSITY, 9);
        long changed = newest().id();

        assertThat(undo(history.actingFor(cc(admin)), changed)).isEmpty();

        assertThat(stored.newestFirst()).hasSize(2);
        assertThat(newest().undoes()).isEqualTo(changed);
        assertThat(newest().actor().player()).contains(cc(admin));
        assertThat(newest().oldValue()).isEqualTo("9.0 g/cm³");
        assertThat(newest().newValue()).isEqualTo("(default)");
        assertThat(undo(changed)).contains("History.AlreadyRolledBack");
    }

    @Test
    void aFileWithAMistakeIsNotWrittenOverByAnUndo() throws IOException {
        materials.setValue(MITHRIL, DENSITY, 9);
        String broken = savedFile().replace("9.0", "-9.0");
        Files.writeString(platform.materialFile, broken);
        restart();

        assertThat(undoNewest()).contains("Materials.Unreadable");

        assertThat(savedFile()).isEqualTo(broken);
        assertThat(newest().isRollback()).isFalse();
    }

    @Test
    void anUndoThatCannotBeSavedChangesNothingAndMayBeTriedAgain() throws IOException {
        materials.setValue(MITHRIL, DENSITY, 9);
        Path file = platform.materialFile;
        Files.delete(file);
        Path inTheWay = Files.createDirectories(file.resolve("in-the-way"));

        assertThat(undoNewest()).isPresent();
        assertThat(number()).contains(9.0);
        assertThat(newest().isRollback()).isFalse();

        Files.delete(inTheWay);
        Files.delete(file);
        assertThat(undoNewest()).isEmpty();
        assertThat(number()).isEmpty();
    }

    @Test
    void anEntryWithoutUndoDataCannotBeUndone() {
        materials.setValue(MITHRIL, DENSITY, 9);
        record("");

        assertThat(undoNewest()).contains("History.NoRollback");

        assertThat(number()).contains(9.0);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "nonsense",
                "other|8.0|9.0",
                "value|8.0",
                "value|8.0|9.0|1",
                "value|much|9.0",
                "value|-8.0|9.0",
                "value|NaN|9.0",
                "value|8.0|much"
            })
    void undoDataThatCannotBeReadChangesNothing(String undo) {
        materials.setValue(MITHRIL, DENSITY, 9);
        record(undo);

        assertThat(undoNewest()).contains("Materials.CannotUndo");

        assertThat(number()).contains(9.0);
    }

    @Test
    void anUndoIsAnnouncedAndAListenerThatFailsDoesNotStopIt() {
        materials.setValue(MITHRIL, DENSITY, 9);
        List<MaterialChanged> heard = new ArrayList<>();
        ScienceCoreApi.get().events().subscribe(MaterialChanged.class, event -> {
            heard.add(event);
            throw new IllegalStateException("a listener's own mistake");
        });

        assertThat(undoNewest()).isEmpty();

        assertThat(heard).containsExactly(new MaterialChanged(MITHRIL));
        assertThat(newest().isRollback()).isTrue();
    }

    @Test
    void anOldEntryCanBeUndoneAfterARestartButNotWhileWeAreOff() {
        materials.setValue(MITHRIL, DENSITY, 8);
        materials.setValue(MITHRIL, DENSITY, 9);
        runtime.shutdown();
        assertThat(undoNewest()).contains("History.ModGone");

        restart();

        assertThat(undoNewest()).isEmpty();
        assertThat(number()).contains(8.0);
    }

    private Optional<Double> number() {
        return materials.value(MITHRIL, DENSITY).map(value -> value.low());
    }

    private ChangeRecord newest() {
        return stored.newestFirst().getFirst();
    }

    /** The newest change that is not itself an undo. */
    private Optional<String> undoNewest() {
        Set<Long> undone = stored.rolledBackIds();
        return undo(stored.newestFirst().stream()
                .filter(entry -> !entry.isRollback() && !undone.contains(entry.id()))
                .findFirst()
                .orElseThrow()
                .id());
    }

    private Optional<String> undo(long id) {
        return undo(history, id);
    }

    /** The code of the refusal; empty when it was undone. */
    private static Optional<String> undo(HistoryApi as, long id) {
        Result<String> done = as.rollback(id);
        return done.isSuccess() ? Optional.empty() : Optional.of(done.error().code());
    }

    private void record(String undo) {
        record(TARGET, undo);
    }

    private void record(String target, String undo) {
        assertThat(history.record(MOD, Optional.empty(), target, Text.of("Mithril"), "8", "9", false, undo)
                        .isSuccess())
                .isTrue();
    }

    private Subscription addDiesel() {
        return materials.add("technicalcore", 0, Material.compound(DIESEL, Text.of("Diesel")));
    }

    private Subscription link(String item) {
        return materials.addItem("mod", 0, item, MITHRIL, "bar");
    }

    private String savedFile() {
        try {
            return Files.readString(platform.materialFile);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void restart() {
        runtime.shutdown();
        FakePlatform current = new FakePlatform();
        current.materialFile = platform.materialFile;
        current.usedHistory = platform.usedHistory;
        next = new ModRuntime(current, RuntimeTestBase.class.getClassLoader());
        next.setup();
        next.start();
        materials = ScienceCoreApi.get().materials();
    }

    private static net.ofatech.controlcore.domain.model.PlayerId cc(PlayerInfo player) {
        return net.ofatech.controlcore.domain.model.PlayerId.of(player.id().value());
    }

    /** What is null serves only changes ControlCore itself makes. */
    private HistoryApi history() {
        Permissions permissions = (player, node) -> controlCoreAdmins.contains(PlayerId.of(player.value()));
        ModCatalog mods = (ModCatalog) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {ModCatalog.class}, (proxy, method, args) -> {
                    if (!method.getName().equals("runningId")) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    return Optional.of(MOD).filter(id -> id.equalsIgnoreCase((String) args[0]));
                });
        PlayerData names = (PlayerData) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {PlayerData.class},
                (proxy, method, args) -> Optional.of("Admin"));
        Texts texts = new Texts(Empty.of(Translations.class), Empty.of(Players.class));
        HistoryEditor editor = new HistoryEditor(
                stored,
                null,
                null,
                null,
                new SettingPermissionPolicy(null, permissions, null, null),
                null,
                permissions,
                texts,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                mods,
                null,
                null,
                null);
        return new HistoryApiService(
                editor, texts, new PlayerDirectory(Empty.of(Players.class), names, null, null), stored, mods);
    }
}
