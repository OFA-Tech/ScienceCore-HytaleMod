package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.game.Permissions;

public final class HytalePermissions implements Permissions {

    @Override
    public boolean has(PlayerId player, String node) {
        return PermissionsModule.get().hasPermission(player.value(), node);
    }
}
