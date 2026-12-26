package net.ofatech.sciencecore.domain.ports.mods;

import java.util.List;
import java.util.Optional;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.model.PlayerId;

/** What other mods know about a player and radiation. */
public interface RadiationAnswers {

    /** Real mSv per day where the player is; empty if unknown, which is not the same as 0. */
    Optional<Double> place(PlayerId player);

    /** Share the worn suit stops, from 0 to 1; 0 without a suit or without a mod that knows. */
    double suit(PlayerId player, String kind);

    Rating rating(PlayerId player, String kind);

    /** What other mods want to say on the player's dose screen. A mod that fails is left out. */
    List<Text> notes(PlayerId player);

    /** Whether no mod refuses that a source of this owner hurts the player. A mod that should have answered and failed does. */
    boolean guardsAllow(PlayerId victim, Optional<PlayerId> owner);

    /**
     * How a race stands up to a kind of radiation.
     *
     * @param factor 0 is immune, 1 is normal; empty if nobody answered
     * @param failed whether a mod that should have answered failed
     */
    record Rating(Optional<Double> factor, boolean failed) {}
}
