package net.ofatech.sciencecore.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The real platform needs a server, so a port that only the tests bind would first be missed when one starts. */
class PlatformBindingsTest {

    @Test
    void hytaleBindsEveryPortTheTestsBind() throws IOException {
        Set<String> inTests = bound("src/test/java/net/ofatech/sciencecore/fakes/FakePlatform.java");
        Set<String> onHytale =
                bound("src/main/java/net/ofatech/sciencecore/infrastructure/platforms/hytale/HytalePlatform.java");

        assertThat(inTests).isNotEmpty();
        assertThat(onHytale).containsExactlyElementsOf(inTests);
    }

    private static Set<String> bound(String file) throws IOException {
        return Pattern.compile("binder\\.bind\\(\\s*(\\w+)\\.class")
                .matcher(Files.readString(Path.of(file)))
                .results()
                .map(match -> match.group(1))
                .collect(Collectors.toCollection(TreeSet::new));
    }
}
