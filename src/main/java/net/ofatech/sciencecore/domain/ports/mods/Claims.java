package net.ofatech.sciencecore.domain.ports.mods;

import java.util.Optional;
import net.ofatech.sciencecore.domain.model.PlayerId;

public interface Claims {

    /**
     * Whether the land a player stands on lets somebody else's source hurt them.
     *
     * @param owner whose source it is; empty if it is not known
     * @return false too if nobody can say which land is claimed
     */
    boolean letHurt(PlayerId victim, String world, int blockX, int blockZ, Optional<PlayerId> owner);
}
