package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.controlcore.api.ControlCoreEvents;
import net.ofatech.controlcore.application.runtime.SettingsApiService;
import net.ofatech.controlcore.application.settings.ModNames;
import net.ofatech.controlcore.application.settings.SettingsRegistry;
import net.ofatech.controlcore.domain.model.settings.SettingDefinition;
import net.ofatech.controlcore.domain.model.settings.SettingId;
import net.ofatech.controlcore.domain.model.settings.SettingType;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.controlcore.domain.ports.config.SettingLayers;
import net.ofatech.controlcore.domain.ports.config.SettingStore;
import net.ofatech.controlcore.domain.ports.event.EventPublisher;
import net.ofatech.controlcore.domain.ports.game.PlayerData;
import net.ofatech.controlcore.domain.ports.game.PlayerWorlds;
import net.ofatech.controlcore.domain.ports.game.Players;
import net.ofatech.controlcore.domain.ports.system.Log;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Rules;
import net.ofatech.sciencecore.domain.model.radiation.SourcesHurt;
import net.ofatech.sciencecore.fakes.Empty;
import org.junit.jupiter.api.Test;

/** Runs on ControlCore's own settings; only the file below them is a stand-in. */
class ControlCoreRadiationSettingsTest {

    private final Map<Object, String> stored = new HashMap<>();
    private final SettingsApiService registry = new SettingsApiService(
            new SettingsRegistry(
                    store(),
                    Empty.of(PlayerData.class),
                    Empty.of(EventPublisher.class),
                    Empty.of(ControlCoreEvents.class),
                    Empty.of(Log.class),
                    new ModNames(),
                    Empty.of(PlayerWorlds.class),
                    Empty.of(Players.class),
                    Empty.of(SettingLayers.class)),
            null,
            null,
            null);
    private final ControlCoreRadiationSettings settings = new ControlCoreRadiationSettings(registry);

    @Test
    void theDefaultsAreTheOnesTheOwnerChose() {
        assertThat(settings.on()).isTrue();
        assertThat(settings.rules()).isEqualTo(Rules.DEFAULT);
        assertThat(settings.rules().deadly()).isTrue();
        assertThat(settings.strongSources()).isTrue();
        assertThat(settings.gearRadiates()).isFalse();
        assertThat(settings.containersRadiate()).isTrue();
        assertThat(settings.sourcesHurt()).isEqualTo(SourcesHurt.EVERYONE);
    }

    @Test
    void whatAnAdminWritesCountsAtOnce() {
        write("radiation", "off");
        write("radiation-kills", "off");
        write("radiation-pace", "179");
        write("radiation-fall", "0");
        write("radiation-speed", "2");
        write("radiation-length", "0.5");
        write("radiation-sources", "off");
        write("radiation-gear", "on");
        write("radiation-containers", "off");

        assertThat(settings.on()).isFalse();
        assertThat(settings.strongSources()).isFalse();
        assertThat(settings.gearRadiates()).isTrue();
        assertThat(settings.containersRadiate()).isFalse();
        assertThat(settings.rules()).isEqualTo(new Rules(179, 0, 2, 0.5, false));
    }

    @Test
    void anAdminChoosesWhomSourcesHurtInWordsOfTheirLanguage() throws IOException {
        var setting = registry.definitions().stream()
                .filter(one -> one.id().equals(id("radiation-hurt")))
                .toList();
        assertThat(setting).hasSize(1);
        List<String> options = ((SettingType.ChoiceType) setting.getFirst().type()).options();
        assertThat(options).containsExactly("Everyone", "Where PvP is on", "Only their owner");
        for (int i = 0; i < options.size(); i++) {
            write("radiation-hurt", options.get(i));
            assertThat(settings.sourcesHurt()).isEqualTo(SourcesHurt.values()[i]);

            Text shown = setting.getFirst().optionText(options.get(i));
            String key = shown.key().orElseThrow().substring("sciencecore.".length());
            assertThat(Files.readAllLines(Path.of("src/main/resources/Server/Languages/en-US/sciencecore.lang")))
                    .contains(key + " = " + options.get(i));
            for (String language : List.of("pt-BR", "es-ES")) {
                assertThat(Files.readAllLines(
                                Path.of("src/main/resources/Server/Languages/" + language + "/sciencecore.lang")))
                        .as(language)
                        .anyMatch(line -> line.startsWith(key + " = "));
            }
        }
    }

    /** 0.67 mSv per day on Mars: NASA/JPL-Caltech, see NOTICE. */
    @Test
    void theBarFillsOnMarsFromThePaceTheSettingNames() throws IOException {
        double fall = Rules.DEFAULT.fall();
        assertThat(Dose.NONE
                        .after(0, 0.67, new Rules(107, fall, 1, 1, true), 3600)
                        .bar())
                .isZero();
        assertThat(Dose.NONE
                        .after(0, 0.67, new Rules(108, fall, 1, 1, true), 3600)
                        .bar())
                .isPositive();
        for (String language : List.of("en-US", "pt-BR", "es-ES")) {
            assertThat(Files.readString(
                                    Path.of("src/main/resources/Server/Languages/" + language + "/sciencecore.lang"))
                            .lines()
                            .filter(line -> line.startsWith("settings.radiation_pace.desc")))
                    .as(language)
                    .singleElement()
                    .asString()
                    .contains(" 108 ");
        }
    }

    @Test
    void aPaceOrLengthOfZeroIsRefused() {
        for (String key : List.of("radiation-pace", "radiation-speed", "radiation-length")) {
            assertThat(registry.write(id(key), Optional.empty(), "0").isFailure())
                    .as(key)
                    .isTrue();
        }
    }

    @Test
    void everyTextIsInTheEnglishFileWordForWord() throws IOException {
        List<String> english =
                Files.readAllLines(Path.of("src/main/resources/Server/Languages/en-US/sciencecore.lang"));

        assertThat(registry.definitions()).hasSize(10);
        for (SettingDefinition<?> setting : registry.definitions()) {
            for (Text text : List.of(
                    setting.nameText(), setting.descriptionText(), setting.categoryText(), setting.modNameText())) {
                String key = text.key().orElseThrow().substring("sciencecore.".length());
                assertThat(english).contains(key + " = " + text.fallbackText());
            }
        }
    }

    private void write(String key, String value) {
        assertThat(registry.write(id(key), Optional.empty(), value).isSuccess())
                .as(key)
                .isTrue();
    }

    private static SettingId id(String key) {
        return new SettingId("sciencecore", key);
    }

    private SettingStore store() {
        return (SettingStore) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {SettingStore.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "get" -> Optional.ofNullable(stored.get(args[0]));
                    case "put" -> {
                        stored.put(args[0], (String) args[1]);
                        yield null;
                    }
                    case "flush" -> null;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
