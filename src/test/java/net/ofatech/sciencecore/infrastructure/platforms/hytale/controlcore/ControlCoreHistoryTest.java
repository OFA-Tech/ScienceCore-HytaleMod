package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import net.ofatech.controlcore.application.history.ChangeHistory;
import net.ofatech.controlcore.application.players.PlayerDirectory;
import net.ofatech.controlcore.application.runtime.HistoryApiService;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.controlcore.domain.ports.config.ChangeLogStore;
import net.ofatech.controlcore.domain.ports.event.EventPublisher;
import net.ofatech.controlcore.domain.ports.game.PlayerData;
import net.ofatech.controlcore.domain.ports.game.Players;
import net.ofatech.controlcore.domain.ports.mods.ModCatalog;
import net.ofatech.controlcore.domain.ports.system.Log;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.fakes.Empty;
import net.ofatech.sciencecore.fakes.RecordingLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Records through ControlCore's own History; only the server and the disk below it are stand-ins. */
class ControlCoreHistoryTest {

    private final RecordingLog log = new RecordingLog();
    private final ChangeHistory stored = new ChangeHistory(
            Empty.of(ChangeLogStore.class),
            () -> Instant.parse("2026-01-01T00:00:00Z"),
            Empty.of(EventPublisher.class),
            Empty.of(Log.class));
    private String installed;
    private ControlCoreHistory history;

    @BeforeEach
    void start() throws IOException {
        JsonObject manifest = JsonParser.parseString(Files.readString(Path.of("src/main/resources/manifest.json")))
                .getAsJsonObject();
        installed =
                manifest.get("Group").getAsString() + ":" + manifest.get("Name").getAsString();
        // Like a server that runs only the mod our manifest names.
        ModCatalog mods = (ModCatalog) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {ModCatalog.class}, (proxy, method, args) -> {
                    if (!method.getName().equals("runningId")) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    return Optional.of(installed).filter(id -> id.equalsIgnoreCase((String) args[0]));
                });
        PlayerData names = (PlayerData) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {PlayerData.class},
                (proxy, method, args) -> Optional.of("Admin"));
        PlayerDirectory players = new PlayerDirectory(Empty.of(Players.class), names, null, null);
        history = new ControlCoreHistory(new HistoryApiService(null, null, players, stored, mods), log);
    }

    @Test
    void controlCoreKeepsTheEntryUnderOurModAndTheAdmin() {
        PlayerId admin = PlayerId.of(UUID.randomUUID());

        history.record(
                Optional.of(admin), "sciencecore:iron", Text.of("Iron: Density"), "7.874 g/cm3", "9.5 g/cm3", "");

        assertThat(log.lines).isEmpty();
        assertThat(stored.newestFirst()).singleElement().satisfies(entry -> {
            assertThat(entry.target()).isEqualTo("sciencecore:iron");
            assertThat(entry.oldValue()).isEqualTo("7.874 g/cm3");
            assertThat(entry.newValue()).isEqualTo("9.5 g/cm3");
            assertThat(entry.actor().player().map(id -> id.value())).contains(admin.value());
            assertThat(entry.actor().name()).isEqualTo("Admin");
            assertThat(entry.mod().orElseThrow().modId()).isEqualTo(installed);
            assertThat(entry.mod().orElseThrow().what().fallbackText()).isEqualTo("Iron: Density");
            assertThat(entry.adminOnly()).isFalse();
        });
    }

    @Test
    void anEntryControlCoreRefusesIsLogged() {
        history.record(Optional.empty(), "sciencecore:iron", Text.of("Iron"), "1", "2".repeat(201), "");

        assertThat(stored.newestFirst()).isEmpty();
        assertThat(log.contains("sciencecore:iron is not in History: That entry is too long"))
                .isTrue();
    }
}
