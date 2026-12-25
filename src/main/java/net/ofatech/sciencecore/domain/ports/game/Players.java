package net.ofatech.sciencecore.domain.ports.game;

import java.util.Collection;
import java.util.Optional;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;

public interface Players {

    Optional<PlayerInfo> find(PlayerId id);

    Optional<PlayerInfo> findByName(String name);

    Collection<PlayerInfo> online();

    /** The language of the player's game, such as {@code pt-BR}; empty if they are offline. */
    Optional<String> language(PlayerId id);
}
