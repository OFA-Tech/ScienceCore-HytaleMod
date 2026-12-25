package net.ofatech.sciencecore.api;

import java.util.Optional;
import net.ofatech.sciencecore.domain.model.PlayerId;

/**
 * Offered by a mod that knows how a player's body stands up to radiation, for example by race. Offer it through a ControlCore
 * link. While it fails, the last good answer counts until the player leaves.
 *
 * @since API 1.1.0
 */
public interface RadiationRating {

    /**
     * How much of a dose a player's body takes.
     *
     * @param player the player
     * @param kind the kind of radiation, such as {@code sciencecore:cosmic}
     * @return 0 is immune, 1 is normal, 2 takes double; empty if this mod has nothing to say about the player
     */
    Optional<Double> factor(PlayerId player, String kind);
}
