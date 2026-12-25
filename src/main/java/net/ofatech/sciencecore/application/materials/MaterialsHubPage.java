package net.ofatech.sciencecore.application.materials;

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

/** Puts the materials in ControlCore's hub. A player's search is kept until they leave. */
@AutoService(FeatureModule.class)
public final class MaterialsHubPage implements FeatureModule {

    public static final String ID = "sciencecore:materials";

    private final HubPagesApi pages;
    private final MaterialService materials;
    private final Texts texts;
    private final Map<PlayerId, MaterialsPage> open = new ConcurrentHashMap<>();
    private Subscription page;

    public MaterialsHubPage(HubPagesApi pages, MaterialService materials, Texts texts) {
        this.pages = pages;
        this.materials = materials;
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
                                Text.key("sciencecore.materials.table", "Materials"),
                                viewer -> of(viewer).read().elements())
                        .withIcon("Pages/ScienceCore/Icons/Materials.png")
                        .onClick(click -> of(click.player()).read().onClick().apply(click)));
    }

    @Override
    public void shutdown() {
        page.close();
    }

    private MaterialsPage of(net.ofatech.controlcore.domain.model.PlayerId viewer) {
        return open.computeIfAbsent(
                PlayerId.of(viewer.value()), id -> new MaterialsPage(id, materials, texts.forPlayer(Optional.of(id))));
    }
}
