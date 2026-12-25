package net.ofatech.sciencecore.infrastructure.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.ofatech.sciencecore.application.text.Texts;
import org.junit.jupiter.api.Test;

class LanguageFilesTest {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z0-9_]+)}");
    private static final Pattern KEY_IN_CODE = Pattern.compile("\"(sciencecore\\.[a-z0-9_.\\-]*[a-z0-9_])\"");
    private static final Pattern TEXT = Pattern.compile("Text\\.key\\(\\s*\"(sciencecore\\.[^\"]+)\",\\s*\"([^\"]*)\"");

    private final BundledTranslations bundled = new BundledTranslations();

    @Test
    void everyLanguageHasEveryEnglishKeyWithTheSamePlaceholders() {
        Map<String, String> english = bundled.messages(Texts.ENGLISH);
        assertThat(english).isNotEmpty();
        for (String language : Texts.LANGUAGES) {
            Map<String, String> messages = bundled.messages(language);
            assertThat(messages.keySet()).as(language + " keys").isEqualTo(english.keySet());
            english.forEach((key, text) -> assertThat(placeholders(messages.get(key)))
                    .as(language + " " + key)
                    .isEqualTo(placeholders(text)));
        }
    }

    @Test
    void noLanguageFileDefinesAKeyTwice() throws IOException {
        for (String language : Texts.LANGUAGES) {
            Path file = Path.of("src/main/resources/Server/Languages", language, "sciencecore.lang");
            Set<String> seen = new TreeSet<>();
            Set<String> twice = new TreeSet<>();
            for (String line : Files.readAllLines(file)) {
                int equals = line.indexOf('=');
                if (equals > 0 && !line.startsWith("#")) {
                    String key = line.substring(0, equals).trim();
                    if (!seen.add(key)) {
                        twice.add(key);
                    }
                }
            }
            assertThat(twice).as(language + " duplicate keys").isEmpty();
        }
    }

    @Test
    void everyKeyTheCodeNamesExists() throws IOException {
        Set<String> english = bundled.messages(Texts.ENGLISH).keySet();
        Set<String> used = new TreeSet<>();
        collect(Path.of("src/main/java"), ".java", KEY_IN_CODE, used);
        assertThat(used).isNotEmpty();
        assertThat(english).containsAll(used);
    }

    @Test
    void theEnglishInTheCodeIsTheEnglishInTheFile() throws IOException {
        Map<String, String> english = bundled.messages(Texts.ENGLISH);
        int found = 0;
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file :
                    files.filter(path -> path.toString().endsWith(".java")).toList()) {
                Matcher matcher = TEXT.matcher(Files.readString(file));
                while (matcher.find()) {
                    found++;
                    assertThat(matcher.group(2)).as(matcher.group(1)).isEqualTo(english.get(matcher.group(1)));
                }
            }
        }
        assertThat(found).isPositive();
    }

    private static Set<String> placeholders(String text) {
        Set<String> names = new TreeSet<>();
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    private static void collect(Path root, String extension, Pattern pattern, Set<String> keys) throws IOException {
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file :
                    files.filter(path -> path.toString().endsWith(extension)).toList()) {
                Matcher matcher = pattern.matcher(Files.readString(file));
                while (matcher.find()) {
                    keys.add(matcher.group(1));
                }
            }
        }
    }
}
