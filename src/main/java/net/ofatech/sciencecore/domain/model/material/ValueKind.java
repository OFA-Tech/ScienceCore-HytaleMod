package net.ofatech.sciencecore.domain.model.material;

import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.Ids;

/**
 * A kind of value a material can have, such as its density. Every value of a kind is in the kind's unit.
 *
 * @param id the kind's id, {@code modId:key}, for example {@code sciencecore:density}; kept in lower case
 * @param name its name for players
 * @param unit the unit as shown after a number, for example {@code g/cm³}; may be empty
 * @since API 1.0.0
 */
public record ValueKind(String id, Text name, String unit) {

    /** Checks the values. */
    public ValueKind {
        id = Ids.of(id);
        Guard.notNull(name, "name");
        Guard.notNull(unit, "unit");
    }
}
