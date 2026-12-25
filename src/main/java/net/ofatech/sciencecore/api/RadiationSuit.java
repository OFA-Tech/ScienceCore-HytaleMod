package net.ofatech.sciencecore.api;

import net.ofatech.sciencecore.domain.model.PlayerId;

/**
 * Offered by a mod whose suits stop radiation. Offer it through a ControlCore link. If several mods answer, the best cover
 * counts.
 *
 * @since API 1.1.0
 */
public interface RadiationSuit {

    /**
     * How much the worn suit stops.
     *
     * @param player the player
     * @param kind the kind of radiation, such as {@code sciencecore:cosmic}
     * @return the share it stops, from 0 for nothing or no suit to 1 for all
     */
    double cover(PlayerId player, String kind);
}
