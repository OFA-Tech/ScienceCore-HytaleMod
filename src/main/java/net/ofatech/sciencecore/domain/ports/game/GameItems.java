package net.ofatech.sciencecore.domain.ports.game;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.ofatech.sciencecore.domain.model.material.MaterialForm;

/** The game's own items and liquids that are made of a material on the list. */
public interface GameItems {

    /** The material and form of the game's items, by item id. */
    Map<String, MaterialForm> items();

    /** The material ids of the game's liquids, by liquid id. */
    Map<String, String> liquids();

    /** Ores that recipes do not count as the material, such as ore in mud: the material id by item id. */
    Map<String, String> otherOres();

    /** Armour, tools and weapons of a radioactive metal: the material id by item id. */
    Map<String, String> gear();

    /** The translation key of an item's name; empty if there is no such item. */
    Optional<String> nameKey(String itemId);

    /**
     * Marks the items of every mod, so recipes at the game's own workbenches can ask for a material. The function is
     * asked once the server has started and again for items that are loaded later.
     */
    void markWith(Function<String, Optional<MaterialForm>> formOf);
}
