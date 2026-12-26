package net.ofatech.sciencecore.application.radiation;

import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.controlcore.api.HubPagesApi;
import net.ofatech.controlcore.domain.event.Subscription;
import net.ofatech.controlcore.domain.model.hub.HubPage;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.application.component.FeatureModule;
import net.ofatech.sciencecore.application.component.ModuleContext;
import net.ofatech.sciencecore.application.text.Texts;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.game.Players;

/** Puts the doses in ControlCore's hub. Whom an admin chose is kept until the admin leaves. */
@AutoService(FeatureModule.class)
public final class RadiationHubPage implements FeatureModule {

    public static final String ID = "sciencecore:radiation";

    private final HubPagesApi pages;
    private final Doses doses;
    private final RadiationSettings settings;
    private final RadiationWords words;
    private final Players players;
    private final Texts texts;
    private final Map<PlayerId, RadiationPage> open = new ConcurrentHashMap<>();
    private Subscription page;

    public RadiationHubPage(
            HubPagesApi pages,
            Doses doses,
            RadiationSettings settings,
            RadiationWords words,
            Players players,
            Texts texts) {
        this.pages = pages;
        this.doses = doses;
        this.settings = settings;
        this.words = words;
        this.players = players;
        this.texts = texts;
    }

    @Override
    public void setup(ModuleContext context) {
        context.events()
                .subscribe(PlayerLeft.class, left -> open.remove(left.player().id()));
        page = pages.register(
                "sciencecore",
                0,
                HubPage.of(
                                ID,
                                Text.key("sciencecore.radiation.title", "Radiation"),
                                viewer -> of(viewer).read().elements())
                        .withIcon("Pages/ScienceCore/Icons/Radiation.png")
                        .withOrder(1)
                        .onClick(click -> of(click.player()).read().onClick().apply(click)));
    }

    @Override
    public void shutdown() {
        page.close();
    }

    private RadiationPage of(net.ofatech.controlcore.domain.model.PlayerId viewer) {
        return open.computeIfAbsent(
                PlayerId.of(viewer.value()),
                id -> new RadiationPage(id, doses, settings, words, players, texts.forPlayer(Optional.of(id))));
    }
}
