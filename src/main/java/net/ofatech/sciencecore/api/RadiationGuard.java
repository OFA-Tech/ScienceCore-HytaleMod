package net.ofatech.sciencecore.api;

import java.util.Optional;
import net.ofatech.sciencecore.domain.model.PlayerId;

/**
 * Offered by a mod that protects players from each other, for example members of one group. Offer it through a ControlCore
 * link. It is asked only while the server's setting "Sources hurt" is "Where PvP is on", about once a second for each player
 * and owner, and for each dose that a mod gives in an owner's name, on the thread of the player's world. One refusal is
 * enough, and a guard that fails counts as one.
 *
 * @since API 1.1.0
 */
public interface RadiationGuard {

    /**
     * Whether a source may give a dose to a player who does not own it.
     *
     * @param victim the player who would get the dose
     * @param owner whose source it is; empty if nobody knows, as for items on the ground and in containers
     * @return false to refuse it
     */
    boolean allows(PlayerId victim, Optional<PlayerId> owner);
}
