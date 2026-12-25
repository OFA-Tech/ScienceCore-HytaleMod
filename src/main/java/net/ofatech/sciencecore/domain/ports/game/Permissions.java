package net.ofatech.sciencecore.domain.ports.game;

import net.ofatech.sciencecore.domain.model.PlayerId;

public interface Permissions {

    boolean has(PlayerId player, String node);
}
