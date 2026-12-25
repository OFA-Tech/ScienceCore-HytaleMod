package net.ofatech.sciencecore.application.materials;

import java.util.List;
import java.util.stream.Stream;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.Material.Part;
import net.ofatech.sciencecore.domain.model.material.MaterialValue;
import net.ofatech.sciencecore.domain.model.material.ValueKind;

/** The elements and what Hytale itself has. A value stays unknown until a source we may use gives it. */
final class BuiltInMaterials {

    private static final String USGS = "U.S. Geological Survey";
    private static final String EIA = "U.S. Energy Information Administration (Sep 2026)";

    // EIA writes million Btu for a barrel, a short ton or a thousand cubic feet. 1 Btu is 1,055.05585262 J.
    private static final double MJ = 1055.05585262;
    private static final double BARREL_LITRES = 158.987294928;
    private static final double SHORT_TON_KG = 907.18474;
    private static final double THOUSAND_CUBIC_FEET_LITRES = 28_316.846592;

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
                        "K"),
                new ValueKind(
                        "sciencecore:higher-heating-value-mass",
                        Text.key(
                                "sciencecore.materials.kind.higher_heating_value_mass", "Higher heating value by mass"),
                        "MJ/kg"),
                new ValueKind(
                        "sciencecore:higher-heating-value-volume",
                        Text.key(
                                "sciencecore.materials.kind.higher_heating_value_volume",
                                "Higher heating value by volume"),
                        "MJ/L"));
    }

    static List<Material> materials() {
        return Stream.of(ElementTable.read(), others(), alloys(), fuels())
                .flatMap(List::stream)
                .toList();
    }

    private static List<Material> others() {
        return List.of(
                Material.compound("sciencecore:water", Text.key("sciencecore.material.water", "Water"))
                        .withValue(
                                "sciencecore:density", MaterialValue.of(1, USGS).withConditions("4 \u00b0C"))
                        .withValue(
                                "sciencecore:melting-point",
                                MaterialValue.of(273.15, USGS).withConditions("1 atm"))
                        .withValue(
                                "sciencecore:boiling-point",
                                MaterialValue.of(373.15, USGS).withConditions("1 atm")),
                Material.compound("sciencecore:steam", Text.key("sciencecore.material.steam", "Steam"))
                        .withValue(
                                "sciencecore:density",
                                MaterialValue.of(0.00059773, "National Bureau of Standards (1939)")
                                        .withConditions("saturated, 100 \u00b0C, 1 atm")),
                // Its density depends on the bubbles in it, so this is the range of one flow.
                Material.mixture("sciencecore:lava", Text.key("sciencecore.material.lava", "Lava"), List.of())
                        .withValue(
                                "sciencecore:density",
                                MaterialValue.range(0.33, 2.6, USGS).withConditions("Mauna Loa, 1984")),
                // No values: they depend on how much tin is in it.
                Material.mixture(
                        "sciencecore:bronze",
                        Text.key("sciencecore.material.bronze", "Bronze"),
                        List.of(Part.of("sciencecore:copper"), Part.of("sciencecore:tin"))),
                Material.fantasy("sciencecore:adamantite", Text.key("sciencecore.material.adamantite", "Adamantite")),
                Material.fantasy("sciencecore:mithril", Text.key("sciencecore.material.mithril", "Mithril")),
                Material.fantasy("sciencecore:onyxium", Text.key("sciencecore.material.onyxium", "Onyxium")),
                Material.fantasy("sciencecore:prisma", Text.key("sciencecore.material.prisma", "Prisma")));
    }

    /** Alloys of one exact make-up, each with the one value that was measured on it. The rest is unknown. */
    private static List<Material> alloys() {
        return List.of(
                alloy(
                                "brass-90",
                                "Brass (90% Copper)",
                                Part.of("sciencecore:copper", 0.9026),
                                Part.of("sciencecore:zinc", 0.097))
                        .withValue("sciencecore:density", bureau(8.804, 1921, "cold-rolled, 15 \u00b0C")),
                alloy(
                                "brass-70",
                                "Brass (70% Copper)",
                                Part.of("sciencecore:copper", 0.7028),
                                Part.of("sciencecore:zinc", 0.2966))
                        .withValue("sciencecore:density", bureau(8.528, 1921, "cold-rolled, 15 \u00b0C")),
                alloy(
                                "carbon-steel-0-28",
                                "Carbon Steel (0.28% Carbon)",
                                Part.of("sciencecore:iron"),
                                Part.of("sciencecore:carbon", 0.0028))
                        .withValue("sciencecore:density", bureau(7.850, 1927, "hot-rolled, 20 \u00b0C")),
                alloy(
                                "carbon-steel-0-60",
                                "Carbon Steel (0.60% Carbon)",
                                Part.of("sciencecore:iron"),
                                Part.of("sciencecore:carbon", 0.006))
                        .withValue("sciencecore:density", bureau(7.838, 1927, "hot-rolled, 20 \u00b0C")),
                alloy(
                                "leaded-bronze",
                                "Leaded Bronze (10% Tin, 20% Lead)",
                                Part.of("sciencecore:copper", 0.6982),
                                Part.of("sciencecore:tin", 0.0972),
                                Part.of("sciencecore:lead", 0.205))
                        .withValue("sciencecore:density", bureau(9.028, 1934, "as cast")),
                alloy(
                                "ti-6al-4v",
                                "Titanium Ti-6Al-4V",
                                Part.of("sciencecore:titanium", 0.892),
                                Part.of("sciencecore:aluminum", 0.061),
                                Part.of("sciencecore:vanadium", 0.042))
                        .withValue("sciencecore:melting-point", bureau(1943, 1977, "starts to melt, 1 atm argon")));
    }

    private static Material alloy(String key, String name, Part... parts) {
        return Material.mixture(
                "sciencecore:" + key, Text.key("sciencecore.material." + key.replace('-', '_'), name), List.of(parts));
    }

    private static MaterialValue bureau(double value, int year, String conditions) {
        return MaterialValue.of(value, "National Bureau of Standards (" + year + ")")
                .withConditions(conditions);
    }

    /** Only what EIA gives: the higher heating value, for a volume or a mass. The rest is unknown. */
    private static List<Material> fuels() {
        return List.of(
                perVolume(fuel("gasoline", "Gasoline"), 5.222, BARREL_LITRES, "without ethanol"),
                perVolume(fuel("diesel", "Diesel"), 5.770, BARREL_LITRES, "15 ppm sulfur or less"),
                perVolume(fuel("kerosene", "Kerosene"), 5.670, BARREL_LITRES, "average"),
                perVolume(fuel("heavy-fuel-oil", "Heavy Fuel Oil"), 6.287, BARREL_LITRES, "average"),
                perVolume(fuel("crude-oil", "Crude Oil"), 5.800, BARREL_LITRES, "average, 1950"),
                perVolume(
                        Material.compound("sciencecore:ethanol", Text.key("sciencecore.material.ethanol", "Ethanol")),
                        3.539,
                        BARREL_LITRES,
                        "undenatured"),
                perVolume(fuel("biodiesel", "Biodiesel"), 5.359, BARREL_LITRES, "average"),
                perVolume(
                        fuel("natural-gas", "Natural Gas"),
                        1.036,
                        THOUSAND_CUBIC_FEET_LITRES,
                        "US average, 60 \u00b0F, 14.73 psi"),
                perMass(fuel("anthracite", "Anthracite"), 25, 25, "US average, as received"),
                perMass(fuel("bituminous-coal", "Bituminous Coal"), 24, 24, "US average, as received"),
                perMass(fuel("subbituminous-coal", "Subbituminous Coal"), 17, 18, "US average, as received"),
                perMass(fuel("lignite", "Lignite"), 13, 13, "US average, as received"),
                perMass(fuel("coke", "Coke"), 24.8, 24.8, "average"));
    }

    private static Material fuel(String key, String name) {
        return Material.mixture(
                "sciencecore:" + key, Text.key("sciencecore.material." + key.replace('-', '_'), name), List.of());
    }

    private static Material perVolume(Material fuel, double millionBtu, double litres, String conditions) {
        return fuel.withValue(
                "sciencecore:higher-heating-value-volume",
                MaterialValue.of(millionBtu * MJ / litres, EIA).withConditions(conditions));
    }

    private static Material perMass(Material fuel, double low, double high, String conditions) {
        return fuel.withValue(
                "sciencecore:higher-heating-value-mass",
                MaterialValue.range(low * MJ / SHORT_TON_KG, high * MJ / SHORT_TON_KG, EIA)
                        .withConditions(conditions));
    }
}
