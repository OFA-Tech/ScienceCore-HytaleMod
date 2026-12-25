package net.ofatech.sciencecore.domain.ports.game;

import java.util.Optional;
import net.ofatech.sciencecore.domain.model.PlayerId;

/** The radiation line on a player's screen, which each player can hide in their preferences. */
public interface DoseLine {

    /** Called every second; an empty text takes the line away. */
    void show(PlayerId player, Optional<String> text);
}
