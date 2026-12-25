package net.ofatech.sciencecore.domain.result;

import java.util.Objects;
import net.ofatech.controlcore.domain.model.text.Text;

/**
 * An expected failure.
 *
 * @param code stable machine-readable code, for example {@code "Material.NotFound"}
 * @param message what to tell the player; a translation key is shown in their language
 * @param type failure category
 */
public record Error(String code, Text message, ErrorType type) {

    public Error {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(type, "type");
    }

    /** @return the message in English */
    public String description() {
        return message.fallbackText();
    }

    public static Error failure(String code, String description) {
        return failure(code, Text.of(description));
    }

    public static Error failure(String code, Text message) {
        return new Error(code, message, ErrorType.FAILURE);
    }

    public static Error validation(String code, String description) {
        return validation(code, Text.of(description));
    }

    public static Error validation(String code, Text message) {
        return new Error(code, message, ErrorType.VALIDATION);
    }

    public static Error notFound(String code, String description) {
        return notFound(code, Text.of(description));
    }

    public static Error notFound(String code, Text message) {
        return new Error(code, message, ErrorType.NOT_FOUND);
    }

    public static Error conflict(String code, String description) {
        return conflict(code, Text.of(description));
    }

    public static Error conflict(String code, Text message) {
        return new Error(code, message, ErrorType.CONFLICT);
    }

    public static Error forbidden(String code, String description) {
        return forbidden(code, Text.of(description));
    }

    public static Error forbidden(String code, Text message) {
        return new Error(code, message, ErrorType.FORBIDDEN);
    }

    public static Error unavailable(String code, String description) {
        return unavailable(code, Text.of(description));
    }

    public static Error unavailable(String code, Text message) {
        return new Error(code, message, ErrorType.UNAVAILABLE);
    }
}
