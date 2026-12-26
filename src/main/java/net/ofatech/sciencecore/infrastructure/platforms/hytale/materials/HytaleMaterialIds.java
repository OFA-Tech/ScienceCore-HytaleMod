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

    private static final List<String> THORIUM_GEAR = List.of(
            "Armor_Thorium_Chest",
            "Armor_Thorium_Hands",
            "Armor_Thorium_Head",
            "Armor_Thorium_Legs",
            "Tool_Hatchet_Thorium",
            "Tool_Hoe_Thorium",
            "Tool_Pickaxe_Thorium",
            "Tool_Shovel_Thorium",
            "Weapon_Axe_Thorium",
            "Weapon_Battleaxe_Thorium",
            "Weapon_Club_Thorium",
            "Weapon_Daggers_Thorium",
            "Weapon_Longsword_Thorium",
            "Weapon_Mace_Thorium",
            "Weapon_Shield_Thorium",
            "Weapon_Shortbow_Thorium",
            "Weapon_Spear_Thorium",
            "Weapon_Staff_Thorium",
            "Weapon_Sword_Thorium");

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

    public static Map<String, String> otherOres() {
        return thorium(List.of("Ore_Thorium_Mud", "Ore_Thorium_Mud_Cracked", "Ore_Thorium_Sandstone"));
    }

    public static Map<String, String> gear() {
        return thorium(THORIUM_GEAR);
    }

    /** Upper and lower case are the same, as in the tables of items. */
    private static Map<String, String> thorium(List<String> ids) {
        Map<String, String> items = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        ids.forEach(id -> items.put(id, "sciencecore:thorium"));
        return items;
    }

    private static MaterialForm form(String metal, String form) {
        return new MaterialForm("sciencecore:" + metal.toLowerCase(Locale.ROOT), form);
    }
}
