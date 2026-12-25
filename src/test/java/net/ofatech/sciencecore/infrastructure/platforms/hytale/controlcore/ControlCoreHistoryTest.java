package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ofatech.controlcore.api.HistoryApi;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.controlcore.domain.result.Error;
import net.ofatech.controlcore.domain.result.Result;
import net.ofatech.sciencecore.fakes.RecordingLog;
import org.junit.jupiter.api.Test;

class ControlCoreHistoryTest {

    private final RecordingLog log = new RecordingLog();
    private final List<Object> mods = new ArrayList<>();

    /** ControlCore refuses an entry of a mod it cannot find by this id. */
    @Test
    void entriesCarryTheIdFromTheManifest() throws IOException {
        JsonObject manifest = JsonParser.parseString(Files.readString(Path.of("src/main/resources/manifest.json")))
                .getAsJsonObject();

        record(Result.success(1L));

        assertThat(mods)
                .containsExactly(manifest.get("Group").getAsString() + ":"
                        + manifest.get("Name").getAsString());
    }

    @Test
    void aRefusedEntryIsLogged() {
        record(Result.failure(Error.validation("History.TooMany", "too often")));

        assertThat(log.contains("is not in History: too often")).isTrue();
    }

    private void record(Result<Long> answer) {
        HistoryApi history = (HistoryApi) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {HistoryApi.class}, (proxy, method, args) -> {
                    mods.add(args[0]);
                    return answer;
                });
        new ControlCoreHistory(history, log).record(Optional.empty(), "sciencecore:iron", Text.of("Iron"), "1", "2");
    }
}
