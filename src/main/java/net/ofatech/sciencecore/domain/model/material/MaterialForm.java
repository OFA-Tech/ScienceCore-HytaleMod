package net.ofatech.sciencecore.domain.model.material;

import java.util.Locale;
import java.util.regex.Pattern;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.Ids;

/**
 * A material in one form, such as iron as a bar.
 *
 * @param materialId the material, for example {@code sciencecore:iron}; kept in lower case
 * @param form the form, for example {@code bar}, {@code ore} or a mod's own {@code dust}; kept in lower case
 * @since API 1.0.0
 */
public record MaterialForm(String materialId, String form) {

    private static final Pattern FORM = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");

    /** Checks the values. */
    public MaterialForm {
        materialId = Ids.of(materialId);
        form = Guard.notBlank(form, "form").strip().toLowerCase(Locale.ROOT);
        if (!FORM.matcher(form).matches()) {
            throw new DomainException("a form has only letters, digits, - and _, not " + form);
        }
    }
}
