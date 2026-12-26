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
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.controlcore.domain.ports.config.SettingStore;
import net.ofatech.controlcore.domain.ports.event.EventPublisher;
import net.ofatech.controlcore.domain.ports.game.PlayerData;
import net.ofatech.controlcore.domain.ports.system.Log;
import net.ofatech.sciencecore.domain.model.radiation.Rules;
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
                    new ModNames()),
            null,
            null,
            null);
    private final ControlCoreRadiationSettings settings = new ControlCoreRadiationSettings(registry);

    @Test
    void theDefaultsAreTheOnesTheOwnerChose() {
        assertThat(settings.on()).isTrue();
        assertThat(settings.rules()).isEqualTo(Rules.DEFAULT);
        assertThat(settings.rules().deadly()).isTrue();
        assertThat(settings.gearRadiates()).isFalse();
        assertThat(settings.containersRadiate()).isTrue();
    }

    @Test
    void whatAnAdminWritesCountsAtOnce() {
        write("radiation", "off");
        write("radiation-kills", "off");
        write("radiation-pace", "179");
        write("radiation-fall", "0");
        write("radiation-speed", "2");
        write("radiation-length", "0.5");
        write("radiation-gear", "on");
        write("radiation-containers", "off");

        assertThat(settings.on()).isFalse();
        assertThat(settings.gearRadiates()).isTrue();
        assertThat(settings.containersRadiate()).isFalse();
        assertThat(settings.rules()).isEqualTo(new Rules(179, 0, 2, 0.5, false));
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

        assertThat(registry.definitions()).hasSize(8);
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
