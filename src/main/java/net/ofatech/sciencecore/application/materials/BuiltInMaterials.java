package net.ofatech.sciencecore.application.materials;

import java.util.List;
import java.util.stream.Stream;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.Material.Part;
import net.ofatech.sciencecore.domain.model.material.ValueKind;

/** The elements and what Hytale itself has. A value stays unknown until a source we may use gives it. */
final class BuiltInMaterials {

    private BuiltInMaterials() {}

    static List<ValueKind> kinds() {
        return List.of(
                new ValueKind(
                        "sciencecore:atomic-weight",
                        Text.key("sciencecore.materials.kind.atomic_weight", "Atomic weight"),
                        "u"),
                new ValueKind(
                        "sciencecore:density", Text.key("sciencecore.materials.kind.density", "Density"), "g/cm³"),
                new ValueKind(
                        "sciencecore:melting-point",
                        Text.key("sciencecore.materials.kind.melting_point", "Melting point"),
                        "K"),
                new ValueKind(
                        "sciencecore:boiling-point",
                        Text.key("sciencecore.materials.kind.boiling_point", "Boiling point"),
                        "K"));
    }

    static List<Material> materials() {
        return Stream.concat(ElementTable.read().stream(), others().stream()).toList();
    }

    private static List<Material> others() {
        return List.of(
                Material.compound("sciencecore:water", Text.key("sciencecore.material.water", "Water")),
                Material.mixture("sciencecore:lava", Text.key("sciencecore.material.lava", "Lava"), List.of()),
                Material.mixture(
                        "sciencecore:bronze",
                        Text.key("sciencecore.material.bronze", "Bronze"),
                        List.of(Part.of("sciencecore:copper"), Part.of("sciencecore:tin"))),
                Material.fantasy("sciencecore:adamantite", Text.key("sciencecore.material.adamantite", "Adamantite")),
                Material.fantasy("sciencecore:mithril", Text.key("sciencecore.material.mithril", "Mithril")),
                Material.fantasy("sciencecore:onyxium", Text.key("sciencecore.material.onyxium", "Onyxium")),
                Material.fantasy("sciencecore:prisma", Text.key("sciencecore.material.prisma", "Prisma")));
    }
}
