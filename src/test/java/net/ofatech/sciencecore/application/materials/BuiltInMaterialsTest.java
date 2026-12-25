package net.ofatech.sciencecore.application.materials;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.MaterialValue;
import org.junit.jupiter.api.Test;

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

    private static Map<String, MaterialValue> values(String name) {
        return BuiltInMaterials.materials().stream()
                .filter(material -> material.id().equals("sciencecore:" + name))
                .map(Material::values)
                .findFirst()
                .orElseThrow();
    }
}
