package net.ofatech.sciencecore.domain.ports.game;

import net.ofatech.sciencecore.domain.model.PlayerId;

public interface Permissions {

    boolean has(PlayerId player, String node);

    /** Whether the player has one of this mod's own permissions, such as {@code admin}. */
    boolean hasOwn(PlayerId player, String node);
}
