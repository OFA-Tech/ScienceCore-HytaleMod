package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import net.ofatech.sciencecore.api.MaterialsApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.ports.command.Reply;
import net.ofatech.sciencecore.domain.result.Result;
import net.ofatech.sciencecore.fakes.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MaterialCommandsRuntimeTest extends RuntimeTestBase {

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
        platform.deniedNodesFor.put(guest.id(), List.of("settings", "admin"));
        materials = ScienceCoreApi.get().materials();
    }

    @Test
    void everyoneCanSearchAndReadAMaterial() {
        assertThat(text("sc-materials", guest, Map.of("search", "iron"))).isEqualTo("- Iron (sciencecore:iron)");
        assertThat(text("sc-materials", guest, Map.of()))
                .contains("Showing 30 of 171")
                .doesNotContain("sciencecore:zinc");
        assertThat(text("sc-materials", guest, Map.of("search", "no such thing")))
                .isEqualTo("No material fits.");

        assertThat(text("sc-material", guest, Map.of("id", "ScienceCore:Iron")))
                .contains("Iron")
                .contains("Density (sciencecore:density): ")
                .contains("bar: Ingredient_Bar_Iron");
        assertThat(text("sc-material", guest, Map.of("id", "sciencecore:mithril")))
                .contains("Density (sciencecore:density): unknown");
        assertThat(run("sc-material", guest, Map.of("id", "nothing")).error().code())
                .isEqualTo("Materials.Unknown");
    }

    @Test
    void aPlayerReadsMaterialsInTheirOwnLanguage() {
        platform.players.languages.put(guest.id(), "pt-BR");

        assertThat(text("sc-material", guest, Map.of("id", IRON)))
                .startsWith("Ferro ")
                .contains("Densidade");
        assertThat(text("sc-material", admin, Map.of("id", IRON))).startsWith("Iron ");
    }

    @Test
    void aLiquidIdIsShownAsItWasWritten() {
        materials.addLiquid("mymod", 0, " MyMod_Holy_Water ", "ScienceCore:Water");

        assertThat(text("sc-material", guest, Map.of("id", "sciencecore:water")))
                .contains("Water_Source")
                .contains("MyMod_Holy_Water");
        assertThat(materials.ofLiquid("mymod_holy_water")).contains("sciencecore:water");
    }

    @Test
    void anAdminSetsAValueAndTakesItBack() {
        double before = materials.value(IRON, DENSITY).orElseThrow().low();

        assertThat(text("sc-material-set", admin, Map.of("id", IRON, "value", DENSITY, "number", 9.5)))
                .contains("9.5 g/cm³");
        assertThat(materials.value(IRON, DENSITY).orElseThrow().low()).isEqualTo(9.5);

        text("sc-material-reset", admin, Map.of("id", IRON, "value", DENSITY));
        assertThat(materials.value(IRON, DENSITY).orElseThrow().low()).isEqualTo(before);
    }

    @Test
    void anAdminChoosesTheItemMachinesMakeAndTakesItBack() {
        materials.addItem("mymod", 0, "MyMod_Iron_Bar", IRON, "bar");

        text("sc-material-item", admin, Map.of("id", IRON, "form", "bar", "item", "MyMod_Iron_Bar"));
        assertThat(materials.preferredItem(IRON, "bar")).contains("MyMod_Iron_Bar");

        text("sc-material-item-reset", admin, Map.of("id", IRON, "form", "bar"));
        assertThat(materials.preferredItem(IRON, "bar")).contains("Ingredient_Bar_Iron");
    }

    @Test
    void othersCannotChangeAnything() {
        List<Result<Reply>> refused = List.of(
                run("sc-material-set", guest, Map.of("id", IRON, "value", DENSITY, "number", 9.5)),
                run("sc-material-reset", guest, Map.of("id", IRON, "value", DENSITY)),
                run("sc-material-item", guest, Map.of("id", IRON, "form", "bar", "item", "Ingredient_Bar_Iron")),
                run("sc-material-item-reset", guest, Map.of("id", IRON, "form", "bar")));

        assertThat(refused)
                .allSatisfy(result -> assertThat(ErrorCode.of(result)).isEqualTo("Materials.Forbidden"));
    }

    private Result<Reply> run(String command, PlayerInfo player, Map<String, Object> args) {
        return platform.commands.run(command, player, args);
    }

    private String text(String command, PlayerInfo player, Map<String, Object> args) {
        Result<Reply> result = run(command, player, args);
        assertThat(result.isSuccess()).as(command).isTrue();
        return result.value().text().orElseThrow();
    }
}
