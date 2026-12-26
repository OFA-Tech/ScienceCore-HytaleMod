package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.event.PlayerJoined;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.result.ErrorType;
import net.ofatech.sciencecore.fakes.FakePlatform;
import net.ofatech.sciencecore.fakes.TestModPlatforms;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Builds every discovered component against fake ports: the "does it all resolve" test. */
class ModRuntimeTest {

    private final FakePlatform platform = new FakePlatform();
    private final ModRuntime runtime = new ModRuntime(platform, ModRuntimeTest.class.getClassLoader());

    @AfterEach
    void shutDown() {
        runtime.shutdown();
    }

    @Test
    void setupResolvesAndRegistersEveryComponent() {
        runtime.setup();

        assertThat(platform.commands.commands).containsKey("echo");
        assertThat(platform.connectedPublisher).isNotNull();
        assertThat(platform.log.contains("Set up on Fake")).isTrue();
    }

    @Test
    void gameEventsReachDiscoveredHandlers() {
        runtime.setup();
        PlayerInfo alice = platform.players.join("Alice");

        platform.connectedPublisher.publish(new PlayerJoined(alice));

        assertThat(platform.messenger.textsTo(alice.id())).containsExactly("Joined");
    }

    @Test
    void commandsRunThroughTheirSpec() {
        runtime.setup();
        PlayerInfo alice = platform.players.join("Alice");

        var ok = platform.commands.run("echo", alice, Map.of("text", "hello"));
        var empty = platform.commands.run("echo", alice, Map.of("text", " "));

        assertThat(ok.value().text()).contains("hello");
        assertThat(empty.error().type()).isEqualTo(ErrorType.VALIDATION);
        assertThat(platform.commands.commands.get("echo").spec().permission()).contains("echo");
    }

    @Test
    void apiIsAvailableOnlyBetweenSetupAndShutdown() {
        assertThat(ScienceCoreApi.find()).isEmpty();
        assertThatThrownBy(ScienceCoreApi::get).isInstanceOf(IllegalStateException.class);

        runtime.setup();
        ScienceCoreApi api = ScienceCoreApi.get();
        assertThat(api.apiVersion()).isEqualTo(ScienceCoreApi.VERSION);
        assertThat(api.calculations().heat().sunlitTemperature(0)).isZero();

        runtime.shutdown();
        assertThat(ScienceCoreApi.find()).isEmpty();
    }

    @Test
    void otherModsHearEventsThroughTheApi() {
        runtime.setup();
        PlayerInfo alice = platform.players.join("Alice");
        List<PlayerInfo> heard = new ArrayList<>();
        var subscription = ScienceCoreApi.get().events().subscribe(PlayerJoined.class, e -> heard.add(e.player()));

        platform.connectedPublisher.publish(new PlayerJoined(alice));
        subscription.close();
        platform.connectedPublisher.publish(new PlayerJoined(alice));

        assertThat(heard).containsExactly(alice);
    }

    @Test
    void modPlatformsBindOnlyWhenTheirModIsLoadedAndFailuresStayIsolated() {
        platform.mods.loaded.add(TestModPlatforms.WORKING);
        platform.mods.loaded.add(TestModPlatforms.BROKEN);
        runtime.setup();

        runtime.start();

        assertThat(platform.log.contains("Integrated with Test:Working")).isTrue();
        assertThat(platform.log.contains("Integration with Test:Broken failed")).isTrue();
        assertThat(platform.log.contains("Started!")).isTrue();
    }

    @Test
    void modPlatformsStayInactiveWhenTheirModIsMissing() {
        runtime.setup();

        runtime.start();

        assertThat(platform.log.contains("Test:Working is not installed")).isTrue();
        assertThat(platform.log.contains("Started!")).isFalse();
    }

    @Test
    void tasksAreScheduledAndRunOnceMoreAtShutdown() {
        runtime.setup();
        runtime.start();

        assertThat(platform.scheduler.entries).hasSize(2);
        platform.scheduler.runAll();
        assertThat(platform.playerData.flushes).isEqualTo(1);

        runtime.shutdown();
        assertThat(platform.scheduler.entries).allMatch(entry -> entry.cancelled);
        assertThat(platform.playerData.flushes).isEqualTo(2);
    }
}
