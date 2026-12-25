package net.ofatech.sciencecore.infrastructure.platforms.hytale.materials;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.ofatech.sciencecore.domain.model.material.MaterialForm;

/** Hytale 0.8.3's names for its bars, ores and liquids. Uses no Hytale class, so tests can read it. */
public final class HytaleMaterialIds {

    private static final List<String> WITH_ORE = List.of(
            "Adamantite", "Cobalt", "Copper", "Gold", "Iron", "Mithril", "Onyxium", "Prisma", "Silver", "Thorium");

    private HytaleMaterialIds() {}

    public static Map<String, MaterialForm> items() {
        Map<String, MaterialForm> items = new TreeMap<>();
        for (String metal : WITH_ORE) {
            items.put("Ore_" + metal, form(metal, "ore"));
            items.put("Ingredient_Bar_" + metal, form(metal, "bar"));
        }
        items.put("Ingredient_Bar_Bronze", form("Bronze", "bar"));
        return items;
    }

    public static Map<String, String> liquids() {
        Map<String, String> liquids = new TreeMap<>();
        for (String water : List.of("Water", "Water_Source", "Water_Finite", "Water_NoRegen", "Water_Source_NoRegen")) {
            liquids.put(water, "sciencecore:water");
        }
        Map.of(
                        "Lava", "lava",
                        "Tar", "tar",
                        "Tar_Void", "void-tar",
                        "Slime", "slime",
                        "Slime_Red", "red-slime",
                        "Poison", "poison")
                .forEach((liquid, material) -> {
                    liquids.put(liquid, "sciencecore:" + material);
                    liquids.put(liquid + "_Source", "sciencecore:" + material);
                });
        return liquids;
    }

    private static MaterialForm form(String metal, String form) {
        return new MaterialForm("sciencecore:" + metal.toLowerCase(Locale.ROOT), form);
    }
}
