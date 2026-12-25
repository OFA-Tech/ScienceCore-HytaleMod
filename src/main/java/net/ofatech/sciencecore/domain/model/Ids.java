package net.ofatech.sciencecore.domain.model;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import net.ofatech.sciencecore.domain.guard.DomainException;

/** Ids of the form {@code modId:name}, always in lower case. */
public final class Ids {

    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}:[a-z0-9][a-z0-9_.-]{0,127}");

    private Ids() {}

    /** @return the id without spaces around it and in lower case, or empty if it is not an id */
    public static Optional<String> parse(String text) {
        return Optional.ofNullable(text)
                .map(id -> id.strip().toLowerCase(Locale.ROOT))
                .filter(id -> ID.matcher(id).matches());
    }

    /**
     * Like {@link #parse}, for ids written in code.
     *
     * @throws DomainException if the text is not an id
     */
    public static String of(String text) {
        return parse(text)
                .orElseThrow(
                        () -> new DomainException("'" + text + "' is not an id. Use modId:name, like mymod:steel"));
    }
}
