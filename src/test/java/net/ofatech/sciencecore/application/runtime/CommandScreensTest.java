package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.ofatech.controlcore.domain.model.PlayerId;
import net.ofatech.controlcore.domain.model.hub.HubElement;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import org.junit.jupiter.api.Test;

/** Every command must be doable on a screen; docs/commands.md says where. */
class CommandScreensTest extends RuntimeTestBase {

    private static final Path TABLE = Path.of("docs/commands.md");

    @Test
    void everyCommandIsInTheTable() throws IOException {
        runtime.setup();
        List<String> registered = platform.commands.commands.values().stream()
                .map(command -> command.spec())
                // Comes from TestComponents, not from the jar.
                .filter(spec -> !spec.name().equals("echo"))
                .map(spec -> {
                    StringBuilder line = new StringBuilder("/").append(spec.name());
                    spec.args()
                            .forEach(arg -> line.append(arg.required() ? " <" : " [--")
                                    .append(arg.name())
                                    .append(arg.required() ? ">" : "]"));
                    return line.toString();
                })
                .toList();

        assertThat(registered).isNotEmpty();
        assertThat(rows().stream()
                        .map(row -> row.substring(3, row.indexOf('`', 3)))
                        .toList())
                .containsExactlyInAnyOrderElementsOf(registered);
    }

    @Test
    void everyControlInTheTableIsOnTheScreen() throws IOException {
        runtime.setup();
        PlayerInfo admin = platform.players.join("Admin");
        ScienceCoreApi.get().materials().setValue("sciencecore:aluminum", "sciencecore:density", 9.5);
        Set<String> labels = new TreeSet<>();
        platform.hub
                .pages()
                .values()
                .forEach(page -> page.content()
                        .apply(PlayerId.of(admin.id().value()))
                        .forEach(element -> labels(element, labels)));

        for (String row : rows()) {
            List<String> named = Pattern.compile("\\*\\*([^*]+)\\*\\*")
                    .matcher(row)
                    .results()
                    .map(MatchResult::group)
                    .map(bold -> bold.replace("*", ""))
                    .toList();
            assertThat(named).as(row).isNotEmpty();
            assertThat(labels).as(row).containsAll(named);
        }
    }

    /** A command registered anywhere else would not be read above. */
    @Test
    void commandsAreRegisteredOnlyByTheRegistrar() throws IOException {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file :
                    files.filter(one -> one.toString().endsWith(".java")).toList()) {
                if (Files.readString(file).contains("registerCommand(")) {
                    found.add(file.getFileName().toString());
                }
            }
        }
        assertThat(found).containsExactly("HytaleCommandRegistrar.java");
    }

    private static List<String> rows() throws IOException {
        return Files.readAllLines(TABLE).stream()
                .filter(row -> row.startsWith("| `/"))
                .toList();
    }

    private static void labels(HubElement element, Set<String> into) {
        switch (element) {
            case HubElement.Field field -> into.add(label(field.label()));
            case HubElement.Dropdown dropdown -> into.add(label(dropdown.label()));
            case HubElement.Fact fact -> into.add(label(fact.label()));
            case HubElement.Buttons buttons -> buttons.buttons().forEach(button -> into.add(label(button.label())));
            case HubElement.CardGrid grid ->
                grid.details().values().forEach(inside -> inside.forEach(one -> labels(one, into)));
            default -> {}
        }
    }

    /** Without its unit or form in brackets, which differs from row to row. */
    private static String label(Text text) {
        return text.fallbackText().replaceAll(" \\([^)]*\\)$", "");
    }
}
