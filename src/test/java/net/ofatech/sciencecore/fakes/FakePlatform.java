package net.ofatech.sciencecore.fakes;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.controlcore.api.ClashesApi;
import net.ofatech.controlcore.api.HubPagesApi;
import net.ofatech.controlcore.api.SavesApi;
import net.ofatech.controlcore.application.clashes.ClashesService;
import net.ofatech.controlcore.application.runtime.ClashesApiService;
import net.ofatech.controlcore.application.runtime.SavesApiService;
import net.ofatech.controlcore.application.saves.SavesService;
import net.ofatech.controlcore.application.settings.ModNames;
import net.ofatech.controlcore.infrastructure.persistence.DiskSaveFiles;
import net.ofatech.controlcore.infrastructure.persistence.GsonSaveText;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.command.CommandRegistrar;
import net.ofatech.sciencecore.domain.ports.config.MaterialFile;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.event.EventPublisher;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.domain.ports.game.ChangeHistory;
import net.ofatech.sciencecore.domain.ports.game.DoseLine;
import net.ofatech.sciencecore.domain.ports.game.DoseStore;
import net.ofatech.sciencecore.domain.ports.game.GameItems;
import net.ofatech.sciencecore.domain.ports.game.Messenger;
import net.ofatech.sciencecore.domain.ports.game.Permissions;
import net.ofatech.sciencecore.domain.ports.game.PlayerData;
import net.ofatech.sciencecore.domain.ports.game.Players;
import net.ofatech.sciencecore.domain.ports.game.Scheduler;
import net.ofatech.sciencecore.domain.ports.game.Worlds;
import net.ofatech.sciencecore.domain.ports.mods.Claims;
import net.ofatech.sciencecore.domain.ports.mods.ModLookup;
import net.ofatech.sciencecore.domain.ports.mods.RadiationAnswers;
import net.ofatech.sciencecore.domain.ports.platform.Platform;
import net.ofatech.sciencecore.domain.ports.platform.PortBinder;
import net.ofatech.sciencecore.domain.ports.system.Clock;
import net.ofatech.sciencecore.domain.ports.system.Log;
import net.ofatech.sciencecore.domain.ports.system.Translations;
import net.ofatech.sciencecore.infrastructure.i18n.BundledTranslations;
import net.ofatech.sciencecore.infrastructure.persistence.GsonMaterialFile;

/** In-memory host used instead of Hytale in tests. */
public final class FakePlatform implements Platform {

    public final RecordingLog log = new RecordingLog();
    public final FakeClock clock = new FakeClock();
    public final FakePlayers players = new FakePlayers();
    public final FakeMessenger messenger = new FakeMessenger();
    public final FakePlayerData playerData = new FakePlayerData();
    public final FakeScheduler scheduler = new FakeScheduler();
    public final FakeCommandRegistrar commands = new FakeCommandRegistrar();
    public final FakeModLookup mods = new FakeModLookup();
    public final FakeGameItems gameItems = new FakeGameItems();
    public final FakeHistory history = new FakeHistory();
    public final FakeBodies bodies = new FakeBodies();
    public final FakeWorlds worlds = new FakeWorlds();
    public final FakeClaims claims = new FakeClaims();
    public final FakeRadiation radiation = new FakeRadiation();
    public final FakeDoseLine doseLine = new FakeDoseLine();
    // ControlCore's own code. What is null serves only calls for one player and player saves, which we do not make.
    private final ModNames modNames = new ModNames();
    private final ClashesService clashesService = new ClashesService(modNames, null, null, new ControlCoreLog(log));
    public final ClashesApi clashes = new ClashesApiService(clashesService, null);
    public final FakeHub hub = new FakeHub(clashesService, modNames, new ControlCoreLog(log));
    public final SavesApi saves = new SavesApiService(
            new SavesService(
                    new DiskSaveFiles(new ControlCoreLog(log)),
                    new GsonSaveText(),
                    null,
                    null,
                    new ControlCoreLog(log)),
            null,
            null,
            null);
    /** This mod's own permissions a player does not have. */
    public final Map<PlayerId, List<String>> deniedNodesFor = new ConcurrentHashMap<>();

    /** What the mod records in; {@link #history} unless a test needs ControlCore's own. */
    public ChangeHistory usedHistory = history;

    public Path materialFile = temporaryFolder().resolve("materials.json");
    public EventPublisher connectedPublisher;

    @Override
    public String name() {
        return "Fake";
    }

    @Override
    public void bind(PortBinder binder) {
        binder.bind(Log.class, log);
        binder.bind(Clock.class, clock);
        binder.bind(Players.class, players);
        binder.bind(Messenger.class, messenger);
        binder.bind(Permissions.class, new Permissions() {
            @Override
            public boolean has(PlayerId player, String node) {
                return true;
            }

            @Override
            public boolean hasOwn(PlayerId player, String node) {
                return !deniedNodesFor.getOrDefault(player, List.of()).contains(node);
            }
        });
        binder.bind(Translations.class, new BundledTranslations());
        binder.bind(GameItems.class, gameItems);
        binder.bind(MaterialFile.class, new GsonMaterialFile(materialFile));
        binder.bind(ClashesApi.class, clashes);
        binder.bind(SavesApi.class, saves);
        binder.bind(HubPagesApi.class, hub.api);
        binder.bind(ChangeHistory.class, usedHistory);
        binder.bind(Bodies.class, bodies);
        binder.bind(Worlds.class, worlds);
        binder.bind(Claims.class, claims);
        binder.bind(DoseStore.class, radiation);
        binder.bind(DoseLine.class, doseLine);
        binder.bind(RadiationSettings.class, radiation);
        binder.bind(RadiationAnswers.class, radiation);
        binder.bind(PlayerData.class, playerData);
        binder.bind(Scheduler.class, scheduler);
        binder.bind(CommandRegistrar.class, commands);
        binder.bind(ModLookup.class, mods);
    }

    @Override
    public void connect(EventPublisher publisher) {
        connectedPublisher = publisher;
    }

    private static Path temporaryFolder() {
        try {
            return Files.createTempDirectory("sciencecore");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
