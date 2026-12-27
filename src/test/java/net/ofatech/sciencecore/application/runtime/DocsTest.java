package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.ofatech.sciencecore.api.MaterialsApi;
import net.ofatech.sciencecore.api.RadiationApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.material.MaterialValue;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.result.Result;
import net.ofatech.sciencecore.domain.science.Calculations;
import net.ofatech.sciencecore.domain.science.GasShare;
import net.ofatech.sciencecore.domain.science.Heat;
import net.ofatech.sciencecore.domain.science.HytaleScale;
import net.ofatech.sciencecore.domain.science.Unit;
import org.junit.jupiter.api.Test;

/** The examples in docs/api.md are the code between the markers here, so they compile and do what they say. */
class DocsTest extends RuntimeTestBase {

    /** How the code names a source: a publisher or author with a title in quotes, or one of these by name. */
    private static final Pattern SOURCE = Pattern.compile(
            "(?:NASA|USGS|OSHA|CDC|DOE|US Army|Millikan and Gale|Millikan|Rosa|Hancock|Einstein)[^\".]*\"([^\"]+)\""
                    + "|NIST Special Publication \\d+|NIST Technical Note \\d+|NBS Research Paper \\d+|CODATA 2022|planetary fact sheet notes|Circular 583");

    private static final Path CODE = Path.of("src/main/java/net/ofatech/sciencecore");
    private static final Path HYTALE = CODE.resolve("infrastructure/platforms/hytale");

    @Test
    void theMaterialsExampleWorks() throws IOException {
        runtime.setup();
        // example materials
        MaterialsApi materials = ScienceCoreApi.get().materials();
        materials.addItem("mymod", 0, "MyMod_Iron_Dust", "sciencecore:iron", "dust");
        Optional<MaterialValue> density = materials.value("sciencecore:iron", "sciencecore:density"); // in g/cm3
        // end

        assertThat(density).isPresent();
        assertThat(materials.preferredItem("sciencecore:iron", "dust")).contains("MyMod_Iron_Dust");
        assertInDocs("materials");
    }

    @Test
    void theCalculationsExampleWorks() throws IOException {
        runtime.setup();
        // example calculations
        Calculations science = ScienceCoreApi.get().calculations(); // or Calculations.get(), without a server
        double kelvin = science.heat().sunlitTemperature(1361); // sunlight at the Earth, in W/m2
        double celsius = Unit.CELSIUS.fromSi(kelvin); // about 120
        GasShare oxygen = science.gas().share(Map.of("N2", 0.7), "O2"); // not listed: from 0 to 0.3, not 0
        // end

        assertThat(celsius).isCloseTo(120, within(0.5));
        assertThat(oxygen.least()).isZero();
        assertThat(oxygen.most()).isCloseTo(0.3, within(1e-9));
        assertInDocs("calculations");
    }

    @Test
    void theUnknownValueExampleWorks() throws IOException {
        runtime.setup();
        // example unknown
        MaterialsApi materials = ScienceCoreApi.get().materials();
        Heat heat = ScienceCoreApi.get().calculations().heat();
        Optional<MaterialValue> melting = materials.value("sciencecore:bronze", "sciencecore:melting-point"); // empty
        Optional<Double> glow = melting.map(kelvin -> heat.radiated(1, 1, kelvin.low())); // W from 1 m2, still empty
        String shown = glow.map(watts -> Math.round(watts) + " W").orElse("unknown"); // "unknown", not "0 W"
        // end

        assertThat(melting).isEmpty();
        assertThat(shown).isEqualTo("unknown");
        assertThat(materials
                        .value("sciencecore:iron", "sciencecore:melting-point")
                        .map(kelvin -> heat.radiated(1, 1, kelvin.low())))
                .hasValueSatisfying(watts -> assertThat(watts).isPositive());
        assertInDocs("unknown");
    }

    @Test
    void theHytaleScaleExampleWorks() throws IOException {
        // example scale
        double blocks = HytaleScale.toGame(Unit.FOOT, 6); // 1.8288
        double feet = HytaleScale.toReal(Unit.FOOT, 1.8288); // 6
        double kelvin = HytaleScale.toGame(Unit.CELSIUS, 20); // 293.15
        double falling = HytaleScale.fallAcceleration(1.62); // the Moon: about 5.29 blocks/s2
        // end

        assertThat(blocks).isCloseTo(1.8288, within(1e-9));
        assertThat(feet).isCloseTo(6, within(1e-9));
        assertThat(kelvin).isCloseTo(293.15, within(1e-9));
        assertThat(falling).isCloseTo(5.29, within(0.005));
        assertInDocs("scale");
    }

    @Test
    void everySourceOfAFormulaHasItsAddressAndTheDayItWasRead() throws IOException {
        Set<String> sources = new TreeSet<>();
        try (Stream<Path> files = Stream.of(
                        Files.list(CODE.resolve("domain/science")),
                        Files.list(CODE.resolve("domain/model/radiation")),
                        Stream.of(HYTALE.resolve("controlcore/ControlCoreRadiationSettings.java")))
                .flatMap(all -> all)) {
            for (Path file : files.toList()) {
                String text = Files.readString(file).replaceAll("\\s*\\n\\s*(?:\\*|//)?\\s*", " ");
                SOURCE.matcher(text)
                        .results()
                        .map(found -> found.group(1) != null ? found.group(1) : found.group())
                        .forEach(sources::add);
            }
        }
        List<String> rows = Files.readString(Path.of("docs/api.md"))
                .lines()
                .filter(line -> line.matches("\\| .+ \\| https://\\S+ \\| \\d{4}-\\d{2}-\\d{2} \\|"))
                .toList();

        assertThat(sources)
                .hasSizeGreaterThan(12)
                .contains("Circular 583", "Acute Radiation Syndrome: Information for Clinicians")
                .contains("NASA Curiosity: First Mars Age Measurement and Human Exploration Help")
                .contains(
                        "Classical Physics",
                        "A First Course in Physics",
                        "Motion in a Circle",
                        "The Rotating Earth",
                        "Accelerated Frames of Reference: Inertial Forces",
                        "Artificial Gravity in Mars Orbit for Crew Acclimation",
                        "Mechanics, Molecular Physics and Heat",
                        "Relativity: The Special and General Theory",
                        "NIST Technical Note 1385",
                        "NBS Research Paper 946",
                        "Speed of Sound Interactive",
                        "Doppler Effect",
                        "Electrical Science",
                        "Bernoulli's Equation",
                        "Thermodynamics, Heat Transfer, and Fluid Flow");
        assertThat(sources).allSatisfy(source -> assertThat(rows).as(source).anyMatch(row -> row.contains(source)));
        assertThat(List.of(1, 2, 3))
                .allSatisfy(
                        volume -> assertThat(rows).anyMatch(row -> row.contains("Fluid Flow, Volume " + volume + " ")));
    }

    /** In its own javadoc or in that of its class. Plain geometry and arithmetic say so instead of a publisher. */
    @Test
    void everyConstantAndFormulaNamesItsSource() throws IOException {
        Pattern member = Pattern.compile(
                "(?:/\\*\\*((?:(?!\\*/)[\\s\\S])*)\\*/\\s*)?"
                        + "public (?:static final double|static double|double|Optional<Double>|GasShare|CollisionSpeeds|final class|enum) (\\w+)");
        Pattern source = Pattern.compile("Source: \\w|NIST|CODATA");
        Set<String> named = new TreeSet<>();
        Set<String> unnamed = new TreeSet<>();
        try (Stream<Path> files = Files.list(Path.of("src/main/java/net/ofatech/sciencecore/domain/science"))) {
            for (Path file : files.toList()) {
                String type = file.getFileName().toString().replace(".java", "");
                List<MatchResult> found =
                        member.matcher(Files.readString(file)).results().toList();
                boolean whole =
                        found.stream().anyMatch(match -> match.group(2).equals(type) && names(source, match.group(1)));
                found.stream()
                        .filter(match -> !match.group(2).equals(type))
                        .forEach(match -> (whole || names(source, match.group(1)) ? named : unnamed)
                                .add(type + "." + match.group(2)));
            }
        }

        assertThat(unnamed).isEmpty();
        assertThat(named)
                .contains("Constants.LIGHT_SPEED", "Constants.GAS", "Light.apparentRadius", "Gas.partialPressure")
                .contains("Unit.toSi", "Radiation.left", "Orbits.synchronousAltitude", "HytaleScale.toGame")
                .contains("Force.elasticCollision");
    }

    /** A comment counts for the lines right below it, up to the next empty one. */
    @Test
    void everyNumberOfTheRadiationRulesNamesItsSourceOrSaysItIsAGameRule() throws IOException {
        Pattern number = Pattern.compile("static final (?:double|int) (?!ROUNDING)(\\w+)");
        List<String> silent = new ArrayList<>();
        int numbers = 0;
        try (Stream<Path> files = Files.list(CODE.resolve("domain/model/radiation"))) {
            for (Path file : files.toList()) {
                for (String lines : Files.readString(file).split("\\R\\s*\\R")) {
                    List<String> found = number.matcher(lines)
                            .results()
                            .map(match -> file.getFileName() + " " + match.group(1))
                            .toList();
                    numbers += found.size();
                    if (!lines.contains("Source: ") && !lines.contains("Game rule")) {
                        silent.addAll(found);
                    }
                }
            }
        }

        assertThat(numbers).isGreaterThan(10);
        assertThat(silent).isEmpty();
    }

    @Test
    void theRadiationExampleWorks() throws IOException {
        runtime.setup();
        runtime.start();
        PlayerId player = platform.players.join("Guest").id();
        // example radiation
        RadiationApi radiation = ScienceCoreApi.get().radiation();
        radiation.registerItem("mymod", 0, "MyMod_Rod", Emission.game(Emission.GAMMA, 0.3)); // Gy per hour at 1 block
        Result<Void> given = radiation.add("mymod", player, 0.5); // Gy, all at once
        Optional<Double> place = radiation.placeRate(player); // real mSv per day; empty is unknown, not 0
        // end

        assertThat(radiation.ofItem("MyMod_Rod")).isPresent();
        assertThat(given.isSuccess()).isTrue();
        assertThat(radiation.dose(player).value().quick()).isEqualTo(0.5);
        assertThat(place).isEmpty();
        assertInDocs("radiation");
    }

    @Test
    void theGuidesNameEveryPortComponentEventAndSystem() throws IOException {
        String components = Files.readString(Path.of("docs/components.md"));
        String platforms = Files.readString(Path.of("docs/platforms.md"));
        String architecture = Files.readString(Path.of("docs/architecture.md"));
        String exception = architecture.substring(
                architecture.indexOf("**Allowed exception.**"), architecture.indexOf("## Lifecycle"));

        Set<String> ports = Pattern.compile("binder\\.bind\\(\\s*(\\w+)\\.class")
                .matcher(Files.readString(HYTALE.resolve("HytalePlatform.java")))
                .results()
                .map(match -> match.group(1))
                .collect(Collectors.toCollection(TreeSet::new));
        assertThat(ports)
                .hasSizeGreaterThan(20)
                .allSatisfy(port -> assertThat(platforms).contains("`" + port + "`"));
        assertThat(ports).allSatisfy(port -> assertThat(components).contains("`" + port + "`"));

        Set<String> parts = classesWith("(?m)^@AutoService\\((?:FeatureModule|ModTask)\\.class\\)");
        assertThat(parts)
                .hasSizeGreaterThan(3)
                .allSatisfy(part -> assertThat(components).contains(part));
        Set<String> events = classesWith("implements DomainEvent\\b");
        assertThat(events)
                .hasSizeGreaterThan(4)
                .allSatisfy(event -> assertThat(components).contains("`" + event + "`"));
        Set<String> systems = classesWith("extends \\w+System\\b");
        assertThat(systems)
                .isNotEmpty()
                .allSatisfy(system -> assertThat(exception).contains(system + "`"));
    }

    private static Set<String> classesWith(String pattern) throws IOException {
        Pattern wanted = Pattern.compile(pattern);
        Set<String> found = new TreeSet<>();
        try (Stream<Path> files = Files.walk(CODE)) {
            for (Path file :
                    files.filter(path -> path.toString().endsWith(".java")).toList()) {
                if (wanted.matcher(Files.readString(file)).find()) {
                    found.add(file.getFileName().toString().replace(".java", ""));
                }
            }
        }
        return found;
    }

    private static boolean names(Pattern source, String javadoc) {
        return javadoc != null && source.matcher(javadoc).find();
    }

    @Test
    void thePackageMapHasTheClassesOfTheCode() throws IOException {
        String docs = Files.readString(Path.of("docs/architecture.md"));
        String map = docs.substring(docs.indexOf("## Package map"), docs.indexOf("Tests mirror this"));
        Set<String> named = Pattern.compile("\\b[A-Z]\\w+")
                .matcher(map.substring(map.indexOf("```")))
                .results()
                .map(MatchResult::group)
                .collect(Collectors.toCollection(TreeSet::new));

        assertThat(classesIn("")).containsAll(named);
        assertThat(named).containsAll(classesIn("api")).containsAll(classesIn("domain"));
    }

    private static Set<String> classesIn(String folder) throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java/net/ofatech/sciencecore", folder))) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(".java") && !name.equals("package-info.java"))
                    .map(name -> name.replace(".java", ""))
                    .collect(Collectors.toCollection(TreeSet::new));
        }
    }

    @Test
    void everyMethodOfTheApiIsNamed() throws IOException {
        String docs = Files.readString(Path.of("docs/api.md"));
        for (Class<?> api : List.of(ScienceCoreApi.class, MaterialsApi.class, RadiationApi.class)) {
            assertThat(Arrays.stream(api.getMethods()).map(method -> "`" + method.getName() + "("))
                    .as(api.getSimpleName())
                    .allSatisfy(name -> assertThat(docs).contains(name));
        }
    }

    @Test
    void everyInGameCheckHasItsOwnIdAndNeedsNoCommand() throws IOException {
        String checks = Files.readString(Path.of("docs/in-game-checks.md"));
        List<String> ids = Pattern.compile("(?m)^\\| (SC-\\d+) \\|")
                .matcher(checks)
                .results()
                .map((MatchResult found) -> found.group(1))
                .toList();

        assertThat(ids).isNotEmpty().doesNotHaveDuplicates();
        assertThat(checks.lines().filter(line -> line.startsWith("| "))).hasSize(ids.size() + 1);
        assertThat(checks).doesNotContain("/sc-");
    }

    private static void assertInDocs(String example) throws IOException {
        String source =
                Files.readString(Path.of("src/test/java/net/ofatech/sciencecore/application/runtime/DocsTest.java"));
        String start = "// example " + example + "\n";
        int from = source.indexOf(start) + start.length();
        String code = source.substring(from, source.indexOf("// end", from)).stripIndent();
        assertThat(Files.readString(Path.of("docs/api.md")).replace("\r\n", "\n"))
                .contains("```java\n" + code.stripTrailing() + "\n```");
    }
}
