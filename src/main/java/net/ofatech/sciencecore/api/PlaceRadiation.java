package net.ofatech.sciencecore.api;

import java.util.Optional;
import net.ofatech.sciencecore.domain.model.PlayerId;

/**
 * Offered by a mod that knows how strong the radiation of places is. Offer it through a ControlCore link. It is asked once a
 * second for each player, on the thread of their world.
 *
 * @since API 1.1.0
 */
public interface PlaceRadiation {

    /**
     * The real dose rate where a player is, after what the roof above them stops, and before suit and race.
     *
     * @param player the player
     * @return mSv per day, 0 or more; empty if it is unknown, which is not the same as 0
     */
    Optional<Double> millisievertPerDay(PlayerId player);
}
