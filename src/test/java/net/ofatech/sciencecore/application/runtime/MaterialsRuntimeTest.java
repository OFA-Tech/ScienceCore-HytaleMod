package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.api.MaterialsApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.event.MaterialChanged;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.Material.Part;
import net.ofatech.sciencecore.domain.model.material.MaterialValue;
import net.ofatech.sciencecore.domain.model.material.MaterialValue.Basis;
import net.ofatech.sciencecore.domain.model.material.ValueKind;
import net.ofatech.sciencecore.fakes.ErrorCode;
import net.ofatech.sciencecore.fakes.FakeHistory;
import net.ofatech.sciencecore.fakes.FakePlatform;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MaterialsRuntimeTest extends RuntimeTestBase {

    private static final String MITHRIL = "sciencecore:mithril";
    private static final String DENSITY = "sciencecore:density";
    private static final String DIESEL = "technicalcore:diesel";
    private static final MaterialValue OWN = MaterialValue.of(0.85, "TechnicalCore");

    private PlayerInfo admin;
    private PlayerInfo guest;
    private MaterialsApi materials;
    private ModRuntime next;

    @BeforeEach
    void start() {
        runtime.setup();
        runtime.start();
        admin = platform.players.join("Admin");
        guest = platform.players.join("Guest");
        platform.deniedNodesFor.put(guest.id(), List.of("settings", "admin"));
        materials = ScienceCoreApi.get().materials();
    }

    @AfterEach
    void stopTheSecond() {
        if (next != null) {
            next.shutdown();
        }
    }

    @Test
    void theListStartsWithTheMaterialsHytaleHasAndElevenKindsOfValue() {
        assertThat(materials.all())
                .extracting(Material::id)
                .contains(
                        "sciencecore:water",
                        "sciencecore:lava",
                        "sciencecore:bronze",
                        "sciencecore:adamantite",
                        MITHRIL,
                        "sciencecore:onyxium",
                        "sciencecore:prisma");
        assertThat(materials.kinds())
                .extracting(ValueKind::id)
                .containsExactly(
                        "sciencecore:atomic-weight",
                        "sciencecore:boiling-point",
                        DENSITY,
                        "sciencecore:half-life",
                        "sciencecore:heat-of-evaporation",
                        "sciencecore:heat-of-melting",
                        "sciencecore:heat-to-melting-point",
                        "sciencecore:higher-heating-value-mass",
                        "sciencecore:higher-heating-value-volume",
                        "sciencecore:melting-point",
                        "sciencecore:specific-heat");
        assertThat(materials.find(" ScienceCore:Mithril ").orElseThrow().id()).isEqualTo(MITHRIL);
    }

    @Test
    void anUnknownValueIsEmptyAndNeverZero() {
        assertThat(materials.value(MITHRIL, DENSITY)).isEmpty();
        assertThat(materials.find(MITHRIL).orElseThrow().values()).isEmpty();
        assertThat(materials.value("sciencecore:nothing", DENSITY)).isEmpty();
        assertThat(materials.value("not an id", DENSITY)).isEmpty();
        assertThat(materials.find("not an id")).isEmpty();
        assertThatThrownBy(() -> MaterialValue.of(0, "nobody")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> MaterialValue.of(Double.NaN, "nobody")).isInstanceOf(DomainException.class);
    }

    @Test
    void anAdminBeatsAnAddonAndAnAddonBeatsTheMaterialInEveryOrder() {
        List<Supplier<Object>> steps = List.of(
                () -> addDiesel(DIESEL),
                () -> materials.changeValue("addon-b", 0, DIESEL, DENSITY, MaterialValue.of(2, "b")),
                () -> materials.changeValue("addon-a", 0, DIESEL, DENSITY, MaterialValue.of(1, "a")));
        for (List<Integer> order : List.of(
                List.of(0, 1, 2),
                List.of(0, 2, 1),
                List.of(1, 0, 2),
                List.of(1, 2, 0),
                List.of(2, 0, 1),
                List.of(2, 1, 0))) {
            List<Subscription> added = new ArrayList<>();
            order.forEach(step -> added.add((Subscription) steps.get(step).get()));

            assertThat(number(DIESEL)).as("%s", order).isEqualTo(1);
            assertThat(materials.setValue(DIESEL, DENSITY, 3).isSuccess()).isTrue();
            assertThat(number(DIESEL)).as("%s", order).isEqualTo(3);
            assertThat(materials.resetValue(DIESEL, DENSITY).isSuccess()).isTrue();
            assertThat(number(DIESEL)).as("%s", order).isEqualTo(1);
            added.forEach(Subscription::close);
        }
    }

    @Test
    void anAddonThatLeavesGivesTheOldValueBack() {
        addDiesel(DIESEL);
        Subscription change = materials.changeValue("addon", 0, DIESEL, DENSITY, MaterialValue.of(1, "a"));

        change.close();

        assertThat(materials.value(DIESEL, DENSITY)).contains(OWN);
    }

    @Test
    void theListAndASingleValueAgreeAndAnAdminsValueSaysSo() {
        addDiesel(DIESEL);
        materials.setValue(DIESEL, DENSITY, 0.9);

        MaterialValue value = materials.value(DIESEL, DENSITY).orElseThrow();
        assertThat(value.basis()).isEqualTo(Basis.SERVER);
        assertThat(materials.find(DIESEL).orElseThrow().values()).containsEntry(DENSITY, value);
        assertThat(materials.all())
                .filteredOn(material -> material.id().equals(DIESEL))
                .singleElement()
                .satisfies(material -> assertThat(material.values()).containsEntry(DENSITY, value));
    }

    @Test
    void anAdminsValueWaitsForAMaterialWhoseModIsMissing() {
        Subscription diesel = addDiesel(DIESEL);
        materials.setValue(DIESEL, DENSITY, 0.9);

        diesel.close();
        assertThat(materials.value(DIESEL, DENSITY)).isEmpty();

        addDiesel(DIESEL);
        assertThat(number(DIESEL)).isEqualTo(0.9);
    }

    @Test
    void anAdminsValueIsThereAfterARestart() {
        materials.setValue(MITHRIL, DENSITY, 0.9);

        restart();

        assertThat(number(MITHRIL)).isEqualTo(0.9);
    }

    @Test
    void onlyWhatAnAdminSetIsInTheFile() throws IOException {
        materials.setValue(MITHRIL, DENSITY, 0.9);

        assertThat(Files.readString(platform.materialFile))
                .contains("{\"values\":{\"sciencecore:mithril\":{\"sciencecore:density\":0.9}},\"items\":{}}");
        restart();
        assertThat(materials.find(MITHRIL).orElseThrow().values()).containsOnlyKeys(DENSITY);

        materials.resetValue(MITHRIL, DENSITY);
        assertThat(Files.readString(platform.materialFile)).contains("{\"values\":{},\"items\":{}}");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.9", "0", "null", "\"much\""})
    void aFileWithAMistakeIsNotWrittenOver(String mistake) throws IOException {
        materials.setValue(MITHRIL, DENSITY, 0.9);
        String broken = Files.readString(platform.materialFile).replace("0.9", mistake);
        Files.writeString(platform.materialFile, broken);

        restart();

        assertThat(materials.value(MITHRIL, DENSITY)).isEmpty();
        assertThat(ErrorCode.of(materials.setValue(MITHRIL, DENSITY, 1))).isEqualTo("Materials.Unreadable");
        assertThat(Files.readString(platform.materialFile)).isEqualTo(broken);
    }

    @Test
    void aFileWithAMistakeInAnItemIsNotWrittenOver() throws IOException {
        materials.setValue(MITHRIL, DENSITY, 0.9);
        String broken = Files.readString(platform.materialFile)
                .replace("\"items\":{}", "\"items\":{\"sciencecore:iron\":{\"bar\":\"\"}}");
        assertThat(broken).contains("sciencecore:iron");
        Files.writeString(platform.materialFile, broken);

        restart();

        assertThat(ErrorCode.of(materials.setValue(MITHRIL, DENSITY, 1))).isEqualTo("Materials.Unreadable");
        assertThat(Files.readString(platform.materialFile)).isEqualTo(broken);
    }

    @Test
    void aFileThatIsNotJsonIsKeptBesideTheNewOne() throws IOException {
        materials.setValue(MITHRIL, DENSITY, 0.9);
        String cut = Files.readString(platform.materialFile).replace("0.9", "");
        Files.writeString(platform.materialFile, cut);

        restart();

        assertThat(materials.value(MITHRIL, DENSITY)).isEmpty();
        assertThat(materials.setValue(MITHRIL, DENSITY, 1).isSuccess()).isTrue();
        try (var files = Files.list(platform.materialFile.getParent())) {
            assertThat(files.filter(file -> file.getFileName().toString().startsWith("materials.json.broken-")))
                    .singleElement()
                    .satisfies(kept -> assertThat(kept).hasContent(cut));
        }
    }

    @Test
    void aFileFromANewerVersionIsNotWrittenOver() throws IOException {
        materials.setValue(MITHRIL, DENSITY, 0.9);
        String newer = Files.readString(platform.materialFile).replace("\"saveVersion\": 1", "\"saveVersion\": 9");
        assertThat(newer).contains("9,");
        Files.writeString(platform.materialFile, newer);

        restart();

        assertThat(ErrorCode.of(materials.setValue(MITHRIL, DENSITY, 1))).isEqualTo("Saves.Protected");
        assertThat(materials.value(MITHRIL, DENSITY)).isEmpty();
        assertThat(Files.readString(platform.materialFile)).isEqualTo(newer);
    }

    @Test
    void onlyAdminsChangeValuesThroughTheApiToo() {
        MaterialsApi asGuest = materials.actingFor(guest.id());
        materials.setValue(MITHRIL, DENSITY, 0.9);

        assertThat(ErrorCode.of(asGuest.setValue(MITHRIL, DENSITY, 5))).isEqualTo("Materials.Forbidden");
        assertThat(ErrorCode.of(asGuest.resetValue(MITHRIL, DENSITY))).isEqualTo("Materials.Forbidden");
        assertThat(asGuest.value(MITHRIL, DENSITY)).as("everyone may look").isPresent();
        assertThat(number(MITHRIL)).isEqualTo(0.9);
        assertThat(changes()).hasSize(1);
    }

    @Test
    void changesAreInHistoryUnderTheAdmin() {
        materials.actingFor(admin.id()).setValue(MITHRIL, DENSITY, 0.9);
        materials.actingFor(admin.id()).setValue(MITHRIL, DENSITY, 1.1);
        materials.actingFor(admin.id()).setValue(MITHRIL, DENSITY, 1.1);

        List<FakeHistory.Change> changes = changes();
        assertThat(changes).as("the same number again is no change").hasSize(2);
        assertThat(changes).allSatisfy(change -> {
            assertThat(change.who()).contains(admin.id());
            assertThat(change.what()).isEqualTo("Mithril: Density");
        });
        assertThat(changes.getFirst().before()).isEqualTo("0.9 g/cm³");
        assertThat(changes.getFirst().after()).isEqualTo("1.1 g/cm³");
        assertThat(changes.getLast().before()).isEqualTo("(default)");

        materials.actingFor(admin.id()).resetValue(MITHRIL, DENSITY);
        assertThat(changes()).hasSize(3);
        assertThat(changes().getFirst().who()).contains(admin.id());
        assertThat(changes().getFirst().before()).isEqualTo("1.1 g/cm³");
        assertThat(changes().getFirst().after()).isEqualTo("(default)");
    }

    @Test
    void aChangeThatMakesNoSenseIsRefused() {
        assertThat(materials.setValue("sciencecore:nothing", DENSITY, 1).error().code())
                .isEqualTo("Materials.Unknown");
        assertThat(materials.setValue(MITHRIL, "sciencecore:nothing", 1).error().code())
                .isEqualTo("Materials.UnknownKind");
        for (double number : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThat(materials.setValue(MITHRIL, DENSITY, number).error().code())
                    .isEqualTo("Materials.BadNumber");
        }
        assertThat(changes()).isEmpty();
    }

    @Test
    void everyChangeIsAnnounced() {
        List<MaterialChanged> heard = new ArrayList<>();
        ScienceCoreApi.get().events().subscribe(MaterialChanged.class, heard::add);

        materials.setValue(MITHRIL, DENSITY, 0.9);
        materials.resetValue(MITHRIL, DENSITY);
        Subscription change = materials.changeValue("addon", 0, MITHRIL, DENSITY, MaterialValue.of(1, "a"));
        change.close();

        assertThat(heard).hasSize(4).containsOnly(new MaterialChanged(MITHRIL));
    }

    @Test
    void aListenerMayWaitForAnotherThreadThatChangesMaterials() {
        List<Boolean> done = new ArrayList<>();
        ScienceCoreApi.get().events().subscribe(MaterialChanged.class, event -> {
            if (done.isEmpty()) {
                done.add(false);
                Thread other =
                        Thread.ofPlatform().daemon().start(() -> materials.setValue("sciencecore:iron", DENSITY, 8));
                try {
                    done.set(0, other.join(Duration.ofSeconds(5)));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });

        materials.setValue(MITHRIL, DENSITY, 0.9);

        assertThat(done).containsExactly(true);
    }

    @Test
    void twoModsWithTheSameMaterialAreAClash() {
        materials.add("mod-b", 0, Material.compound(DIESEL, Text.of("B")));
        materials.add("mod-a", 0, Material.compound(DIESEL, Text.of("A")));

        assertThat(materials.find(DIESEL).orElseThrow().name().fallbackText()).isEqualTo("A");
        assertThat(platform.clashes.list())
                .singleElement()
                .satisfies(clash -> assertThat(clash.entryId()).isEqualTo(DIESEL));
    }

    @Test
    void aModCanAddItsOwnKindOfValue() {
        String heat = "technicalcore:heating-value";
        materials.addKind("technicalcore", 0, new ValueKind(heat, Text.of("Heating value"), "MJ/kg"));
        materials.add(
                "technicalcore",
                0,
                Material.mixture(DIESEL, Text.of("Diesel"), List.of(Part.of(MITHRIL, 0.5)))
                        .withValue(heat, MaterialValue.range(42, 46, "TechnicalCore")));

        MaterialValue value = materials.value(DIESEL, heat).orElseThrow();
        assertThat(value.low()).isEqualTo(42);
        assertThat(value.high()).isEqualTo(46);
    }

    private Subscription addDiesel(String id) {
        return materials.add(
                "technicalcore", 0, Material.compound(id, Text.of("Diesel")).withValue(DENSITY, OWN));
    }

    private double number(String material) {
        return materials.value(material, DENSITY).orElseThrow().low();
    }

    private List<FakeHistory.Change> changes() {
        return platform.history.changes;
    }

    private void restart() {
        runtime.shutdown();
        FakePlatform again = new FakePlatform();
        again.materialFile = platform.materialFile;
        next = new ModRuntime(again, RuntimeTestBase.class.getClassLoader());
        next.setup();
        next.start();
        materials = ScienceCoreApi.get().materials();
    }
}
