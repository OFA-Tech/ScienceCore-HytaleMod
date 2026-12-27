package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.ofatech.sciencecore.api.MaterialsApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.radiation.Rules;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.domain.science.Calculations;
import net.ofatech.sciencecore.domain.science.Unit;
import org.junit.jupiter.api.Test;

/** Keeps the published wiki (the {@code wiki/} folder) whole and in step with the code. */
class WikiTest extends RuntimeTestBase {

    private static final Path WIKI = Path.of("wiki");
    private static final String PAGE_LINK = "[]][(]([A-Za-z0-9-]+)(?:#[^)]*)?[)]";
    private static final String COMMAND = "(?m)^\\| `(/sc-[^`]*)`";

    @Test
    void everyLinkLeadsToAPageAndEveryPageIsInTheSidebar() throws IOException {
        Set<String> listed = found(PAGE_LINK, page("_Sidebar"));
        for (Path file : pages()) {
            String name = file.getFileName().toString().replace(".md", "");
            for (String target : found(PAGE_LINK, Files.readString(file))) {
                assertThat(WIKI.resolve(target + ".md"))
                        .as("%s links to %s", name, target)
                        .exists();
            }
            if (!name.startsWith("_")) {
                assertThat(listed).as("the sidebar").contains(name);
            }
        }
    }

    @Test
    void theHomePageSaysWhereTheModStandsAndNoPageNamesLosAlamos() throws IOException {
        assertThat(page("Home")).contains("Not released, and not yet tested in game");
        for (Path file : pages()) {
            assertThat(Files.readString(file).toLowerCase(Locale.ROOT))
                    .as(file.toString())
                    .doesNotContain("alamos", "lanl");
        }
    }

    /** CommandScreensTest keeps docs/commands.md in step with the registered commands. */
    @Test
    void theCommandsAreThoseOfTheGame() throws IOException {
        assertThat(found(COMMAND, page("Commands-and-Permissions")))
                .isNotEmpty()
                .isEqualTo(found(COMMAND, Files.readString(Path.of("docs/commands.md"))));
    }

    @Test
    void thePermissionsAreThoseOfTheCode() throws IOException {
        Set<String> code = new TreeSet<>();
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java"))) {
            for (Path source :
                    sources.filter(file -> file.toString().endsWith(".java")).toList()) {
                String text = Files.readString(source);
                found("hasOwn\\([^\"\n]*\"([a-z.]+)\"\\)", text)
                        .forEach(node -> code.add("ofatech.sciencecore." + node));
                found("\\.permission\\(\"([a-z.]+)\"\\)", text)
                        .forEach(node -> code.add("ofatech.sciencecore." + node));
            }
        }

        assertThat(found("`(ofatech\\.sciencecore\\.[a-z.]+)`", page("Commands-and-Permissions")))
                .isNotEmpty()
                .isEqualTo(code);
    }

    @Test
    void theMaterialsAndTheirValuesAreThoseOfTheCode() throws IOException {
        runtime.setup();
        MaterialsApi materials = ScienceCoreApi.get().materials();
        Properties texts = lang();
        List<Material> others = materials.all().stream()
                .filter(material -> material.element().isEmpty())
                .toList();

        assertThat(rows("Materials", "| Material |"))
                .containsExactlyInAnyOrderElementsOf(others.stream()
                        .map(material -> "| " + material.name().fallbackText() + " | `" + material.id() + "` | "
                                + texts.getProperty("materials.type."
                                        + material.type().name().toLowerCase(Locale.ROOT))
                                + " |")
                        .toList());
        List<Material> isotopes = materials.all().stream()
                .filter(material -> material.values().containsKey("sciencecore:half-life"))
                .toList();
        assertThat(rows("Materials", "| Isotope |"))
                .extracting(row -> row.substring(0, row.lastIndexOf('|', row.length() - 2)))
                .containsExactlyInAnyOrderElementsOf(isotopes.stream()
                        .map(material -> "| " + material.name().fallbackText() + " | `" + material.id() + "` ")
                        .toList());
        assertThat(rows("Materials", "| Value |"))
                .containsExactlyInAnyOrderElementsOf(materials.kinds().stream()
                        .map(kind ->
                                "| " + kind.name().fallbackText() + " | `" + kind.id() + "` | " + kind.unit() + " |")
                        .toList());
        assertThat(page("Materials"))
                .contains((materials.all().size() - others.size() - isotopes.size()) + " elements, " + isotopes.size()
                        + " isotopes and " + others.size() + " more");
    }

    @Test
    void theScreenTextsAPageQuotesAreThoseOfTheGame() throws IOException {
        Set<String> shown = lang().values().stream()
                .map(text -> text.toString().replaceAll(" \\(\\{[^}]+}\\)$", "").replaceAll("\\{[^}]+}", "…"))
                .collect(Collectors.toSet());
        for (String row : rows("Troubleshooting", "| The screen says |")) {
            assertThat(shown).as("Troubleshooting").contains(row.split("\\|")[1].strip());
        }
        for (String name : List.of("Screens", "Commands-and-Permissions", "Radiation")) {
            for (String quoted : found("\\*\\*([^*]+)\\*\\*", page(name))) {
                if (!Set.of("Ctrl+F", "Mod Hub").contains(quoted)) {
                    assertThat(shown).as(name).contains(quoted);
                }
            }
        }
    }

    @Test
    void theRadiationPageHasTheSettingsStagesAndDosesOfTheCode() throws IOException {
        Properties texts = lang();
        Rules rules = Rules.DEFAULT;
        Map<String, Double> numbers = Map.of(
                "settings.radiation_pace", rules.pace(),
                "settings.radiation_fall", rules.fall(),
                "settings.radiation_speed", rules.speed(),
                "settings.radiation_length", rules.length());
        List<String> settings = rows("Radiation", "| Setting |");
        assertThat(settings)
                .extracting(row -> row.split("\\|")[1].strip())
                .containsExactlyInAnyOrderElementsOf(texts.stringPropertyNames().stream()
                        .filter(key -> key.matches("settings\\.radiation\\w*"))
                        .map(texts::getProperty)
                        .toList());
        numbers.forEach((key, number) -> assertThat(settings)
                .anyMatch(row -> row.startsWith("| " + texts.getProperty(key) + " | "
                        + BigDecimal.valueOf(number).stripTrailingZeros().toPlainString() + " |")));

        assertThat(rows("Radiation", "| Stage |"))
                .extracting(row -> row.substring(0, row.indexOf('|', row.indexOf('|', 2) + 1)))
                .containsExactlyElementsOf(Arrays.stream(Stage.values())
                        .filter(stage -> stage != Stage.NONE)
                        .map(stage -> "| "
                                + texts.getProperty("radiation.stage."
                                        + stage.name()
                                                .toLowerCase(Locale.ROOT)
                                                .replace("before_sickness", "before")
                                                .replace("first_sickness", "first"))
                                + " | "
                                + (stage.seconds() < 60
                                        ? stage.seconds() + " seconds "
                                        : stage.seconds() / 60 + " minutes "))
                        .toList());

        String dose =
                Files.readString(Path.of("src/main/java/net/ofatech/sciencecore/domain/model/radiation/Dose.java"));
        assertThat(rows("Radiation", "| Quick dose from |"))
                .extracting(row -> row.split("\\|")[1].strip())
                .containsExactlyInAnyOrderElementsOf(
                        found("double (?:FIRST_SYMPTOMS|ALL_STAGES|HALF_DIE|NOBODY_SURVIVES) = ([\\d.]+);", dose)
                                .stream()
                                .map(gray -> gray + " Gy")
                                .toList());
    }

    @Test
    void everyCalculationAndUnitIsListed() throws IOException {
        Set<String> formulas = Arrays.stream(Calculations.class.getMethods())
                .filter(part ->
                        part.getDeclaringClass() == Calculations.class && !Modifier.isStatic(part.getModifiers()))
                .flatMap(part -> Arrays.stream(part.getReturnType().getDeclaredMethods())
                        .filter(method -> Modifier.isPublic(method.getModifiers()))
                        .map(Method::getName)
                        .map(name -> part.getName() + "()." + name))
                .collect(Collectors.toCollection(TreeSet::new));

        assertThat(found("(?m)^\\| `([a-z]+\\(\\)\\.[a-zA-Z]+)`", page("Calculations")))
                .isNotEmpty()
                .isEqualTo(formulas);
        Set<String> units = found("`([A-Z_]+)`", page("Calculations")).stream()
                .filter(name -> !Set.of("HYTALE", "MODS", "PROPOSED").contains(name))
                .collect(Collectors.toCollection(TreeSet::new));
        assertThat(units)
                .isEqualTo(Arrays.stream(Unit.values()).map(Unit::name).collect(Collectors.toCollection(TreeSet::new)));
    }

    /** DocsTest compiles and runs the examples in docs/api.md. */
    @Test
    void theExamplesAreTheTestedOnes() throws IOException {
        String docs = Files.readString(Path.of("docs/api.md")).replace("\r\n", "\n");
        for (String name : List.of("For-Mod-Authors", "Calculations")) {
            Set<String> examples = found("(?s)```java\n(.*?)```", page(name));
            assertThat(examples)
                    .as(name)
                    .isNotEmpty()
                    .allSatisfy(example -> assertThat(docs).contains(example));
        }
    }

    @Test
    void theNeededVersionsAreThoseOfTheBuild() throws IOException {
        Properties build = new Properties();
        try (var reader = Files.newBufferedReader(Path.of("gradle.properties"))) {
            build.load(reader);
        }
        assertThat(page("Installing"))
                .contains(
                        "| Hytale server | " + build.getProperty("server_version") + " ",
                        "| ControlCore | " + build.getProperty("controlcore_version") + " or newer |",
                        "| Java | " + build.getProperty("java_version") + " |");
    }

    private static List<Path> pages() throws IOException {
        try (Stream<Path> all = Files.list(WIKI)) {
            return all.filter(file -> file.toString().endsWith(".md")).toList();
        }
    }

    private static String page(String name) throws IOException {
        return Files.readString(WIKI.resolve(name + ".md")).replace("\r\n", "\n");
    }

    private static Set<String> found(String pattern, String text) {
        return Pattern.compile(pattern)
                .matcher(text)
                .results()
                .map(result -> result.group(1))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static List<String> rows(String name, String header) throws IOException {
        String text = page(name);
        assertThat(text).as(name).contains(header);
        return text.substring(text.indexOf(header))
                .lines()
                .skip(2)
                .takeWhile(line -> line.startsWith("|"))
                .toList();
    }

    private static Properties lang() throws IOException {
        Properties texts = new Properties();
        try (var reader =
                Files.newBufferedReader(Path.of("src/main/resources/Server/Languages/en-US/sciencecore.lang"))) {
            texts.load(reader);
        }
        return texts;
    }
}
