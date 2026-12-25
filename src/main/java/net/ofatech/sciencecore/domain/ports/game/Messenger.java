package net.ofatech.sciencecore.domain.ports.game;

import net.ofatech.sciencecore.domain.model.PlayerId;

public interface Messenger {

    void send(PlayerId player, String text);

    void broadcast(String text);
}
