package net.ofatech.sciencecore.infrastructure.platforms.hytale.mapping;

import com.hypixel.hytale.server.core.Message;
import net.ofatech.sciencecore.domain.result.Error;

public final class Messages {

    private static final String ERROR_COLOR = "#ff5555";

    private Messages() {}

    public static Message text(String text) {
        return Message.raw(text);
    }

    public static Message error(String text) {
        return Message.raw(text).color(ERROR_COLOR);
    }

    /** In the player's own language when the message has a key. */
    public static Message error(Error error) {
        if (error.message().key().isEmpty()) {
            return error(error.description());
        }
        Message message = Message.translation(error.message().key().get()).color(ERROR_COLOR);
        error.message().params().forEach(message::param);
        return message;
    }
}
