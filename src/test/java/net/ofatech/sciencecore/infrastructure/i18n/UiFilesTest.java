package net.ofatech.sciencecore.infrastructure.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Only the game client reads .ui files, so no server start finds a mistake in one. */
class UiFilesTest {

    private static final Pattern TEXT_KEY = Pattern.compile("%([^;,\\s()}\"]+)");

    /** The client of Hytale 0.8.3 refuses a text key with an underscore, and with it every join. */
    @Test
    void textKeysHoldOnlyLettersDigitsAndDots() throws IOException {
        List<Path> pages;
        try (Stream<Path> files = Files.walk(Path.of("src/main/resources"))) {
            pages = files.filter(file -> file.toString().endsWith(".ui")).toList();
        }

        assertThat(pages).isNotEmpty();
        for (Path page : pages) {
            assertThat(badKeys(Files.readString(page))).as(page.toString()).isEmpty();
        }
    }

    /** Our pages have no text key today, so this shows that the check above would find a bad one. */
    @Test
    void aBadTextKeyIsFound() {
        assertThat(badKeys(
                        "Text: %sciencecore.dose.line1; Text: %sciencecore.dose_line; Text: %sciencecore.dose-line;"))
                .containsExactly("sciencecore.dose_line", "sciencecore.dose-line");
    }

    private static List<String> badKeys(String page) {
        return TEXT_KEY.matcher(page)
                .results()
                .map(found -> found.group(1))
                .filter(key -> !key.matches("[A-Za-z0-9.]+"))
                .toList();
    }
}
