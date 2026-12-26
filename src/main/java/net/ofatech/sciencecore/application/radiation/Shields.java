package net.ofatech.sciencecore.application.radiation;

import java.util.Optional;
import net.ofatech.controlcore.api.AddonTable;
import net.ofatech.controlcore.api.ClashesApi;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.application.materials.MaterialService;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.material.MaterialForm;
import net.ofatech.sciencecore.domain.model.radiation.Shield;
import net.ofatech.sciencecore.domain.ports.game.Bodies;

/** The share of radiation that blocks let through. */
public final class Shields {

    private final AddonTable<Double> registered;
    private final MaterialService materials;

    public Shields(ClashesApi clashes, MaterialService materials) {
        this.registered = clashes.table(
                "sciencecore:radiation-shields",
                Text.key("sciencecore.radiation.table_shields", "Radiation that blocks let through"));
        this.materials = materials;
    }

    public Subscription register(String modId, int priority, String blockId, double share) {
        String block = Guard.notBlank(blockId, "blockId").strip();
        return registered.put(modId, block, priority, Guard.atMost(Guard.zeroOrMore(share, "share"), 1, "share"))
                ::close;
    }

    /** What mods say about this block; empty if none does. */
    public Optional<Double> registered(String blockId) {
        return registered.find(blockId);
    }

    double passes(Bodies.Block block) {
        double solid = registered(block.itemId()).orElseGet(() -> ofMaterial(block));
        double liquid = materials
                .ofLiquid(block.liquidId())
                .map(material -> Shield.of(material, 1))
                .orElse(1.0);
        return solid * liquid;
    }

    private double ofMaterial(Bodies.Block block) {
        double otherwise = block.full() ? Shield.FULL_BLOCK : 1;
        return materials
                .ofItem(block.itemId())
                .filter(of -> block.full() && of.form().equals("block"))
                .map(MaterialForm::materialId)
                .map(material -> Shield.of(material, otherwise))
                .orElse(otherwise);
    }
}
