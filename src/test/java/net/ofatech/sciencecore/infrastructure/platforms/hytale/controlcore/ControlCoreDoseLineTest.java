package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.ofatech.controlcore.api.ControlCoreEvents;
import net.ofatech.controlcore.application.hud.HudService;
import net.ofatech.controlcore.application.settings.ModNames;
import net.ofatech.controlcore.application.settings.SettingsRegistry;
import net.ofatech.controlcore.domain.model.hud.HudElement;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.controlcore.domain.ports.config.SettingLayers;
import net.ofatech.controlcore.domain.ports.config.SettingStore;
import net.ofatech.controlcore.domain.ports.event.EventPublisher;
import net.ofatech.controlcore.domain.ports.game.PlayerContext;
import net.ofatech.controlcore.domain.ports.game.PlayerData;
import net.ofatech.controlcore.domain.ports.game.PlayerWorlds;
import net.ofatech.controlcore.domain.ports.game.Players;
import net.ofatech.controlcore.domain.ports.system.Log;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.fakes.Empty;
import net.ofatech.sciencecore.fakes.FakeDoseLine;
import org.junit.jupiter.api.Test;

/** Runs on ControlCore's own HUD code. */
class ControlCoreDoseLineTest {

    private static final PlayerId PLAYER = PlayerId.of(new UUID(0, 1));
    private static final Optional<String> LINE = Optional.of("Radiation: Illness, 1:00");

    private final HudService huds = new HudService(
            new SettingsRegistry(
                    Empty.of(SettingStore.class),
                    Empty.of(PlayerData.class),
                    Empty.of(EventPublisher.class),
                    Empty.of(ControlCoreEvents.class),
                    Empty.of(Log.class),
                    new ModNames(),
                    Empty.of(PlayerWorlds.class),
                    Empty.of(Players.class),
                    Empty.of(SettingLayers.class)),
            (player, hide, show) -> CompletableFuture.completedFuture(true),
            connectedPlayers(),
            Empty.of(PlayerContext.class),
            Empty.of(Log.class),
            Instant::now,
            null);
    private final FakeDoseLine drawn = new FakeDoseLine();
    private final ControlCoreDoseLine line = new ControlCoreDoseLine(huds, drawn);

    @Test
    void theLineIsDrawnUntilThePlayerHidesTheirHud() {
        line.show(PLAYER, LINE);
        assertThat(drawn.of(PLAYER)).isEqualTo(LINE.get());

        huds.setHidden(net.ofatech.controlcore.domain.model.PlayerId.of(PLAYER.value()), true);
        line.show(PLAYER, LINE);

        assertThat(drawn.of(PLAYER)).isEqualTo("(no line)");
    }

    @Test
    void playersGetAPreferenceForItInTheirLanguage() throws IOException {
        List<String> english =
                Files.readAllLines(Path.of("src/main/resources/Server/Languages/en-US/sciencecore.lang"));

        assertThat(huds.elements()).singleElement().satisfies(element -> {
            assertThat(element.preferenceId().toString()).isEqualTo("sciencecore:hud.radiation");
            assertThat(element.visibleByDefault()).isTrue();
            for (Text text : texts(element)) {
                assertThat(english)
                        .contains(text.key().orElseThrow().substring("sciencecore.".length()) + " = "
                                + text.fallbackText());
            }
        });
    }

    private static List<Text> texts(HudElement element) {
        return List.of(element.nameText(), element.descriptionText());
    }

    private static Players connectedPlayers() {
        return (Players) Proxy.newProxyInstance(
                ControlCoreDoseLineTest.class.getClassLoader(),
                new Class<?>[] {Players.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "connection" -> Optional.of("connection");
                    case "online" -> List.of();
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
