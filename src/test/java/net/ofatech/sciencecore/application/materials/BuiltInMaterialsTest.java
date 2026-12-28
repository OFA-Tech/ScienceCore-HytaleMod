package net.ofatech.sciencecore.application.materials;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.MaterialForm;
import net.ofatech.sciencecore.domain.model.material.MaterialValue;
import net.ofatech.sciencecore.domain.model.material.MaterialValue.Basis;
import net.ofatech.sciencecore.domain.model.material.ValueKind;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.materials.HytaleMaterialIds;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BuiltInMaterialsTest {

    private static final String USGS = "U.S. Geological Survey";

    /** Density: USGS Water Science School, "Water Density". 0 and 100 degrees Celsius: USGS GIP 219. */
    @Test
    void waterHasTheValuesOfTheGeologicalSurvey() {
        assertThat(values("water"))
                .containsOnly(
                        Map.entry(
                                "sciencecore:density", MaterialValue.of(1, USGS).withConditions("4 \u00b0C")),
                        Map.entry(
                                "sciencecore:melting-point",
                                MaterialValue.of(273.15, USGS).withConditions("1 atm")),
                        Map.entry(
                                "sciencecore:boiling-point",
                                MaterialValue.of(373.15, USGS).withConditions("1 atm")),
                        Map.entry(
                                "sciencecore:heat-of-melting",
                                MaterialValue.of(1.4363 * 4.1840 * 1000 / 18.016, "National Bureau of Standards (1952)")
                                        .withConditions("0 °C, 1 atm")),
                        Map.entry("sciencecore:specific-heat", MaterialValue.of(4184, USGS)),
                        Map.entry(
                                "sciencecore:heat-of-evaporation",
                                MaterialValue.of(9.7171 * 4.1840 * 1000 / 18.016, "National Bureau of Standards (1952)")
                                        .withConditions("100 °C, 1 atm")));
    }

    /**
     * 1 g fills 1,673.0 cm3 at 100 degrees Celsius and 1.03323 kg/cm2, which is 1 atm: National Bureau of Standards,
     * Research Paper 1229 (1939), table 2.
     */
    @Test
    void steamHasOnlyADensityAndItNamesTemperatureAndPressure() {
        assertThat(values("steam")).containsOnlyKeys("sciencecore:density");
        MaterialValue density = values("steam").get("sciencecore:density");
        assertThat(1 / density.low()).isCloseTo(1673.0, within(0.05));
        assertThat(density.high()).isEqualTo(density.low());
        assertThat(density.conditions()).isEqualTo("saturated, 100 \u00b0C, 1 atm");
        assertThat(density.source()).isEqualTo("National Bureau of Standards (1939)");
    }

    /**
     * Density, 330 to 2,600 kg/m3: USGS Professional Paper 1350, chapter 58, page 1570. Melting, 980 to 1,205 degrees
     * Celsius, give or take 10: USGS Professional Paper 1004, table 15, page 35.
     */
    @Test
    void lavaHasTheRangesOfTheTwoHawaiianLavasTheyWereSeenIn() {
        assertThat(values("lava"))
                .containsOnly(
                        Map.entry(
                                "sciencecore:density",
                                MaterialValue.range(0.33, 2.6, USGS).withConditions("Mauna Loa, 1984")),
                        Map.entry(
                                "sciencecore:melting-point",
                                MaterialValue.range(1253, 1478, USGS)
                                        .withConditions("Makaopuhi lava lake, 1965, upper end estimated")));
    }

    /** About 1.025 g/cm3: USGS Circular 1262, chapter 1, box B. */
    @Test
    void seaWaterHasOnlyADensity() {
        assertThat(material("sea-water").type()).isEqualTo(Material.Type.MIXTURE);
        assertThat(values("sea-water"))
                .containsOnly(Map.entry(
                        "sciencecore:density",
                        MaterialValue.of(1.025, USGS).withConditions("about, temperature not stated")));
    }

    /** 25 weight percent NaCl at 25 degrees Celsius: USGS Bulletin 1421-C, table 2, page C9. */
    @Test
    void brineHasTheDensityOfItsShareOfSalt() {
        assertThat(material("brine-25").madeOf())
                .containsExactly(
                        Material.Part.of("sciencecore:water", 0.75), Material.Part.of("sciencecore:halite", 0.25));
        assertThat(values("brine-25"))
                .containsOnly(Map.entry(
                        "sciencecore:density",
                        MaterialValue.of(1.18509, USGS).withConditions("25 \u00b0C, at its own vapor pressure")));
    }

    /** Tar differs from kind to kind, and Hytale does not say which it is. The others exist only in the game. */
    @ParameterizedTest
    @CsvSource({"slime, FANTASY", "red-slime, FANTASY", "poison, FANTASY", "void-tar, FANTASY", "tar, MIXTURE"})
    void theOtherLiquidsOfHytaleHaveNoValues(String liquid, Material.Type type) {
        assertThat(material(liquid).type()).isEqualTo(type);
        assertThat(values(liquid)).isEmpty();
    }

    @Test
    void bronzeStaysUnknownBecauseItDependsOnTheAlloy() {
        assertThat(values("bronze")).isEmpty();
    }

    /**
     * National Bureau of Standards. Brass: Scientific Paper 410, table 31, samples S315 and S320. Carbon steel: Scientific
     * Paper 562, table 2. Leaded bronze: Research Paper 665, page 395, sample 1476 A.
     * Tin bronze: Circular 447, table 12, number 892, page 95.
     */
    @ParameterizedTest
    @CsvSource({
        "brass-90, 8.804, 'cold-rolled, 15 \u00b0C', 1921",
        "brass-70, 8.528, 'cold-rolled, 15 \u00b0C', 1921",
        "carbon-steel-0-28, 7.850, 'hot-rolled, 20 \u00b0C', 1927",
        "carbon-steel-0-60, 7.838, 'hot-rolled, 20 \u00b0C', 1927",
        "leaded-bronze, 9.028, as cast, 1934",
        "tin-bronze, 8.65, 'as cast, temperature not stated', 1943"
    })
    void anAlloyHasOnlyTheDensityMeasuredOnIt(String alloy, double density, String conditions, int year) {
        assertThat(values(alloy))
                .containsOnly(Map.entry(
                        "sciencecore:density",
                        MaterialValue.of(density, "National Bureau of Standards (" + year + ")")
                                .withConditions(conditions)));
    }

    /** Copper 89.65, tin 9.75, lead 0.15, antimony 0.10, and zinc is the rest. */
    @Test
    void tinBronzeIsAnAlloyOfItsOwnBesideTheBronzeOfHytale() {
        assertThat(material("tin-bronze").madeOf())
                .containsExactly(
                        Material.Part.of("sciencecore:copper", 0.8965),
                        Material.Part.of("sciencecore:tin", 0.0975),
                        Material.Part.of("sciencecore:lead", 0.0015),
                        Material.Part.of("sciencecore:antimony", 0.001),
                        Material.Part.of("sciencecore:zinc"));
        assertThat(HytaleMaterialIds.items().values())
                .extracting(MaterialForm::materialId)
                .contains("sciencecore:bronze")
                .doesNotContain("sciencecore:tin-bronze");
    }

    /** 1,943 K, where it starts to melt: Cezairliyan, McClure and Taylor, National Bureau of Standards, 1977, page 253. */
    @Test
    void ti6al4vHasOnlyTheMeltingPointMeasuredOnIt() {
        assertThat(values("ti-6al-4v"))
                .containsOnly(Map.entry(
                        "sciencecore:melting-point",
                        MaterialValue.of(1943, "National Bureau of Standards (1977)")
                                .withConditions("starts to melt, 1 atm argon")));
    }

    /**
     * U.S. Geological Survey Bulletin 1248 (1967), pages 42 to 65: density, temperature and whether the sample was a
     * natural one. "Room" is 25 degrees Celsius, give or take 5 (page 2).
     */
    @ParameterizedTest
    @CsvSource({
        "hematite, 5.2749, '25 \u00b0C'",
        "magnetite, 5.2003, '22 \u00b0C'",
        "chalcopyrite, 4.0878, 'sample CuFeS1.90, room temperature'",
        "chalcocite, 5.7924, room temperature",
        "bornite, 5.091, 'natural sample, room temperature'",
        "malachite, 4.030, '25 \u00b0C'",
        "acanthite, 7.248, '25 \u00b0C'",
        "linnaeite, 4.8772, room temperature",
        "thorite, 6.668, room temperature",
        "corundum, 3.9869, '25 \u00b0C'",
        "beryl, 2.641, 'natural sample, 25 \u00b0C'",
        "halite, 2.1634, '26 \u00b0C'",
        "calcite, 2.7100, '26 \u00b0C'",
        "diamond, 3.5155, '25 \u00b0C'"
    })
    void aMineralHasOnlyADensityAndSaysItIsCalculated(String mineral, double density, String conditions) {
        assertThat(values(mineral))
                .containsOnly(Map.entry(
                        "sciencecore:density",
                        MaterialValue.of(density, USGS)
                                .withBasis(Basis.PREDICTED)
                                .withConditions("calculated from X-ray data for the pure crystal, " + conditions)));
    }

    /**
     * The formula weights are those of Bulletin 1248, but for chalcopyrite, where it has that of the sample: 183.511 is
     * CuFeS2 added up by hand. A share of that weight, divided by the weight of one atom, is the number of atoms.
     */
    @ParameterizedTest
    @CsvSource({
        "hematite, 159.692, iron 2 oxygen 3",
        "magnetite, 231.539, iron 3 oxygen 4",
        "chalcopyrite, 183.511, copper 1 iron 1 sulfur 2",
        "chalcocite, 159.144, copper 2 sulfur 1",
        "bornite, 501.803, copper 5 iron 1 sulfur 4",
        "malachite, 221.104, copper 2 oxygen 5 hydrogen 2 carbon 1",
        "acanthite, 247.804, silver 2 sulfur 1",
        "linnaeite, 305.056, cobalt 3 sulfur 4",
        "thorite, 324.122, thorium 1 silicon 1 oxygen 4",
        "corundum, 101.961, aluminum 2 oxygen 3",
        "beryl, 537.505, beryllium 3 aluminum 2 silicon 6 oxygen 18",
        "halite, 58.443, sodium 1 chlorine 1",
        "calcite, 100.089, calcium 1 carbon 1 oxygen 3",
        "diamond, 12.011, carbon 1"
    })
    void aMineralIsMadeOfTheAtomsInItsFormula(String mineral, double formulaWeight, String formula) {
        String[] words = formula.split(" ");
        Map<String, Double> atoms = new LinkedHashMap<>();
        for (int i = 0; i < words.length; i += 2) {
            atoms.put("sciencecore:" + words[i], Double.valueOf(words[i + 1]));
        }
        Material material = material(mineral);

        assertThat(material.type()).isEqualTo(Material.Type.COMPOUND);
        assertThat(material.madeOf()).extracting(Material.Part::materialId).containsExactlyElementsOf(atoms.keySet());
        assertThat(material.madeOf()).allSatisfy(part -> {
            double atomWeight = values(part.materialId().replace("sciencecore:", ""))
                    .get("sciencecore:atomic-weight")
                    .low();
            assertThat(part.share().orElseThrow() * formulaWeight / atomWeight)
                    .as(part.materialId())
                    .isCloseTo(atoms.get(part.materialId()), within(0.005));
        });
        assertThat(material.madeOf().stream()
                        .mapToDouble(part -> part.share().orElseThrow())
                        .sum())
                .isCloseTo(1, within(1e-9));
    }

    /** U.S. Geological Survey, "Radiometric Time Scale": "Currently Accepted Half-Life Values", and carbon-14 in the text. */
    @ParameterizedTest
    @CsvSource({
        "uranium-238, U, 92, 4.5e9",
        "uranium-235, U, 92, 704e6",
        "thorium-232, Th, 90, 14.0e9",
        "rubidium-87, Rb, 37, 48.8e9",
        "potassium-40, K, 19, 1.25e9",
        "samarium-147, Sm, 62, 106e9",
        "carbon-14, C, 6, 5730"
    })
    void anIsotopeHasItsElementAndOnlyAHalfLife(String isotope, String symbol, int number, double years) {
        assertThat(material(isotope).type()).isEqualTo(Material.Type.ELEMENT);
        assertThat(material(isotope).element()).contains(new Material.Element(symbol, number));
        assertThat(values(isotope)).containsOnly(Map.entry("sciencecore:half-life", MaterialValue.of(years, USGS)));
    }

    @Test
    void onlyTheSevenIsotopesHaveAHalfLife() {
        assertThat(BuiltInMaterials.materials())
                .filteredOn(material -> material.values().containsKey("sciencecore:half-life"))
                .hasSize(7);
    }

    /** Hytale does not say which mineral its ores are, so we do not either. */
    @Test
    void noItemOfHytaleIsLinkedToAMineral() {
        List<String> minerals = Arrays.asList(
                "hematite",
                "magnetite",
                "chalcopyrite",
                "chalcocite",
                "bornite",
                "malachite",
                "acanthite",
                "linnaeite",
                "thorite",
                "corundum",
                "beryl",
                "halite",
                "calcite",
                "diamond");
        assertThat(HytaleMaterialIds.items().values())
                .extracting(MaterialForm::materialId)
                .doesNotContainAnyElementsOf(
                        minerals.stream().map(name -> "sciencecore:" + name).toList());
    }

    /**
     * EIA, Monthly Energy Review, September 2026, Appendix A and glossary: million Btu per barrel or short ton, and Btu
     * per cubic foot. Changed by hand with 1,055.05585262 J in a Btu, 158.987294928 L in a barrel, 28.316846592 L in a
     * cubic foot and 907.18474 kg in a short ton.
     */
    @ParameterizedTest
    @CsvSource({
        "gasoline, volume, 34.6537, 34.6537",
        "diesel, volume, 38.2903, 38.2903",
        "kerosene, volume, 37.6267, 37.6267",
        "heavy-fuel-oil, volume, 41.7212, 41.7212",
        "crude-oil, volume, 38.4894, 38.4894",
        "ethanol, volume, 23.4852, 23.4852",
        "biodiesel, volume, 35.5629, 35.5629",
        "natural-gas, volume, 0.0386003, 0.0386003",
        "anthracite, mass, 29.075, 29.075",
        "bituminous-coal, mass, 27.912, 27.912",
        "subbituminous-coal, mass, 19.771, 20.934",
        "lignite, mass, 15.119, 15.119",
        "coke, mass, 28.8424, 28.8424"
    })
    void aFuelHasOnlyTheHigherHeatingValueItsSourceGives(String fuel, String per, double low, double high) {
        assertThat(values(fuel).keySet())
                .filteredOn(kind -> kind.contains("heating-value"))
                .containsExactly("sciencecore:higher-heating-value-" + per);
        MaterialValue value = values(fuel).get("sciencecore:higher-heating-value-" + per);
        assertThat(value.low()).isCloseTo(low, within(low * 1e-5));
        assertThat(value.high()).isCloseTo(high, within(high * 1e-5));
        assertThat(value.source()).isEqualTo("U.S. Energy Information Administration (Sep 2026)");
        assertThat(value.conditions()).isNotBlank();
    }

    /** EIA gives diesel and gasoline per gallon too: 137,380 and 124,340 Btu, with 3.785411784 L in a gallon. */
    @Test
    void theValuesPerBarrelAgreeWithThosePerGallon() {
        String kind = "sciencecore:higher-heating-value-volume";
        double perGallon = 1055.05585262e-6 / 3.785411784;
        assertThat(values("diesel").get(kind).low()).isCloseTo(137_380 * perGallon, within(0.005));
        assertThat(values("gasoline").get(kind).low()).isCloseTo(124_340 * perGallon, within(0.005));
    }

    /**
     * NIOSH Pocket Guide to Chemical Hazards, one page for each. Its degrees Fahrenheit were changed to kelvins by hand. An
     * empty cell is a value we do not know.
     */
    @ParameterizedTest
    @CsvSource({
        "ethanol, 0.79, 0.79, 20 \u00b0C, 159.3, 351.5, 351.5, 1 atm",
        "gasoline, 0.72, 0.76, 60 \u00b0F (15.6 \u00b0C), , , ,",
        "kerosene, 0.81, 0.81, 20 \u00b0C, 227.6, 448.2, 598.2, 1 atm",
        "methanol, 0.79, 0.79, 20 \u00b0C, 175.4, 337.0, 337.0, 1 atm",
        "acetone, 0.79, 0.79, 20 \u00b0C, 177.6, 329.3, 329.3, 1 atm",
        "glycerol, 1.26, 1.26, 20 \u00b0C, 290.9, , ,",
        "sulfuric-acid, 1.84, 1.84, '20 \u00b0C, 96 to 98% acid', 283.7, 563.2, 563.2, '1 atm, strength of the acid not stated'",
        "nitric-acid, 1.50, 1.50, 25 \u00b0C, 230.9, 355.9, 355.9, '1 atm, strength of the acid not stated'",
        "hydrogen-peroxide, 1.39, 1.39, 20 \u00b0C, 262.0, 414.3, 414.3, 1 atm",
        "ammonia, , , , 195.4, 239.8, 239.8, '1 atm, a gas at room temperature'"
    })
    void aChemicalHasTheValuesOfThePocketGuideAndNoOthers(
            String name,
            Double densityLow,
            Double densityHigh,
            String densityConditions,
            Double melting,
            Double boilingLow,
            Double boilingHigh,
            String boilingConditions) {
        String guide = "NIOSH Pocket Guide (CDC)";
        Map<String, MaterialValue> expected = new LinkedHashMap<>();
        if (densityLow != null) {
            expected.put(
                    "sciencecore:density",
                    MaterialValue.range(densityLow, densityHigh, guide).withConditions(densityConditions));
        }
        if (melting != null) {
            expected.put("sciencecore:melting-point", MaterialValue.of(melting, guide));
        }
        if (boilingLow != null) {
            expected.put(
                    "sciencecore:boiling-point",
                    MaterialValue.range(boilingLow, boilingHigh, guide).withConditions(boilingConditions));
        }
        Map<String, MaterialValue> actual = new LinkedHashMap<>(values(name));
        actual.keySet().removeIf(kind -> kind.contains("heating-value"));

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void crudeOilAndDieselHaveNothingButTheirHeatingValue() {
        for (String fuel : List.of("crude-oil", "diesel")) {
            assertThat(values(fuel)).as(fuel).containsOnlyKeys("sciencecore:higher-heating-value-volume");
        }
    }

    /**
     * U.S. Department of Energy, "Biodiesel Fuel Basics", for B100: 7.3 lb/gal at 15.5 degrees Celsius, and 330 to 357
     * degrees Celsius. A pound is 0.45359237 kg and a gallon 3.785411784 L.
     */
    @Test
    void biodieselHasTheDensityAndBoilingRangeOfTheDepartmentOfEnergy() {
        String energy = "U.S. Department of Energy (AFDC)";
        assertThat(values("biodiesel"))
                .containsOnlyKeys(
                        "sciencecore:higher-heating-value-volume", "sciencecore:density", "sciencecore:boiling-point")
                .containsEntry(
                        "sciencecore:density",
                        MaterialValue.of(0.87, energy).withConditions("pure (B100), 15.5 \u00b0C"))
                .containsEntry(
                        "sciencecore:boiling-point",
                        MaterialValue.range(603, 630, energy).withConditions("pure (B100), pressure not stated"));
        assertThat(values("biodiesel").get("sciencecore:density").low())
                .isCloseTo(7.3 * 0.45359237 / 3.785411784, within(0.005));
    }

    /** Worked out by hand from the numbers in NOTICE: J/(kg K), then kJ/kg twice. */
    @ParameterizedTest
    @CsvSource({
        "silver, 235.5, 245.1, 110.7, 1234.9",
        "aluminum, 897.3, 666.3, 396.9, 933.5",
        "gold, 127.8, 147.9, 63.7, 1336.15",
        "cobalt, 421.0, 915.0, 274.7, 1768",
        "copper, 384.4, 466.2, 206.8, 1357.8",
        "nickel, 442.8, 807.0, 292.4, 1728",
        "lead, 128.6, 41.2, 23.2, 600.6",
        "tin, 228.4, 50.5, 60.6, 505.1",
        "zinc, 388.3, 165.5, 111.9, 692.7"
    })
    void nineMetalsHaveTheirHeatValues(
            String metal, double specificHeat, double toMelting, double toMelt, String kelvins) {
        heat(metal, "specific-heat", specificHeat, USGS, "25 \u00b0C");
        heat(metal, "heat-to-melting-point", toMelting, USGS, "from 25 \u00b0C to " + kelvins + " K");
        heat(metal, "heat-of-melting", toMelt, USGS, "at " + kelvins + " K");
    }

    /** The newer bulletin stops before they melt, so each value says which bulletin it is from and what was not used. */
    @ParameterizedTest
    @CsvSource({"iron, 449.1, 1050.4, 1809, 247.3, 1809, 272.0", "titanium, 527.4, 1166.8, 1943, 295.5, 1939, 322.5"})
    void ironAndTitaniumTakeTheirHeatFromTwoBulletins(
            String metal,
            double specificHeat,
            double toMelting,
            String warmedTo,
            double toMelt,
            String meltedAt,
            String notUsed) {
        String both =
                "U.S. Geological Survey: heat to reach the melting point from Bulletin 1259 (1968), heat to melt from"
                        + " Bulletin 2131 (1995). Bulletin 1259 has " + notUsed + " kJ/kg to melt, not used";
        heat(metal, "specific-heat", specificHeat, USGS, "25 \u00b0C");
        heat(metal, "heat-to-melting-point", toMelting, both, "from 25 \u00b0C to " + warmedTo + " K");
        heat(metal, "heat-of-melting", toMelt, both, "at " + meltedAt + " K");
    }

    private static void heat(String metal, String kind, double expected, String source, String conditions) {
        MaterialValue value = values(metal).get("sciencecore:" + kind);
        assertThat(value).as(metal + " " + kind).isNotNull();
        assertThat(value.low()).as(metal + " " + kind).isCloseTo(expected, within(0.06));
        assertThat(value.high()).isEqualTo(value.low());
        assertThat(value.source()).isEqualTo(source);
        assertThat(value.conditions()).isEqualTo(conditions);
    }

    @Test
    void waterHasTheHeatsOfMeltingAndEvaporationOfTheNationalBureauOfStandards() {
        MaterialValue melt = values("water").get("sciencecore:heat-of-melting");
        assertThat(melt).isNotNull();
        assertThat(melt.low()).isCloseTo(333.56, within(0.01));
        assertThat(melt.source()).isEqualTo("National Bureau of Standards (1952)");
        assertThat(melt.conditions()).isEqualTo("0 °C, 1 atm");
        // Research Paper 1229 (1939), table 1, has 2256.30 international joules a gram, 1.00019 J each.
        MaterialValue steam = values("water").get("sciencecore:heat-of-evaporation");
        assertThat(steam).isNotNull();
        assertThat(steam.low()).isCloseTo(2256.30 * 1.00019, within(0.1));
        assertThat(steam.source()).isEqualTo("National Bureau of Standards (1952)");
        assertThat(steam.conditions()).isEqualTo("100 °C, 1 atm");
        assertThat(values("water")).doesNotContainKey("sciencecore:heat-to-melting-point");
    }

    /** Values nobody has shipped read as empty, never 0: nothing was invented for them. */
    @ParameterizedTest
    @CsvSource({
        "thorium",
        "bronze",
        "brass-90",
        "brass-70",
        "carbon-steel-0-28",
        "carbon-steel-0-60",
        "leaded-bronze",
        "tin-bronze",
        "ti-6al-4v",
        "lava",
        "sea-water",
        "brine-25",
        "biodiesel",
        "mithril",
        "adamantite",
        "onyxium",
        "prisma"
    })
    void theseMaterialsHaveNoneOfTheThreeHeatKinds(String material) {
        assertThat(values(material))
                .doesNotContainKeys(
                        "sciencecore:specific-heat",
                        "sciencecore:heat-to-melting-point",
                        "sciencecore:heat-of-melting");
    }

    @Test
    void noShippedHeatValueIsZeroOrBelow() {
        List<String> kinds = List.of(
                "sciencecore:specific-heat", "sciencecore:heat-to-melting-point", "sciencecore:heat-of-melting");
        for (Material material : BuiltInMaterials.materials()) {
            for (String kind : kinds) {
                MaterialValue value = material.values().get(kind);
                if (value != null) {
                    assertThat(value.low()).as(material.id() + " " + kind).isPositive();
                }
            }
        }
    }

    @Test
    void theHeatKindsExistWithTheirUnits() {
        Map<String, ValueKind> byId =
                BuiltInMaterials.kinds().stream().collect(Collectors.toMap(ValueKind::id, kind -> kind));
        assertThat(byId)
                .containsOnlyKeys(
                        "sciencecore:atomic-weight",
                        "sciencecore:density",
                        "sciencecore:melting-point",
                        "sciencecore:boiling-point",
                        "sciencecore:specific-heat",
                        "sciencecore:heat-to-melting-point",
                        "sciencecore:heat-of-melting",
                        "sciencecore:heat-of-evaporation",
                        "sciencecore:higher-heating-value-mass",
                        "sciencecore:higher-heating-value-volume",
                        "sciencecore:half-life");
        assertThat(byId.get("sciencecore:specific-heat").unit()).isEqualTo("J/(kg·K)");
        assertThat(byId.get("sciencecore:heat-to-melting-point").unit()).isEqualTo("kJ/kg");
        assertThat(byId.get("sciencecore:heat-of-melting").unit()).isEqualTo("kJ/kg");
        assertThat(byId.get("sciencecore:heat-of-evaporation")).isNotNull();
        assertThat(byId.get("sciencecore:heat-of-evaporation").unit()).isEqualTo("kJ/kg");
    }

    private static Map<String, MaterialValue> values(String name) {
        return material(name).values();
    }

    private static Material material(String name) {
        return BuiltInMaterials.materials().stream()
                .filter(material -> material.id().equals("sciencecore:" + name))
                .findFirst()
                .orElseThrow();
    }
}
