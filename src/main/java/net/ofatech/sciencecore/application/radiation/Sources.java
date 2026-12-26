package net.ofatech.sciencecore.application.radiation;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.controlcore.api.AddonTable;
import net.ofatech.controlcore.api.ClashesApi;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.application.materials.MaterialService;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.Ids;
import net.ofatech.sciencecore.domain.model.material.MaterialForm;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.game.GameItems;

/** What materials and items give off. Empty means unknown. */
public final class Sources {

    /** A stack that gives off something. */
    public record Stack(String itemId, Emission emission) {}

    private static final String OURS = "sciencecore";

    private final AddonTable<Emission> ofMaterials;
    private final AddonTable<Emission> ofItems;
    private final MaterialService materials;
    private final RadiationSettings settings;
    private final Map<String, String> otherOres;
    private final Map<String, String> gear;

    public Sources(ClashesApi clashes, MaterialService materials, RadiationSettings settings, GameItems game) {
        this.ofMaterials = clashes.table(
                "sciencecore:radiation-materials",
                Text.key("sciencecore.radiation.table_materials", "Radiation of materials"));
        this.ofItems = clashes.table(
                "sciencecore:radiation-items", Text.key("sciencecore.radiation.table_items", "Radiation of items"));
        this.materials = materials;
        this.settings = settings;
        this.otherOres = game.otherOres();
        this.gear = game.gear();
        // Made for the game: we have no real rate that we may use.
        registerMaterial(OURS, 0, "sciencecore:thorium", Emission.game(Emission.GAMMA, 0.1));
        registerMaterial(OURS, 0, "sciencecore:uranium", Emission.game(Emission.GAMMA, 0.3));
    }

    public Subscription registerMaterial(String modId, int priority, String materialId, Emission emission) {
        Guard.aboveZero(Guard.notNull(emission, "emission").grayPerHour(), "grayPerHour");
        return ofMaterials.put(modId, Ids.of(materialId), priority, emission)::close;
    }

    public Subscription registerItem(String modId, int priority, String itemId, Emission emission) {
        String item = Guard.notBlank(itemId, "itemId").strip();
        return ofItems.put(modId, item, priority, Guard.notNull(emission, "emission"))::close;
    }

    public Optional<Emission> ofMaterial(String materialId) {
        return Ids.parse(materialId).flatMap(ofMaterials::find);
    }

    public Optional<Emission> ofItem(String itemId) {
        return ofItems.find(itemId).or(() -> fromMaterial(itemId));
    }

    /** What these stacks give off, one entry for each that is known to give off something. */
    public List<Stack> of(Collection<String> stacks) {
        return stacks.stream()
                .flatMap(item -> ofItem(item).map(emission -> new Stack(item, emission)).stream())
                .filter(stack -> stack.emission().grayPerHour() > 0)
                .toList();
    }

    private Optional<Emission> fromMaterial(String itemId) {
        if (gear.containsKey(itemId)) {
            return settings.gearRadiates() ? ofMaterial(gear.get(itemId)) : Optional.of(Emission.NONE);
        }
        return materials
                .ofItem(itemId)
                .map(MaterialForm::materialId)
                .or(() -> Optional.ofNullable(otherOres.get(itemId)))
                .flatMap(this::ofMaterial);
    }
}
