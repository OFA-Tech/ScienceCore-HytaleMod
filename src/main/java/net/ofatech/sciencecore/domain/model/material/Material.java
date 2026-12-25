package net.ofatech.sciencecore.domain.model.material;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.Ids;

/**
 * Something things are made of. Being on the list puts nothing in the world.
 *
 * @param id the material's id, {@code modId:name}, for example {@code sciencecore:iron}; kept in lower case
 * @param name its name for players
 * @param type what sort of material it is
 * @param element its place in the periodic table; only for {@link Type#ELEMENT}, which must have it
 * @param madeOf what it is made of; may be empty
 * @param values what is known, by the id of the {@link ValueKind}. A value that is not here is unknown
 * @since API 1.0.0
 */
public record Material(
        String id,
        Text name,
        Type type,
        Optional<Element> element,
        List<Part> madeOf,
        Map<String, MaterialValue> values) {

    /** The sorts of material. */
    public enum Type {
        /** One of the 118 elements, or one isotope of it, such as uranium-235. */
        ELEMENT,
        /** Several materials mixed, alloys too. */
        MIXTURE,
        /** Elements bound to each other, such as water. */
        COMPOUND,
        /** Exists only in the game. */
        FANTASY
    }

    /**
     * A place in the periodic table.
     *
     * @param symbol for example {@code Fe}
     * @param number the atomic number, 1 to 118
     */
    public record Element(String symbol, int number) {

        /** Checks the values. */
        public Element {
            Guard.notBlank(symbol, "symbol");
            if (number < 1 || number > 118) {
                throw new DomainException("an atomic number is 1 to 118, not " + number);
            }
        }
    }

    /**
     * One material in another.
     *
     * @param materialId the material
     * @param share its share, above 0 and at most 1; empty if unknown
     */
    public record Part(String materialId, Optional<Double> share) {

        /** Checks the values. */
        public Part {
            materialId = Ids.of(materialId);
            Guard.notNull(share, "share");
            if (share.isPresent() && !(share.get() > 0 && share.get() <= 1)) {
                throw new DomainException("a share must be above 0 and at most 1, not " + share.get());
            }
        }

        /**
         * A part whose share is unknown.
         *
         * @param materialId the material
         * @return the part
         */
        public static Part of(String materialId) {
            return new Part(materialId, Optional.empty());
        }

        /**
         * A part with a known share.
         *
         * @param materialId the material
         * @param share its share, above 0 and at most 1
         * @return the part
         */
        public static Part of(String materialId, double share) {
            return new Part(materialId, Optional.of(share));
        }
    }

    /** Checks and copies the values. */
    public Material {
        id = Ids.of(id);
        Guard.notNull(name, "name");
        Guard.notNull(type, "type");
        Guard.notNull(element, "element");
        if (element.isPresent() != (type == Type.ELEMENT)) {
            throw new DomainException(id + ": only an element has an atomic number, and it must have one");
        }
        madeOf = List.copyOf(Guard.notNull(madeOf, "madeOf"));
        Map<String, MaterialValue> folded = new HashMap<>();
        Guard.notNull(values, "values").forEach((kind, value) -> folded.put(Ids.of(kind), value));
        values = Map.copyOf(folded);
    }

    /**
     * Makes an element.
     *
     * @param id the material's id
     * @param name its name for players
     * @param symbol for example {@code Fe}
     * @param number the atomic number
     * @return the element, without values
     */
    public static Material element(String id, Text name, String symbol, int number) {
        return new Material(id, name, Type.ELEMENT, Optional.of(new Element(symbol, number)), List.of(), Map.of());
    }

    /**
     * Makes a mixture, such as an alloy.
     *
     * @param id the material's id
     * @param name its name for players
     * @param madeOf what it is made of; may be empty
     * @return the mixture, without values
     */
    public static Material mixture(String id, Text name, List<Part> madeOf) {
        return new Material(id, name, Type.MIXTURE, Optional.empty(), madeOf, Map.of());
    }

    /**
     * Makes a compound.
     *
     * @param id the material's id
     * @param name its name for players
     * @return the compound, without values
     */
    public static Material compound(String id, Text name) {
        return new Material(id, name, Type.COMPOUND, Optional.empty(), List.of(), Map.of());
    }

    /**
     * Makes a material that exists only in the game.
     *
     * @param id the material's id
     * @param name its name for players
     * @return the material, without values
     */
    public static Material fantasy(String id, Text name) {
        return new Material(id, name, Type.FANTASY, Optional.empty(), List.of(), Map.of());
    }

    /**
     * The same material with one more value, or another one of that kind.
     *
     * @param kindId the id of the {@link ValueKind}
     * @param value the value
     * @return the new material
     */
    public Material withValue(String kindId, MaterialValue value) {
        Map<String, MaterialValue> more = new HashMap<>(values);
        more.put(Ids.of(kindId), value);
        return new Material(id, name, type, element, madeOf, more);
    }
}
