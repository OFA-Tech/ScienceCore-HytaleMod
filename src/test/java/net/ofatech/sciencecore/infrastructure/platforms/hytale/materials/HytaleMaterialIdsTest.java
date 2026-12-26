package net.ofatech.sciencecore.infrastructure.platforms.hytale.materials;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Compares our list with the ids in Hytale 0.8.3's own files, saved in hytale-0.8.3-ids.txt. */
class HytaleMaterialIdsTest {

    @Test
    void everyBarAndEveryPlainOreIsOnTheListAndNothingElse() throws IOException {
        List<String> expected = ids("item ").stream()
                .filter(id -> id.startsWith("Ingredient_Bar_") || id.matches("Ore_[A-Za-z]+"))
                .toList();

        assertThat(expected).hasSize(21);
        assertThat(HytaleMaterialIds.items().keySet()).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    void everyLiquidIsOnTheListAndFireIsNot() throws IOException {
        List<String> expected =
                ids("fluid ").stream().filter(id -> !id.contains("Fire")).toList();

        assertThat(expected).hasSize(17);
        assertThat(HytaleMaterialIds.liquids().keySet()).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    void everyThoriumItemIsAnOreABarOrGear() throws IOException {
        List<String> expected =
                ids("item ").stream().filter(id -> id.contains("Thorium")).toList();
        List<String> ours = new ArrayList<>(HytaleMaterialIds.otherOres().keySet());
        ours.addAll(HytaleMaterialIds.gear().keySet());
        ours.add("Ore_Thorium");
        ours.add("Ingredient_Bar_Thorium");

        assertThat(ours).containsExactlyInAnyOrderElementsOf(expected);
    }

    private static List<String> ids(String kind) throws IOException {
        try (InputStream file = HytaleMaterialIdsTest.class.getResourceAsStream("hytale-0.8.3-ids.txt")) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8)
                    .lines()
                    .filter(line -> line.startsWith(kind))
                    .map(line -> line.substring(kind.length()).strip())
                    .toList();
        }
    }
}
