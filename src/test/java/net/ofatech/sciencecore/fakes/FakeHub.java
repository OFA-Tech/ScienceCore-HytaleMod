package net.ofatech.sciencecore.fakes;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.ofatech.controlcore.api.ControlCoreEvents;
import net.ofatech.controlcore.api.HubPagesApi;
import net.ofatech.controlcore.application.clashes.ClashesService;
import net.ofatech.controlcore.application.hub.HubExtensions;
import net.ofatech.controlcore.application.hub.HubPages;
import net.ofatech.controlcore.application.settings.ModNames;
import net.ofatech.controlcore.application.settings.SettingsRegistry;
import net.ofatech.controlcore.domain.model.hub.HubPage;
import net.ofatech.controlcore.domain.ports.config.SettingLayers;
import net.ofatech.controlcore.domain.ports.config.SettingStore;
import net.ofatech.controlcore.domain.ports.event.EventPublisher;
import net.ofatech.controlcore.domain.ports.game.PlayerData;
import net.ofatech.controlcore.domain.ports.game.PlayerWorlds;
import net.ofatech.controlcore.domain.ports.game.Players;
import net.ofatech.controlcore.domain.ports.system.Log;

/** ControlCore's own list of hub pages, with no settings changed. Only drawing them needs a server. */
public final class FakeHub {

    public final HubPagesApi api;

    FakeHub(ClashesService clashes, ModNames names, Log log) {
        SettingsRegistry settings = new SettingsRegistry(
                Empty.of(SettingStore.class),
                Empty.of(PlayerData.class),
                Empty.of(EventPublisher.class),
                Empty.of(ControlCoreEvents.class),
                log,
                names,
                Empty.of(PlayerWorlds.class),
                Empty.of(Players.class),
                Empty.of(SettingLayers.class));
        api = new HubPages(clashes, settings, names, new HubExtensions(clashes, settings, names, log, null), log, null);
    }

    public Map<String, HubPage> pages() {
        return api.all().stream().collect(Collectors.toMap(HubPage::id, Function.identity()));
    }
}
