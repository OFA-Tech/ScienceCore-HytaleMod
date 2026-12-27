package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.ofatech.controlcore.application.persistence.PlayerDataService;
import net.ofatech.controlcore.domain.ports.game.PlayerData;
import net.ofatech.controlcore.domain.ports.system.Log;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.fakes.Empty;
import net.ofatech.sciencecore.fakes.RecordingLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Saves through ControlCore's own player data; only the file below it is a stand-in. */
class ControlCoreDosesTest {

    private static final String ENTRY = "mod:sciencecore:dose";
    private static final Dose DOSE = new Dose(1.0 / 3, Stage.FALSE_RECOVERY, 599.5, 60, 12.25, true, 0.67);

    private final PlayerId player = PlayerId.of(UUID.randomUUID());
    private final RecordingLog log = new RecordingLog();
    private final Map<String, String> saved = new HashMap<>();
    private final ControlCoreDoses doses =
            new ControlCoreDoses(new PlayerDataService(file(), Empty.of(Log.class)), log);

    @Test
    void aDoseComesBackAsItWas() {
        assertThat(doses.read(player)).isEmpty();

        doses.write(player, DOSE);

        assertThat(doses.read(player)).contains(DOSE);
        assertThat(log.lines).isEmpty();
    }

    @Test
    void theMedicineIsSavedAndASaveFromBeforeItCounted() {
        Dose treated = new Dose(1, Stage.FALSE_RECOVERY, 599.5, 60, 12.25, true, 0.67, true);
        doses.write(player, treated);
        assertThat(doses.read(player)).contains(treated);

        saved.put(
                ENTRY,
                "{\"version\":1,\"quick\":1,\"stage\":\"ILLNESS\",\"stageLeft\":9,\"restLeft\":0,\"bar\":0,\"healsSlowly\":false,\"real\":0}");
        assertThat(doses.read(player)).contains(new Dose(1, Stage.ILLNESS, 9, 0, 0, false, 0));
        assertThat(log.lines).isEmpty();
    }

    @Test
    void aSaveStaysUnder300Bytes() {
        double third = 1.0 / 3;
        doses.write(player, new Dose(third, Stage.BEFORE_SICKNESS, third, third, third, false, third, true));

        assertThat(saved.get(ENTRY).getBytes(StandardCharsets.UTF_8)).hasSizeLessThan(300);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "not json",
                "{\"version\":1}",
                "{\"version\":1,\"quick\":-1,\"stage\":\"NONE\",\"stageLeft\":0,\"restLeft\":0,\"bar\":0,\"healsSlowly\":false,\"real\":0}",
                "{\"version\":2,\"quick\":1,\"stage\":\"NONE\",\"stageLeft\":0,\"restLeft\":0,\"bar\":0,\"healsSlowly\":false,\"real\":0}"
            })
    void aSaveWeCannotReadIsSetAsideAndLogged(String broken) {
        saved.put(ENTRY, broken);

        assertThat(doses.read(player)).isEmpty();

        assertThat(saved).doesNotContainKey(ENTRY).containsValue(broken);
        assertThat(log.contains(player.value().toString())).isTrue();
        doses.write(player, DOSE);
        assertThat(saved).containsValue(broken);
    }

    private PlayerData file() {
        return (PlayerData) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {PlayerData.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "get" -> Optional.ofNullable(saved.get((String) args[1]));
                    case "put" -> {
                        saved.put((String) args[1], (String) args[2]);
                        yield null;
                    }
                    case "remove" -> {
                        saved.remove((String) args[1]);
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
