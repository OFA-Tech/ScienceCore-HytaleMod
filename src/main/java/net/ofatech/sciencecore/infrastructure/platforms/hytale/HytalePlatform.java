package net.ofatech.sciencecore.infrastructure.platforms.hytale;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import net.ofatech.controlcore.api.ClashesApi;
import net.ofatech.controlcore.api.ControlCoreApi;
import net.ofatech.controlcore.api.HubPagesApi;
import net.ofatech.controlcore.api.SavesApi;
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
import net.ofatech.sciencecore.infrastructure.persistence.JsonPlayerDataStore;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.command.HytaleCommandRegistrar;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore.ControlCoreClaims;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore.ControlCoreDoseLine;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore.ControlCoreDoses;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore.ControlCoreHistory;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore.ControlCoreRadiationAnswers;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore.ControlCoreRadiationSettings;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.event.HytaleGameEvents;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.i18n.HytaleTranslations;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.log.HytaleLog;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.materials.HytaleGameItems;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.mods.HytaleModLookup;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.player.HytaleBodies;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.player.HytaleDoseLine;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.player.HytaleMessenger;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.player.HytalePermissions;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.player.HytalePlayers;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.world.HytaleScheduler;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.world.HytaleWorlds;
import net.ofatech.sciencecore.infrastructure.system.SystemClock;

/** Translates the Hytale server API into our ports. Built from the plugin instance. */
public final class HytalePlatform implements Platform {

    private final JavaPlugin plugin;

    public HytalePlatform(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String name() {
        return "Hytale";
    }

    @Override
    public void bind(PortBinder binder) {
        Log log = new HytaleLog(plugin.getLogger());
        HytalePlayers players = new HytalePlayers();
        binder.bind(Log.class, log);
        binder.bind(Clock.class, new SystemClock());
        binder.bind(Players.class, players);
        binder.bind(Messenger.class, new HytaleMessenger());
        binder.bind(Permissions.class, new HytalePermissions(plugin.getBasePermission()));
        binder.bind(Scheduler.class, new HytaleScheduler(plugin.getTaskRegistry(), log));
        binder.bind(
                PlayerData.class,
                new JsonPlayerDataStore(plugin.getDataDirectory().resolve("players.json"), log));
        binder.bind(
                CommandRegistrar.class,
                new HytaleCommandRegistrar(plugin.getCommandRegistry(), plugin.getBasePermission(), log));
        binder.bind(Bodies.class, new HytaleBodies(plugin.getEntityStoreRegistry(), log));
        binder.bind(Worlds.class, new HytaleWorlds());
        binder.bind(ModLookup.class, new HytaleModLookup());
        binder.bind(Translations.class, new HytaleTranslations(new BundledTranslations()));
        binder.bind(GameItems.class, new HytaleGameItems(plugin.getEventRegistry(), log));
        binder.bind(
                MaterialFile.class,
                new GsonMaterialFile(plugin.getDataDirectory().resolve("materials.json")));
        ControlCoreApi controlCore = ControlCoreApi.get();
        binder.bind(ClashesApi.class, controlCore.clashes());
        binder.bind(SavesApi.class, controlCore.saves());
        binder.bind(HubPagesApi.class, controlCore.hub().pages());
        binder.bind(ChangeHistory.class, new ControlCoreHistory(controlCore.history(), log));
        binder.bind(DoseStore.class, new ControlCoreDoses(controlCore.playerData(), log));
        binder.bind(DoseLine.class, new ControlCoreDoseLine(controlCore.huds(), new HytaleDoseLine(log)));
        binder.bind(RadiationSettings.class, new ControlCoreRadiationSettings(controlCore.settings()));
        binder.bind(Claims.class, new ControlCoreClaims(controlCore.claims()));
        binder.bind(RadiationAnswers.class, new ControlCoreRadiationAnswers(controlCore.links()));
    }

    @Override
    public void connect(EventPublisher publisher) {
        new HytaleGameEvents(plugin.getEventRegistry(), publisher).register();
    }
}
