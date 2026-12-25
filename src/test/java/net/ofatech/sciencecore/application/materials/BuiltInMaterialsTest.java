package net.ofatech.sciencecore.application.materials;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.Map;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.MaterialValue;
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
                                MaterialValue.of(373.15, USGS).withConditions("1 atm")));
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

    /** 330 to 2,600 kg/m3: USGS Professional Paper 1350, chapter 58, page 1570. */
    @Test
    void lavaHasOnlyTheDensityRangeOfTheFlowItWasSeenIn() {
        assertThat(values("lava"))
                .containsOnly(Map.entry(
                        "sciencecore:density",
                        MaterialValue.range(0.33, 2.6, USGS).withConditions("Mauna Loa, 1984")));
    }

    @Test
    void bronzeStaysUnknownBecauseItDependsOnTheAlloy() {
        assertThat(values("bronze")).isEmpty();
    }

    /**
     * National Bureau of Standards. Brass: Scientific Paper 410, table 31, samples S315 and S320. Carbon steel: Scientific
     * Paper 562, table 2. Leaded bronze: Research Paper 665, page 395, sample 1476 A.
     */
    @ParameterizedTest
    @CsvSource({
        "brass-90, 8.804, 'cold-rolled, 15 \u00b0C', 1921",
        "brass-70, 8.528, 'cold-rolled, 15 \u00b0C', 1921",
        "carbon-steel-0-28, 7.850, 'hot-rolled, 20 \u00b0C', 1927",
        "carbon-steel-0-60, 7.838, 'hot-rolled, 20 \u00b0C', 1927",
        "leaded-bronze, 9.028, as cast, 1934"
    })
    void anAlloyHasOnlyTheDensityMeasuredOnIt(String alloy, double density, String conditions, int year) {
        assertThat(values(alloy))
                .containsOnly(Map.entry(
                        "sciencecore:density",
                        MaterialValue.of(density, "National Bureau of Standards (" + year + ")")
                                .withConditions(conditions)));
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
        assertThat(values(fuel)).containsOnlyKeys("sciencecore:higher-heating-value-" + per);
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

    private static Map<String, MaterialValue> values(String name) {
        return BuiltInMaterials.materials().stream()
                .filter(material -> material.id().equals("sciencecore:" + name))
                .map(Material::values)
                .findFirst()
                .orElseThrow();
    }
}
