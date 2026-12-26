package net.ofatech.sciencecore.api;

import java.util.Optional;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.model.PlayerId;

/**
 * Offered by a mod that has something to say on a player's dose screen, such as a warning. Offer it through a ControlCore
 * link. Every mod's line is shown. While one fails, only its own line is missing.
 *
 * @since API 1.1.0
 */
public interface RadiationNote {

    /**
     * The line for one player. Asked each time the Radiation page or a dose command shows the player's dose, so answer
     * quickly. Admins who look at the player see it too.
     *
     * @param player the player whose dose is shown, who may not be the one who looks
     * @return one short sentence, best with a translation key; empty if there is nothing to say
     */
    Optional<Text> note(PlayerId player);
}
