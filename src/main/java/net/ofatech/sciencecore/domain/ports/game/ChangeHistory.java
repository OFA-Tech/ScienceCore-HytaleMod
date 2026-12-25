package net.ofatech.sciencecore.domain.ports.game;

import java.util.Optional;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.model.PlayerId;

/** Where admins see who changed what. */
public interface ChangeHistory {

    /**
     * @param who the player who made the change; empty for the console or a mod
     */
    void record(Optional<PlayerId> who, String target, Text what, String before, String after);
}
