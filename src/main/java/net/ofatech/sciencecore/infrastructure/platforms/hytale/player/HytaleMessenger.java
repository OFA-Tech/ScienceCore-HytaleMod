package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.game.Messenger;
import net.ofatech.sciencecore.infrastructure.platforms.hytale.mapping.Messages;

public final class HytaleMessenger implements Messenger {

    @Override
    public void send(PlayerId player, String text) {
        PlayerRef ref = Universe.get().getPlayer(player.value());
        if (ref != null) {
            ref.sendMessage(Messages.text(text));
        }
    }

    @Override
    public void broadcast(String text) {
        Universe.get().sendMessage(Messages.text(text));
    }
}
