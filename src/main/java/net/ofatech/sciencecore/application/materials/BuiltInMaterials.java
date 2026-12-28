package net.ofatech.sciencecore.application.materials;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.Material.Part;
import net.ofatech.sciencecore.domain.model.material.MaterialValue;
import net.ofatech.sciencecore.domain.model.material.MaterialValue.Basis;
import net.ofatech.sciencecore.domain.model.material.ValueKind;

/** The elements and what Hytale itself has. A value stays unknown until a source we may use gives it. */
final class BuiltInMaterials {

    private static final String USGS = "U.S. Geological Survey";
    private static final String EIA = "U.S. Energy Information Administration (Sep 2026)";
    private static final String AFDC = "U.S. Department of Energy (AFDC)";
    private static final String NIOSH = "NIOSH Pocket Guide (CDC)";

    // EIA writes million Btu for a barrel, a short ton or a thousand cubic feet. 1 Btu is 1,055.05585262 J.
    private static final double MJ = 1055.05585262;
    private static final double BARREL_LITRES = 158.987294928;
    private static final double SHORT_TON_KG = 907.18474;
    private static final double THOUSAND_CUBIC_FEET_LITRES = 28_316.846592;

    private static final Map<String, Double> ATOMIC_WEIGHTS = ElementTable.read().stream()
            .filter(element -> element.values().containsKey("sciencecore:atomic-weight"))
            .collect(Collectors.toMap(
                    Material::id,
                    element -> element.values().get("sciencecore:atomic-weight").low()));

    private static final double CALORIE = 4.184;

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
                        "sciencecore:specific-heat",
                        Text.key("sciencecore.materials.kind.specific_heat", "Specific heat"),
                        "J/(kg·K)"),
                new ValueKind(
                        "sciencecore:heat-to-melting-point",
                        Text.key("sciencecore.materials.kind.heat_to_melting_point", "Heat to reach the melting point"),
                        "kJ/kg"),
                new ValueKind(
                        "sciencecore:heat-of-melting",
                        Text.key("sciencecore.materials.kind.heat_of_melting", "Heat to melt"),
                        "kJ/kg"),
                new ValueKind(
                        "sciencecore:heat-of-evaporation",
                        Text.key("sciencecore.materials.kind.heat_of_evaporation", "Heat to evaporate"),
                        "kJ/kg"),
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
                        "MJ/L"),
                new ValueKind(
                        "sciencecore:half-life", Text.key("sciencecore.materials.kind.half_life", "Half-life"), "yr"));
    }

    static List<Material> materials() {
        return Stream.of(elements(), isotopes(), others(), alloys(), minerals(), fuels(), chemicals())
                .flatMap(List::stream)
                .toList();
    }

    /** The elements, some with the heat to warm and to melt them. Each number is as the bulletin has it, for a mole. */
    private static List<Material> elements() {
        Map<String, Map<String, MaterialValue>> heat = Map.ofEntries(
                // The table of this page makes 11.31 of the 11.94, but Bulletin 1259 has 11.945 on its page and in its
                // table.
                Map.entry("sciencecore:silver", heat(107.868, 25.40, "1234.9", 21.41, 11.94)),
                Map.entry("sciencecore:aluminum", heat(26.9822, 24.21, "933.5", 19.26, 10.71)),
                Map.entry("sciencecore:gold", heat(196.967, 25.18, "1336.15", 21.80, 12.55)),
                Map.entry("sciencecore:cobalt", heat(58.933, 24.81, "1768", 30.50, 16.19)),
                Map.entry("sciencecore:copper", heat(63.546, 24.43, "1357.8", 21.82, 13.14)),
                Map.entry("sciencecore:nickel", heat(58.69, 25.99, "1728", 27.41, 17.16)),
                Map.entry("sciencecore:lead", heat(207.2, 26.65, "600.6", 14.23, 4.81)),
                Map.entry("sciencecore:tin", heat(118.710, 27.11, "505.1", 11.88, 7.195)),
                Map.entry("sciencecore:zinc", heat(65.390, 25.39, "692.7", 15.62, 7.32)),
                Map.entry(
                        "sciencecore:iron",
                        heatOfTwoBulletins(55.847, 25.08, "1809", 13.81, 55.847, "1809", 14.020, "272.0")),
                Map.entry(
                        "sciencecore:titanium",
                        heatOfTwoBulletins(47.88, 25.25, "1939", 14.15, 47.900, "1943", 13.358, "322.5")));
        return ElementTable.read().stream()
                .map(element -> {
                    Material heated = element;
                    for (var value : heat.getOrDefault(element.id(), Map.of()).entrySet()) {
                        heated = heated.withValue(value.getKey(), value.getValue());
                    }
                    return heated;
                })
                .toList();
    }

    /**
     * From Bulletin 2131.
     *
     * @param mole grams in a mole
     * @param capacity J/(mol K) at 25 degrees Celsius
     * @param melts the kelvins it melts at
     * @param warming J/(mol K), the heat to get there divided by those kelvins
     * @param melting kJ/mol
     */
    private static Map<String, MaterialValue> heat(
            double mole, double capacity, String melts, double warming, double melting) {
        return heat(
                capacity * 1000 / mole,
                warming * Double.parseDouble(melts) / mole,
                melts,
                melting * 1000 / mole,
                melts,
                USGS);
    }

    /** Bulletin 2131 stops before these melt, so the heat to get there, in kcal/mol, is from the older Bulletin 1259. */
    private static Map<String, MaterialValue> heatOfTwoBulletins(
            double mole,
            double capacity,
            String melts,
            double melting,
            double oldMole,
            String oldMelts,
            double oldWarming,
            String notUsed) {
        return heat(
                capacity * 1000 / mole,
                oldWarming * CALORIE * 1000 / oldMole,
                oldMelts,
                melting * 1000 / mole,
                melts,
                USGS
                        + ": heat to reach the melting point from Bulletin 1259 (1968), heat to melt from Bulletin 2131 (1995)."
                        + " Bulletin 1259 has " + notUsed + " kJ/kg to melt, not used");
    }

    private static Map<String, MaterialValue> heat(
            double specific, double toMelting, String warmedTo, double toMelt, String meltedAt, String source) {
        return Map.of(
                "sciencecore:specific-heat", MaterialValue.of(specific, USGS).withConditions("25 \u00b0C"),
                "sciencecore:heat-to-melting-point",
                        MaterialValue.of(toMelting, source).withConditions("from 25 \u00b0C to " + warmedTo + " K"),
                "sciencecore:heat-of-melting",
                        MaterialValue.of(toMelt, source).withConditions("at " + meltedAt + " K"));
    }

    /** Each a material of its own, because the isotopes of one element have different half-lives. */
    private static List<Material> isotopes() {
        return List.of(
                isotope("Uranium", "U", 92, 238, 4.5e9),
                isotope("Uranium", "U", 92, 235, 704e6),
                isotope("Thorium", "Th", 90, 232, 14.0e9),
                isotope("Rubidium", "Rb", 37, 87, 48.8e9),
                isotope("Potassium", "K", 19, 40, 1.25e9),
                isotope("Samarium", "Sm", 62, 147, 106e9),
                isotope("Carbon", "C", 6, 14, 5730));
    }

    private static Material isotope(String element, String symbol, int number, int mass, double years) {
        String key = element.toLowerCase(Locale.ROOT);
        return Material.element(
                        "sciencecore:" + key + "-" + mass,
                        Text.key("sciencecore.material." + key + "_" + mass, element + "-" + mass),
                        symbol,
                        number)
                .withValue("sciencecore:half-life", MaterialValue.of(years, USGS));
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
                                MaterialValue.of(373.15, USGS).withConditions("1 atm"))
                        .withValue(
                                "sciencecore:heat-of-melting",
                                bureau(1.4363 * CALORIE * 1000 / 18.016, 1952, "0 \u00b0C, 1 atm"))
                        .withValue("sciencecore:specific-heat", MaterialValue.of(4184, USGS))
                        .withValue(
                                "sciencecore:heat-of-evaporation",
                                bureau(9.7171 * CALORIE * 1000 / 18.016, 1952, "100 \u00b0C, 1 atm")),
                Material.compound("sciencecore:steam", Text.key("sciencecore.material.steam", "Steam"))
                        .withValue(
                                "sciencecore:density",
                                MaterialValue.of(0.00059773, "National Bureau of Standards (1939)")
                                        .withConditions("saturated, 100 \u00b0C, 1 atm")),
                Material.mixture(
                                "sciencecore:sea-water",
                                Text.key("sciencecore.material.sea_water", "Sea Water"),
                                List.of())
                        .withValue(
                                "sciencecore:density",
                                MaterialValue.of(1.025, USGS).withConditions("about, temperature not stated")),
                Material.mixture(
                                "sciencecore:brine-25",
                                Text.key("sciencecore.material.brine_25", "Brine (25% Salt)"),
                                List.of(Part.of("sciencecore:water", 0.75), Part.of("sciencecore:halite", 0.25)))
                        .withValue(
                                "sciencecore:density",
                                MaterialValue.of(1.18509, USGS)
                                        .withConditions("25 \u00b0C, at its own vapor pressure")),
                // Its density depends on the bubbles in it, so this is the range of one flow.
                Material.mixture("sciencecore:lava", Text.key("sciencecore.material.lava", "Lava"), List.of())
                        .withValue(
                                "sciencecore:density",
                                MaterialValue.range(0.33, 2.6, USGS).withConditions("Mauna Loa, 1984"))
                        .withValue(
                                "sciencecore:melting-point",
                                MaterialValue.range(1253, 1478, USGS)
                                        .withConditions("Makaopuhi lava lake, 1965, upper end estimated")),
                // No values: tar differs from kind to kind.
                Material.mixture("sciencecore:tar", Text.key("sciencecore.material.tar", "Tar"), List.of()),
                Material.fantasy("sciencecore:void-tar", Text.key("sciencecore.material.void_tar", "Void Tar")),
                Material.fantasy("sciencecore:slime", Text.key("sciencecore.material.slime", "Slime")),
                Material.fantasy("sciencecore:red-slime", Text.key("sciencecore.material.red_slime", "Red Slime")),
                Material.fantasy("sciencecore:poison", Text.key("sciencecore.material.poison", "Poison")),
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
                                "tin-bronze",
                                "Tin Bronze (90% Copper, 10% Tin)",
                                Part.of("sciencecore:copper", 0.8965),
                                Part.of("sciencecore:tin", 0.0975),
                                Part.of("sciencecore:lead", 0.0015),
                                Part.of("sciencecore:antimony", 0.001),
                                Part.of("sciencecore:zinc"))
                        .withValue("sciencecore:density", bureau(8.65, 1943, "as cast, temperature not stated")),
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

    /** Each with its formula and the one density of its crystal. Which mineral an ore of Hytale is, Hytale does not say. */
    private static List<Material> minerals() {
        return List.of(
                mineral("hematite", "Hematite", 5.2749, "25 \u00b0C", atoms("iron", 2), atoms("oxygen", 3)),
                mineral("magnetite", "Magnetite", 5.2003, "22 \u00b0C", atoms("iron", 3), atoms("oxygen", 4)),
                mineral(
                        "chalcopyrite",
                        "Chalcopyrite",
                        4.0878,
                        "sample CuFeS1.90, room temperature",
                        atoms("copper", 1),
                        atoms("iron", 1),
                        atoms("sulfur", 2)),
                mineral("chalcocite", "Chalcocite", 5.7924, "room temperature", atoms("copper", 2), atoms("sulfur", 1)),
                mineral(
                        "bornite",
                        "Bornite",
                        5.091,
                        "natural sample, room temperature",
                        atoms("copper", 5),
                        atoms("iron", 1),
                        atoms("sulfur", 4)),
                mineral(
                        "malachite",
                        "Malachite",
                        4.030,
                        "25 \u00b0C",
                        atoms("copper", 2),
                        atoms("oxygen", 5),
                        atoms("hydrogen", 2),
                        atoms("carbon", 1)),
                mineral("acanthite", "Acanthite", 7.248, "25 \u00b0C", atoms("silver", 2), atoms("sulfur", 1)),
                mineral("linnaeite", "Linnaeite", 4.8772, "room temperature", atoms("cobalt", 3), atoms("sulfur", 4)),
                mineral(
                        "thorite",
                        "Thorite",
                        6.668,
                        "room temperature",
                        atoms("thorium", 1),
                        atoms("silicon", 1),
                        atoms("oxygen", 4)),
                mineral("corundum", "Corundum", 3.9869, "25 \u00b0C", atoms("aluminum", 2), atoms("oxygen", 3)),
                mineral(
                        "beryl",
                        "Beryl",
                        2.641,
                        "natural sample, 25 \u00b0C",
                        atoms("beryllium", 3),
                        atoms("aluminum", 2),
                        atoms("silicon", 6),
                        atoms("oxygen", 18)),
                mineral("halite", "Halite", 2.1634, "26 \u00b0C", atoms("sodium", 1), atoms("chlorine", 1)),
                mineral(
                        "calcite",
                        "Calcite",
                        2.7100,
                        "26 \u00b0C",
                        atoms("calcium", 1),
                        atoms("carbon", 1),
                        atoms("oxygen", 3)),
                mineral("diamond", "Diamond", 3.5155, "25 \u00b0C", atoms("carbon", 1)));
    }

    /** Some of the atoms of a formula: 2 iron and 3 oxygen in Fe2O3. */
    private record Atoms(String element, int count) {

        double weight() {
            return count * ATOMIC_WEIGHTS.get(element);
        }
    }

    private static Atoms atoms(String element, int count) {
        return new Atoms("sciencecore:" + element, count);
    }

    private static Material mineral(String key, String name, double density, String conditions, Atoms... formula) {
        double weight = Stream.of(formula).mapToDouble(Atoms::weight).sum();
        List<Part> madeOf = Stream.of(formula)
                .map(atoms -> Part.of(atoms.element(), atoms.weight() / weight))
                .toList();
        return new Material(
                        "sciencecore:" + key,
                        Text.key("sciencecore.material." + key, name),
                        Material.Type.COMPOUND,
                        Optional.empty(),
                        madeOf,
                        Map.of())
                .withValue(
                        "sciencecore:density",
                        MaterialValue.of(density, USGS)
                                .withBasis(Basis.PREDICTED)
                                .withConditions("calculated from X-ray data for the pure crystal, " + conditions));
    }

    /**
     * The higher heating value, for a volume or a mass, from EIA. NIOSH has more for three of them, and the Department of
     * Energy for biodiesel. The rest is unknown.
     */
    private static List<Material> fuels() {
        return List.of(
                // NIOSH has one boiling point for it, but a mixture boils over a range.
                perVolume(fuel("gasoline", "Gasoline"), 5.222, BARREL_LITRES, "without ethanol")
                        .withValue(
                                "sciencecore:density",
                                MaterialValue.range(0.72, 0.76, NIOSH).withConditions("60 \u00b0F (15.6 \u00b0C)")),
                perVolume(fuel("diesel", "Diesel"), 5.770, BARREL_LITRES, "15 ppm sulfur or less"),
                perVolume(fuel("kerosene", "Kerosene"), 5.670, BARREL_LITRES, "average")
                        .withValue("sciencecore:density", guide(0.81, "20 \u00b0C"))
                        .withValue("sciencecore:melting-point", MaterialValue.of(227.6, NIOSH))
                        .withValue(
                                "sciencecore:boiling-point",
                                MaterialValue.range(448.2, 598.2, NIOSH).withConditions("1 atm")),
                perVolume(fuel("heavy-fuel-oil", "Heavy Fuel Oil"), 6.287, BARREL_LITRES, "average"),
                perVolume(fuel("crude-oil", "Crude Oil"), 5.800, BARREL_LITRES, "average, 1950"),
                perVolume(chemical("ethanol", "Ethanol", 159.3), 3.539, BARREL_LITRES, "undenatured")
                        .withValue("sciencecore:density", guide(0.79, "20 \u00b0C"))
                        .withValue("sciencecore:boiling-point", guide(351.5, "1 atm")),
                perVolume(fuel("biodiesel", "Biodiesel"), 5.359, BARREL_LITRES, "average")
                        .withValue(
                                "sciencecore:density",
                                MaterialValue.of(0.87, AFDC).withConditions("pure (B100), 15.5 \u00b0C"))
                        .withValue(
                                "sciencecore:boiling-point",
                                MaterialValue.range(603, 630, AFDC).withConditions("pure (B100), pressure not stated")),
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

    /** Liquids, and ammonia, which is a gas at room temperature. */
    private static List<Material> chemicals() {
        return List.of(
                chemical("methanol", "Methanol", 175.4)
                        .withValue("sciencecore:density", guide(0.79, "20 \u00b0C"))
                        .withValue("sciencecore:boiling-point", guide(337.0, "1 atm")),
                chemical("acetone", "Acetone", 177.6)
                        .withValue("sciencecore:density", guide(0.79, "20 \u00b0C"))
                        .withValue("sciencecore:boiling-point", guide(329.3, "1 atm")),
                // No boiling point: it falls apart first.
                chemical("glycerol", "Glycerol", 290.9).withValue("sciencecore:density", guide(1.26, "20 \u00b0C")),
                chemical("sulfuric-acid", "Sulfuric Acid", 283.7)
                        .withValue("sciencecore:density", guide(1.84, "20 \u00b0C, 96 to 98% acid"))
                        .withValue("sciencecore:boiling-point", guide(563.2, "1 atm, strength of the acid not stated")),
                chemical("nitric-acid", "Nitric Acid", 230.9)
                        .withValue("sciencecore:density", guide(1.50, "25 \u00b0C"))
                        .withValue("sciencecore:boiling-point", guide(355.9, "1 atm, strength of the acid not stated")),
                chemical("hydrogen-peroxide", "Hydrogen Peroxide", 262.0)
                        .withValue("sciencecore:density", guide(1.39, "20 \u00b0C"))
                        .withValue("sciencecore:boiling-point", guide(414.3, "1 atm")),
                // No density: NIOSH only compares the gas with air.
                chemical("ammonia", "Ammonia", 195.4)
                        .withValue("sciencecore:boiling-point", guide(239.8, "1 atm, a gas at room temperature")));
    }

    private static Material chemical(String key, String name, double meltingPoint) {
        return Material.compound("sciencecore:" + key, Text.key("sciencecore.material." + key.replace('-', '_'), name))
                .withValue("sciencecore:melting-point", MaterialValue.of(meltingPoint, NIOSH));
    }

    private static MaterialValue guide(double value, String conditions) {
        return MaterialValue.of(value, NIOSH).withConditions(conditions);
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
